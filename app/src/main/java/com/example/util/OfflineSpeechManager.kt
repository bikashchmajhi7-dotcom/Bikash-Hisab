package com.example.util

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.concurrent.Executors

private const val SPEECH_TAG = "OfflineSpeechManager"
private const val PREFS_NAME = "bikash_speech_prefs"
private const val KEY_USE_ON_DEVICE = "use_on_device"
private const val KEY_LOCALE = "locale"
private const val KEY_PREFER_OFFLINE = "prefer_offline"
private const val KEY_SERVICE_PKG = "service_pkg"
private const val KEY_SERVICE_CLS = "service_cls"

private data class SpeechAttempt(
    val useOnDevice: Boolean,
    val locale: String,
    val preferOffline: Boolean,
    val serviceComponent: ComponentName? = null
)

/**
 * Single-activation, flicker-free SpeechRecognizer controller running strictly on the Main Looper.
 *
 * Eliminates repeated mic ON/OFF blinking by:
 * - Never running the on-device support probe while a mic session is opening or active.
 * - Picking ONE optimal recognizer immediately (confirmed installed on-device pack -> offline;
 *   no internet -> offline-preferred; otherwise standard recognizer with zero doomed offline blip).
 * - Limiting fallback to at most 1 retry only for genuine engine/audio bind errors (never NO_MATCH).
 * - Never wiping the saved working recognizer on normal silence or NO_MATCH.
 * - Waiting 500ms (650ms on busy/audio errors) for Android/OEM audio HAL release after destroy().
 */
class OfflineSpeechManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val supportExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "SpeechSupportProbe").apply { isDaemon = true }
    }

    private var recognizer: SpeechRecognizer? = null
    private var activeAttempts: List<SpeechAttempt> = emptyList()
    private var currentAttemptIndex: Int = 0
    private var lastWorkingAttempt: SpeechAttempt? = loadSavedWorkingAttempt()
    private var activeSessionToken: Long = 0L
    private var lastRecognizerDestroyedAtMs: Long = 0L
    private var latestPartial: String = ""

    @Volatile
    private var installedOnDeviceLocales: Set<String> = emptySet()
    @Volatile
    private var probedOnDeviceSupport: Boolean = false

    private var readyWatchdog: Runnable? = null
    private var delayedStartRunnable: Runnable? = null
    private var delayedProbeRunnable: Runnable? = null

    private var onFinalResultsCallback: ((List<String>) -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _noticeMessage = MutableStateFlow<String?>(null)
    val noticeMessage: StateFlow<String?> = _noticeMessage.asStateFlow()

    init {
        // Delay support probe so it never races with the first mic tap inside Google Speech Services
        scheduleOnDeviceProbeIfIdle(delayMs = 2_500L)
    }

    fun clearNotice() {
        _noticeMessage.value = null
    }

    fun startListening(
        languageMode: String,
        delayMs: Long = 0L,
        onFinalResults: (List<String>) -> Unit
    ) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            _isListening.value = false
            _micLevel.value = 0f
            _noticeMessage.value = "মাইক চালু করতে মাইক্রোফোন পারমিশন দিন বস।"
            return
        }

        mainHandler.post {
            cancelPendingTimers()
            cancelPendingProbe()
            val token = ++activeSessionToken
            onFinalResultsCallback = onFinalResults
            latestPartial = ""
            _partialTranscript.value = ""
            _noticeMessage.value = null

            if (recognizer != null) {
                destroyCurrentRecognizer()
            }

            // Ensure Samsung/Xiaomi/Realme/Vivo audio HAL fully releases the previous mic session
            val elapsedSinceDestroy = SystemClock.elapsedRealtime() - lastRecognizerDestroyedAtMs
            val halCooldownNeeded = if (lastRecognizerDestroyedAtMs > 0L && elapsedSinceDestroy < 500L) {
                500L - elapsedSinceDestroy
            } else {
                0L
            }
            val effectiveDelayMs = maxOf(delayMs, halCooldownNeeded)

            val launchBlock = Runnable {
                if (token != activeSessionToken) return@Runnable
                ensureNormalAudioMode()
                activeAttempts = buildAttemptQueue(languageMode)
                currentAttemptIndex = 0
                if (activeAttempts.isEmpty()) {
                    _isListening.value = false
                    _micLevel.value = 0f
                    _noticeMessage.value = "এই ফোনে স্পিচ সার্ভিস পাওয়া যায়নি — Google Speech Services চালু করুন অথবা নিচে টাইপ করে কথা বলুন বস।"
                    return@Runnable
                }
                _isListening.value = true
                launchAttempt(token, activeAttempts[0])
            }

            if (effectiveDelayMs > 0L) {
                delayedStartRunnable = launchBlock
                mainHandler.postDelayed(launchBlock, effectiveDelayMs)
            } else {
                launchBlock.run()
            }
        }
    }

    fun stopListening(clearPartial: Boolean = true) {
        mainHandler.post {
            activeSessionToken++
            cancelPendingTimers()
            destroyCurrentRecognizer()
            _isListening.value = false
            _micLevel.value = 0f
            if (clearPartial) {
                latestPartial = ""
                _partialTranscript.value = ""
            }
        }
    }

    fun shutdown() {
        cancelPendingProbe()
        stopListening(clearPartial = true)
        try {
            supportExecutor.shutdownNow()
        } catch (_: Exception) {
        }
    }

    private fun loadSavedWorkingAttempt(): SpeechAttempt? {
        return try {
            val savedLocale = prefs.getString(KEY_LOCALE, null)?.takeIf { it.isNotBlank() } ?: return null
            val useOnDevice = prefs.getBoolean(KEY_USE_ON_DEVICE, false)
            val preferOffline = prefs.getBoolean(KEY_PREFER_OFFLINE, false)
            val pkg = prefs.getString(KEY_SERVICE_PKG, null)?.takeIf { it.isNotBlank() }
            val cls = prefs.getString(KEY_SERVICE_CLS, null)?.takeIf { it.isNotBlank() }
            val comp = if (pkg != null && cls != null) ComponentName(pkg, cls) else null
            SpeechAttempt(
                useOnDevice = useOnDevice,
                locale = savedLocale,
                preferOffline = preferOffline,
                serviceComponent = comp
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveWorkingAttempt(attempt: SpeechAttempt) {
        if (lastWorkingAttempt == attempt) return
        lastWorkingAttempt = attempt
        try {
            prefs.edit()
                .putBoolean(KEY_USE_ON_DEVICE, attempt.useOnDevice)
                .putString(KEY_LOCALE, attempt.locale)
                .putBoolean(KEY_PREFER_OFFLINE, attempt.preferOffline)
                .putString(KEY_SERVICE_PKG, attempt.serviceComponent?.packageName ?: "")
                .putString(KEY_SERVICE_CLS, attempt.serviceComponent?.className ?: "")
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun clearSavedWorkingAttemptIfMatches(attempt: SpeechAttempt) {
        if (lastWorkingAttempt != attempt) return
        lastWorkingAttempt = null
        try {
            prefs.edit().clear().apply()
        } catch (_: Exception) {
        }
    }

    private fun resolveFallbackServiceComponents(): List<ComponentName> {
        return try {
            val intent = Intent(RecognitionService.SERVICE_INTERFACE)
            val services = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.queryIntentServices(intent, 0)
            }
            val preferredPackages = listOf(
                "com.google.android.tts",
                "com.google.android.googlequicksearchbox",
                "com.google.android.as"
            )
            services
                .mapNotNull { info ->
                    val si = info.serviceInfo ?: return@mapNotNull null
                    ComponentName(si.packageName, si.name)
                }
                .distinct()
                .sortedBy { comp ->
                    val idx = preferredPackages.indexOf(comp.packageName)
                    if (idx >= 0) idx else preferredPackages.size
                }
                .take(2)
        } catch (e: Exception) {
            Log.w(SPEECH_TAG, "Unable to query RecognitionService components: ${e.message}")
            emptyList()
        }
    }

    private fun isNetworkConnected(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    private fun buildAttemptQueue(languageMode: String): List<SpeechAttempt> {
        val deviceCountry = Locale.getDefault().country.uppercase(Locale.ROOT)
        val primaryBengali = if (deviceCountry == "BD") "bn-BD" else "bn-IN"
        val primaryLocale = when (languageMode) {
            "hi" -> "hi-IN"
            else -> primaryBengali
        }

        val hasStandard = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
        val hasOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
        val confirmedOnDeviceLocale = if (hasOnDevice && installedOnDeviceLocales.isNotEmpty()) {
            installedOnDeviceLocales.firstOrNull { it.equals(primaryLocale, ignoreCase = true) }
                ?: installedOnDeviceLocales.firstOrNull {
                    it.substringBefore('-').equals(primaryLocale.substringBefore('-'), ignoreCase = true)
                }
        } else {
            null
        }
        val isOnline = isNetworkConnected()
        val serviceComponents = resolveFallbackServiceComponents()

        val queue = LinkedHashSet<SpeechAttempt>()

        // 0. Confirmed installed on-device pack: 1 single tap, 100% offline, zero blink!
        if (confirmedOnDeviceLocale != null) {
            queue.add(SpeechAttempt(useOnDevice = true, locale = confirmedOnDeviceLocale, preferOffline = true))
            if (hasStandard) {
                queue.add(SpeechAttempt(useOnDevice = false, locale = primaryLocale, preferOffline = !isOnline))
            }
            return queue.toList()
        }

        // 1. Saved working configuration (only reuse if its offline mode matches current connectivity)
        lastWorkingAttempt?.let { prev ->
            val matchesMode = when (languageMode) {
                "hi" -> prev.locale.startsWith("hi", ignoreCase = true)
                "bn" -> prev.locale.startsWith("bn", ignoreCase = true)
                else -> prev.locale.startsWith("bn", ignoreCase = true) ||
                    prev.locale.startsWith("hi", ignoreCase = true)
            }
            val compatibleWithNetwork = !prev.preferOffline || !isOnline || prev.useOnDevice
            if (matchesMode && compatibleWithNetwork && !prev.locale.equals("en-IN", ignoreCase = true)) {
                queue.add(prev)
            }
        }

        // 2. Single primary attempt — NO doomed preferOffline=true blink when pack isn't installed & online!
        val primaryPreferOffline = !isOnline
        if (hasStandard) {
            queue.add(SpeechAttempt(useOnDevice = false, locale = primaryLocale, preferOffline = primaryPreferOffline))
        }

        // 3. At most 1 fallback: explicit Google RecognitionService ONLY if needed (keeps total attempts <= 2)
        if (queue.size < 2) {
            serviceComponents.firstOrNull()?.let { comp ->
                val candidate = SpeechAttempt(
                    useOnDevice = false,
                    locale = primaryLocale,
                    preferOffline = primaryPreferOffline,
                    serviceComponent = comp
                )
                if (!hasStandard || queue.isEmpty() || queue.first().serviceComponent != comp) {
                    queue.add(candidate)
                }
            }
        }

        if (queue.isEmpty() && hasOnDevice) {
            queue.add(SpeechAttempt(useOnDevice = true, locale = primaryLocale, preferOffline = true))
        }

        return queue.take(2)
    }

    private fun launchAttempt(token: Long, attempt: SpeechAttempt) {
        if (token != activeSessionToken) return
        cancelPendingTimers()
        destroyCurrentRecognizer()

        val created = createRecognizerInstance(attempt)
        if (created == null) {
            advanceToNextAttempt(token, lastErrorCode = SpeechRecognizer.ERROR_CLIENT, skipRemainingOffline = false)
            return
        }
        recognizer = created

        var attemptReady = false
        var readyAtMs = 0L
        var speechStarted = false

        created.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (token != activeSessionToken) return
                attemptReady = true
                readyAtMs = SystemClock.elapsedRealtime()
                cancelReadyWatchdog()
                _noticeMessage.value = null
                _isListening.value = true
                Log.d(
                    SPEECH_TAG,
                    "Mic READY onDevice=${attempt.useOnDevice} offline=${attempt.preferOffline} locale=${attempt.locale} comp=${attempt.serviceComponent?.packageName ?: "default"}"
                )
            }

            override fun onBeginningOfSpeech() {
                if (token != activeSessionToken) return
                attemptReady = true
                speechStarted = true
                cancelReadyWatchdog()
                _isListening.value = true
                // Speech actually started cleanly on this device — persist it so future launches open in 1 tap!
                saveWorkingAttempt(attempt)
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (token != activeSessionToken) return
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _micLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (token != activeSessionToken) return
                _micLevel.value = 0f
            }

            override fun onError(error: Int) {
                if (token != activeSessionToken) return
                cancelReadyWatchdog()
                _micLevel.value = 0f
                val elapsedSinceReady = if (readyAtMs > 0L) SystemClock.elapsedRealtime() - readyAtMs else 0L
                Log.w(
                    SPEECH_TAG,
                    "Speech error=$error onDevice=${attempt.useOnDevice} offline=${attempt.preferOffline} locale=${attempt.locale} comp=${attempt.serviceComponent?.packageName ?: "default"} ready=$attemptReady speechStarted=$speechStarted elapsedMs=$elapsedSinceReady"
                )

                val partial = latestPartial.trim()
                if (partial.isNotEmpty() && (
                        speechStarted ||
                            error == SpeechRecognizer.ERROR_NO_MATCH ||
                            error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        )
                ) {
                    latestPartial = ""
                    _partialTranscript.value = ""
                    _isListening.value = false
                    saveWorkingAttempt(attempt)
                    destroyCurrentRecognizer()
                    onFinalResultsCallback?.invoke(listOf(partial))
                    return
                }

                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        _isListening.value = false
                        destroyCurrentRecognizer()
                        _noticeMessage.value = "মাইক্রোফোন পারমিশন দেওয়া হয়নি বস — অ্যাপ পারমিশন থেকে মাইক চালু করুন।"
                    }

                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        // Never retry or wipe the saved working recognizer just because user stayed quiet
                        if (attemptReady) {
                            saveWorkingAttempt(attempt)
                        }
                        _isListening.value = false
                        destroyCurrentRecognizer()
                    }

                    else -> {
                        val isEngineIncompatible = error == SpeechRecognizer.ERROR_CLIENT ||
                            error == 12 || // ERROR_LANGUAGE_NOT_SUPPORTED
                            error == 13    // ERROR_LANGUAGE_UNAVAILABLE
                        if (isEngineIncompatible) {
                            clearSavedWorkingAttemptIfMatches(attempt)
                        }
                        val canRetry = !speechStarted && (
                            error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                                error == SpeechRecognizer.ERROR_CLIENT ||
                                error == 12 ||
                                error == 13
                            )
                        if (canRetry) {
                            val retryDelayMs = if (
                                error == SpeechRecognizer.ERROR_AUDIO ||
                                error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                            ) {
                                650L
                            } else {
                                500L
                            }
                            advanceToNextAttempt(
                                token = token,
                                lastErrorCode = error,
                                skipRemainingOffline = attempt.preferOffline && (error == 12 || error == 13),
                                retryDelayMs = retryDelayMs
                            )
                        } else {
                            _isListening.value = false
                            destroyCurrentRecognizer()
                            _noticeMessage.value = when (error) {
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                    "বাংলা অফলাইন স্পিচ প্যাক পাওয়া যায়নি — ইন্টারনেট চালু করুন অথবা বাংলা অফলাইন ভাষা ডাউনলোড করুন।"
                                SpeechRecognizer.ERROR_AUDIO ->
                                    "মাইক্রোফোন ব্যস্ত আছে বস — অন্য রেকর্ডিং/কল বন্ধ করে আবার চেষ্টা করুন।"
                                else ->
                                    "ভয়েস মাইক চালু করা যায়নি — একটু পর আবার ট্যাপ করুন বস।"
                            }
                        }
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (token != activeSessionToken) return
                cancelReadyWatchdog()
                _isListening.value = false
                _micLevel.value = 0f

                val rawList = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val confidences = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)

                val ranked = if (confidences != null && confidences.size == rawList.size) {
                    rawList.indices
                        .map { idx -> rawList[idx].trim() to confidences[idx] }
                        .filter { it.first.isNotEmpty() }
                        .sortedByDescending { it.second }
                        .map { it.first }
                        .distinct()
                } else {
                    rawList.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                }

                val candidates = buildList {
                    addAll(ranked)
                    val partial = latestPartial.trim()
                    if (partial.isNotEmpty() && partial !in ranked) {
                        add(partial)
                    }
                }

                latestPartial = ""
                _partialTranscript.value = ""
                destroyCurrentRecognizer()

                if (candidates.isNotEmpty()) {
                    saveWorkingAttempt(attempt)
                    Log.d(SPEECH_TAG, "Recognized ${candidates.size} candidates (${attempt.locale}, offline=${attempt.preferOffline}): ${candidates.joinToString(" | ")}")
                    onFinalResultsCallback?.invoke(candidates)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (token != activeSessionToken) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    speechStarted = true
                    cancelReadyWatchdog()
                    saveWorkingAttempt(attempt)
                    latestPartial = partial
                    _partialTranscript.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, attempt.locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, attempt.locale)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            if (attempt.preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_800L)
        }

        try {
            created.startListening(intent)
            val watchdog = Runnable {
                if (token == activeSessionToken && !attemptReady) {
                    Log.w(
                        SPEECH_TAG,
                        "Mic readiness watchdog triggered for ${attempt.locale} (onDevice=${attempt.useOnDevice}, comp=${attempt.serviceComponent?.packageName ?: "default"})"
                    )
                    clearSavedWorkingAttemptIfMatches(attempt)
                    advanceToNextAttempt(
                        token = token,
                        lastErrorCode = SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        skipRemainingOffline = attempt.preferOffline,
                        retryDelayMs = 600L
                    )
                }
            }
            readyWatchdog = watchdog
            mainHandler.postDelayed(watchdog, 4_000L)
        } catch (e: Exception) {
            Log.w(SPEECH_TAG, "startListening threw: ${e.message}")
            clearSavedWorkingAttemptIfMatches(attempt)
            advanceToNextAttempt(token, lastErrorCode = SpeechRecognizer.ERROR_CLIENT, skipRemainingOffline = false)
        }
    }

    private fun advanceToNextAttempt(
        token: Long,
        lastErrorCode: Int,
        skipRemainingOffline: Boolean,
        retryDelayMs: Long = 500L
    ) {
        if (token != activeSessionToken) return
        cancelPendingTimers()
        destroyCurrentRecognizer()

        var nextIdx = currentAttemptIndex + 1
        if (skipRemainingOffline) {
            while (nextIdx < activeAttempts.size && activeAttempts[nextIdx].preferOffline) {
                nextIdx++
            }
        }
        currentAttemptIndex = nextIdx

        if (currentAttemptIndex < activeAttempts.size) {
            val next = activeAttempts[currentAttemptIndex]
            val runNext = Runnable {
                if (token == activeSessionToken) {
                    launchAttempt(token, next)
                }
            }
            delayedStartRunnable = runNext
            // Give Android/OEM audio HAL 500-650ms to fully release the mic before retrying
            mainHandler.postDelayed(runNext, retryDelayMs)
        } else {
            _isListening.value = false
            _micLevel.value = 0f
            _noticeMessage.value = when (lastErrorCode) {
                SpeechRecognizer.ERROR_AUDIO ->
                    "মাইক্রোফোন ব্যস্ত আছে বস — অন্য কোনো রেকর্ডিং/কল বন্ধ করে আবার মাইকে ট্যাপ করুন।"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "মাইক্রোফোন পারমিশন দিন বস।"
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "বাংলা অফলাইন স্পিচ প্যাক পাওয়া যায়নি — ইন্টারনেট চালু করুন অথবা বাংলা অফলাইন ভাষা ডাউনলোড করুন।"
                else ->
                    "ভয়েস মাইক চালু করা যায়নি — Google Speech Services চালু আছে কিনা দেখুন অথবা নিচে টাইপ করে কথা বলুন বস।"
            }
        }
    }

    private fun createRecognizerInstance(attempt: SpeechAttempt): SpeechRecognizer? {
        return try {
            when {
                attempt.useOnDevice &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext) -> {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                }
                attempt.serviceComponent != null -> {
                    SpeechRecognizer.createSpeechRecognizer(appContext, attempt.serviceComponent)
                }
                SpeechRecognizer.isRecognitionAvailable(appContext) -> {
                    SpeechRecognizer.createSpeechRecognizer(appContext)
                }
                else -> null
            }
        } catch (e: Exception) {
            Log.w(
                SPEECH_TAG,
                "Could not create SpeechRecognizer (onDevice=${attempt.useOnDevice}, comp=${attempt.serviceComponent}): ${e.message}"
            )
            null
        }
    }

    private fun destroyCurrentRecognizer() {
        val current = recognizer
        recognizer = null
        if (current != null) {
            lastRecognizerDestroyedAtMs = SystemClock.elapsedRealtime()
            try {
                current.cancel()
            } catch (_: Exception) {
            }
            try {
                current.destroy()
            } catch (_: Exception) {
            }
        }
    }

    private fun cancelPendingTimers() {
        cancelReadyWatchdog()
        delayedStartRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedStartRunnable = null
    }

    private fun cancelReadyWatchdog() {
        readyWatchdog?.let { mainHandler.removeCallbacks(it) }
        readyWatchdog = null
    }

    private fun cancelPendingProbe() {
        delayedProbeRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedProbeRunnable = null
    }

    private fun scheduleOnDeviceProbeIfIdle(delayMs: Long) {
        if (probedOnDeviceSupport || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        cancelPendingProbe()
        val task = Runnable {
            delayedProbeRunnable = null
            if (!_isListening.value && recognizer == null) {
                probeOnDeviceSupportIfAvailable()
            } else {
                // Mic is busy — defer quietly without colliding with active recognition
                scheduleOnDeviceProbeIfIdle(delayMs = 5_000L)
            }
        }
        delayedProbeRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    private fun ensureNormalAudioMode() {
        try {
            val am = audioManager ?: return
            // Only reset when a previous call/VoIP session left the phone out of MODE_NORMAL
            // (unconditionally calling clearCommunicationDevice() glitches Bluetooth/mic routing)
            if (am.mode != AudioManager.MODE_NORMAL) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    am.clearCommunicationDevice()
                }
                am.mode = AudioManager.MODE_NORMAL
            }
        } catch (_: Exception) {
        }
    }

    private fun probeOnDeviceSupportIfAvailable() {
        if (probedOnDeviceSupport || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (_isListening.value || recognizer != null) return
        probedOnDeviceSupport = true
        mainHandler.post {
            if (_isListening.value || recognizer != null) {
                probedOnDeviceSupport = false
                return@post
            }
            try {
                if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)) return@post
                val probeRecognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
                val probeIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                }
                probeRecognizer.checkRecognitionSupport(
                    probeIntent,
                    supportExecutor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            installedOnDeviceLocales = recognitionSupport.installedOnDeviceLanguages.toSet()
                            Log.d(SPEECH_TAG, "Installed on-device locales=$installedOnDeviceLocales")
                            mainHandler.post {
                                try {
                                    probeRecognizer.destroy()
                                } catch (_: Exception) {
                                }
                            }
                        }

                        override fun onError(error: Int) {
                            Log.w(SPEECH_TAG, "checkRecognitionSupport error=$error")
                            mainHandler.post {
                                try {
                                    probeRecognizer.destroy()
                                } catch (_: Exception) {
                                }
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                Log.w(SPEECH_TAG, "On-device support probe skipped: ${e.message}")
            }
        }
    }
}
