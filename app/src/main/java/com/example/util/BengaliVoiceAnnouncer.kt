package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToLong

private const val TTS_TAG = "BengaliVoiceAnnouncer"
private const val SAMPLE_RATE_HZ = 24_000
private const val PRIMARY_TTS_MODEL = "gemini-3.8-flash-lite-tts"
private const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-tts"
private const val PRIMARY_TTS_TIMEOUT_MS = 12_000L
private const val FALLBACK_TTS_TIMEOUT_MS = 15_000L

data class AiVoiceOption(
    val id: String,
    val labelEn: String,
    val labelBn: String
)

class BengaliVoiceAnnouncer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var currentSpeechJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var fallbackTts: TextToSpeech? = null

    @Volatile
    private var isFallbackTtsReady = false

    @Volatile
    private var isFallbackInitStarted = false

    @Volatile
    private var pendingFallbackMessage: String? = null

    private var pendingFallbackOnComplete: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val pcmCache = ConcurrentHashMap<String, ByteArray>()
    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateTtsModel(modelName: String, voiceName: String): GenerativeModel {
        val safeVoice = SUPPORTED_VOICES.firstOrNull { it.id == voiceName }?.id ?: DEFAULT_VOICE_ID
        val key = "$modelName:$safeVoice"
        return modelCache.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice(safeVoice),
                        languageCode = "bn-IN"
                    )
                }
            )
        }
    }

    fun warmUp() {
        ensureFallbackTtsInitialized()
    }

    fun speak(
        message: String,
        voiceName: String = DEFAULT_VOICE_ID,
        onComplete: (() -> Unit)? = null
    ) {
        val cleanText = message.trim()
        if (cleanText.isEmpty()) {
            onComplete?.invoke()
            return
        }

        currentSpeechJob?.cancel()
        stopActiveAudio()

        currentSpeechJob = scope.launch {
            _isSpeaking.value = true
            try {
                val cacheKey = "$voiceName::$cleanText"
                val cachedPcm = pcmCache[cacheKey]
                if (cachedPcm != null && cachedPcm.isNotEmpty()) {
                    try {
                        playPcmBuffer(cachedPcm)
                        withContext(Dispatchers.Main) {
                            _isSpeaking.value = false
                            onComplete?.invoke()
                        }
                        return@launch
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TTS_TAG, "Cached PCM playback failed, regenerating", e)
                    }
                }

                val streamed = try {
                    synthesizeAndPlayWithFailover(cleanText, voiceName, cacheKey)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TTS_TAG, "Gemini natural voice failed (${e.message}), falling back to Android TTS")
                    false
                }

                if (streamed) {
                    withContext(Dispatchers.Main) {
                        _isSpeaking.value = false
                        onComplete?.invoke()
                    }
                } else {
                    currentCoroutineContext().ensureActive()
                    speakWithAndroidTtsFallback(cleanText, onComplete)
                }
            } catch (e: CancellationException) {
                _isSpeaking.value = false
                throw e
            }
        }
    }

    private suspend fun synthesizeAndPlayWithFailover(
        text: String,
        voiceName: String,
        cacheKey: String
    ): Boolean {
        val primary = getOrCreateTtsModel(PRIMARY_TTS_MODEL, voiceName)
        val fallback = getOrCreateTtsModel(FALLBACK_TTS_MODEL, voiceName)

        try {
            return withTimeout(PRIMARY_TTS_TIMEOUT_MS) {
                streamFromModelAndPlay(primary, text, cacheKey)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TTS_TAG, "Primary TTS timed out, failing over to $FALLBACK_TTS_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TTS_TAG, "Primary TTS transient failure, failing over to $FALLBACK_TTS_MODEL", e)
        }

        return withTimeout(FALLBACK_TTS_TIMEOUT_MS) {
            streamFromModelAndPlay(fallback, text, cacheKey)
        }
    }

    private suspend fun streamFromModelAndPlay(
        model: GenerativeModel,
        text: String,
        cacheKey: String
    ): Boolean {
        val prompt = content {
            text(text)
        }

        val minBufSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)
        val bufferBytes = maxOf(minBufSize * 4, 32_768)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = audioTrack
        val collectedPcm = ByteArrayOutputStream()
        var started = false
        var totalBytesWritten = 0L

        try {
            model.generateContentStream(prompt).collect { chunk ->
                currentCoroutineContext().ensureActive()
                val parts = chunk.candidates.firstOrNull()?.content?.parts.orEmpty()
                for (part in parts) {
                    if (part is InlineDataPart) {
                        val rawBytes = part.inlineData
                        if (rawBytes.isEmpty()) continue
                        if (!started) {
                            audioTrack.play()
                            started = true
                        }
                        collectedPcm.write(rawBytes)
                        writeAllBytes(audioTrack, rawBytes)
                        totalBytesWritten += rawBytes.size
                    }
                }
            }

            if (totalBytesWritten == 0L) {
                return false
            }

            val fullBytes = collectedPcm.toByteArray()
            if (fullBytes.isNotEmpty() && pcmCache.size < 20) {
                pcmCache[cacheKey] = fullBytes
            }

            waitForAudioTrackDrain(audioTrack, totalBytesWritten / 2L)
            return true
        } finally {
            runCatching {
                if (activeAudioTrack === audioTrack) {
                    activeAudioTrack = null
                }
                if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.stop()
                }
                audioTrack.release()
            }
        }
    }

    private suspend fun playPcmBuffer(pcmBytes: ByteArray) {
        val minBufSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)
        val bufferBytes = maxOf(minBufSize * 4, 32_768)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE_HZ)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = audioTrack
        try {
            audioTrack.play()
            writeAllBytes(audioTrack, pcmBytes)
            waitForAudioTrackDrain(audioTrack, pcmBytes.size / 2L)
        } finally {
            runCatching {
                if (activeAudioTrack === audioTrack) {
                    activeAudioTrack = null
                }
                if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.stop()
                }
                audioTrack.release()
            }
        }
    }

    private suspend fun writeAllBytes(audioTrack: AudioTrack, data: ByteArray) {
        var offset = 0
        while (offset < data.size) {
            currentCoroutineContext().ensureActive()
            val written = audioTrack.write(data, offset, data.size - offset)
            if (written <= 0) break
            offset += written
        }
    }

    private suspend fun waitForAudioTrackDrain(audioTrack: AudioTrack, totalFrames: Long) {
        if (totalFrames <= 0L) return
        val maxWaitMs = (totalFrames * 1000L / SAMPLE_RATE_HZ) + 1200L
        val startMs = System.currentTimeMillis()
        while (System.currentTimeMillis() - startMs < maxWaitMs) {
            currentCoroutineContext().ensureActive()
            val headPos = runCatching { audioTrack.playbackHeadPosition.toLong() and 0xFFFFFFFFL }
                .getOrDefault(totalFrames)
            if (headPos >= totalFrames) {
                delay(60L)
                break
            }
            delay(40L)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || Regex("\\b(?:400|401|403)\\b").containsMatchIn(message)) {
                return false
            }
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(message) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "deadline exceeded")
                    .any { it in message }
        }
        return false
    }

    private fun ensureFallbackTtsInitialized() {
        if (isFallbackInitStarted) return
        isFallbackInitStarted = true
        try {
            fallbackTts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    configureFallbackLocale()
                    fallbackTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            val cb = pendingFallbackOnComplete
                            pendingFallbackOnComplete = null
                            if (cb != null) {
                                scope.launch(Dispatchers.Main) { cb() }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            val cb = pendingFallbackOnComplete
                            pendingFallbackOnComplete = null
                            if (cb != null) {
                                scope.launch(Dispatchers.Main) { cb() }
                            }
                        }
                    })
                    isFallbackTtsReady = true
                    val queued = pendingFallbackMessage
                    val queuedCb = pendingFallbackOnComplete
                    pendingFallbackMessage = null
                    if (!queued.isNullOrBlank()) {
                        dispatchFallbackSpeak(queued, queuedCb)
                    }
                } else {
                    isFallbackTtsReady = false
                }
            }
        } catch (e: Exception) {
            isFallbackInitStarted = false
            Log.w(TTS_TAG, "Fallback TTS unavailable: ${e.message}")
        }
    }

    private fun configureFallbackLocale() {
        val engine = fallbackTts ?: return
        val preferredLocales = listOf(
            Locale.forLanguageTag("bn-BD"),
            Locale.forLanguageTag("bn-IN"),
            Locale.forLanguageTag("bn")
        )
        for (locale in preferredLocales) {
            val res = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (res >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = locale
                break
            }
        }
        engine.setSpeechRate(1.02f)
        engine.setPitch(1.03f)
    }

    private suspend fun speakWithAndroidTtsFallback(
        message: String,
        onComplete: (() -> Unit)? = null
    ) {
        withContext(Dispatchers.Main) {
            if (!isFallbackInitStarted) {
                pendingFallbackMessage = message
                pendingFallbackOnComplete = onComplete
                ensureFallbackTtsInitialized()
                return@withContext
            }
            if (!isFallbackTtsReady) {
                pendingFallbackMessage = message
                pendingFallbackOnComplete = onComplete
                return@withContext
            }
            dispatchFallbackSpeak(message, onComplete)
        }
    }

    private fun dispatchFallbackSpeak(
        message: String,
        onComplete: (() -> Unit)? = null
    ) {
        val engine = fallbackTts ?: run {
            _isSpeaking.value = false
            onComplete?.invoke()
            return
        }
        pendingFallbackOnComplete = onComplete
        val result = runCatching {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(message, TextToSpeech.QUEUE_FLUSH, params, "bikash_voice_${System.currentTimeMillis()}")
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            val cb = pendingFallbackOnComplete
            pendingFallbackOnComplete = null
            cb?.invoke()
        }
    }

    private fun stopActiveAudio() {
        _isSpeaking.value = false
        pendingFallbackOnComplete = null
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                track.release()
            }
        }
        runCatching { fallbackTts?.stop() }
    }

    fun stop() {
        pendingFallbackMessage = null
        currentSpeechJob?.cancel()
        currentSpeechJob = null
        stopActiveAudio()
    }

    fun shutdown() {
        stop()
        scope.cancel()
        runCatching {
            fallbackTts?.shutdown()
            fallbackTts = null
        }
        isFallbackTtsReady = false
        isFallbackInitStarted = false
        pcmCache.clear()
        modelCache.clear()
    }

    companion object {
        const val DEFAULT_VOICE_ID = "Achird"

        val SUPPORTED_VOICES = listOf(
            AiVoiceOption("Achird", "Achird (Friendly Buddy)", "আচির্ড (বন্ধু সুলভ)"),
            AiVoiceOption("Puck", "Puck (Upbeat)", "পাক (চটপটে)"),
            AiVoiceOption("Sulafat", "Sulafat (Warm Female)", "সুলাফাত (মিষ্টি কণ্ঠ)"),
            AiVoiceOption("Zephyr", "Zephyr (Bright Female)", "জেফির (প্রাণবন্ত)")
        )

        private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

        fun toBengaliNumerals(input: String): String = buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') {
                    append(BENGALI_DIGITS[ch - '0'])
                } else {
                    append(ch)
                }
            }
        }

        fun formatAmountBengali(amount: Double, currencyCode: String): String {
            val rounded = (amount * 100.0).roundToLong() / 100.0
            val numericStr = if (rounded % 1.0 == 0.0) {
                rounded.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
            }
            val unit = when (currencyCode.uppercase(Locale.US)) {
                "USD" -> "ডলার"
                "EUR" -> "ইউরো"
                "GBP" -> "পাউন্ড"
                "SAR" -> "রিয়াল"
                "AED" -> "দিরহাম"
                else -> "টাকা"
            }
            return "${toBengaliNumerals(numericStr)} $unit"
        }

        fun buildExpenseAddedMessage(
            description: String,
            categoryNameBn: String?,
            amount: Double,
            currencyCode: String
        ): String {
            val cleanedDesc = description.trim()
            val itemLabel = when {
                cleanedDesc.isEmpty() || cleanedDesc.equals("Daily Expense", ignoreCase = true) ->
                    categoryNameBn?.takeIf { it.isNotBlank() } ?: "দৈনন্দিন খরচ"
                else -> cleanedDesc
            }
            val amountStr = formatAmountBengali(amount, currencyCode)
            return "আরে বস, $itemLabel, $amountStr অ্যাড করে দিয়েছি!"
        }

        fun buildMultipleExpensesAddedMessage(
            items: List<Pair<String, Double>>,
            currencyCode: String
        ): String {
            if (items.isEmpty()) return "আরে বস, খরচ অ্যাড করে দিয়েছি!"
            if (items.size == 1) {
                val (desc, amt) = items.first()
                return buildExpenseAddedMessage(desc, null, amt, currencyCode)
            }
            val total = items.sumOf { it.second }
            val totalStr = formatAmountBengali(total, currencyCode)
            return if (items.size <= 3) {
                val parts = items.joinToString(", ") { (desc, amt) ->
                    val label = desc.trim().ifBlank { "খরচ" }
                    "$label ${formatAmountBengali(amt, currencyCode)}"
                }
                "আরে বস, $parts, মোট $totalStr অ্যাড করে দিয়েছি!"
            } else {
                val firstTwo = items.take(2).joinToString(", ") { (desc, amt) ->
                    val label = desc.trim().ifBlank { "খরচ" }
                    "$label ${formatAmountBengali(amt, currencyCode)}"
                }
                val countBn = toBengaliNumerals(items.size.toString())
                "আরে বস, $firstTwo সহ মোট ${countBn}টি খরচ, সবমিলিয়ে $totalStr অ্যাড করে দিয়েছি!"
            }
        }

        fun buildBudgetAddedMessage(
            budgetType: String,
            categoryNameBn: String?,
            amount: Double,
            currencyCode: String
        ): String {
            val periodBn = when (budgetType.lowercase(Locale.US)) {
                "daily" -> "দৈনিক"
                "weekly" -> "সাপ্তাহিক"
                "yearly" -> "বার্ষিক"
                else -> "মাসিক"
            }
            val catPart = categoryNameBn?.takeIf { it.isNotBlank() }?.let { "$it " } ?: ""
            val amountStr = formatAmountBengali(amount, currencyCode)
            return "আরে বস, $periodBn ${catPart}বাজেট $amountStr অ্যাড করে দিয়েছি!"
        }

        fun buildCategoryAddedMessage(categoryNameBn: String): String {
            val safeName = categoryNameBn.trim().ifBlank { "নতুন" }
            return "আরে বস, নতুন ক্যাটাগরি $safeName অ্যাড করে দিয়েছি!"
        }

        fun buildRecurringAddedMessage(
            title: String,
            amount: Double,
            currencyCode: String
        ): String {
            val safeTitle = title.trim().ifBlank { "নিয়মিত খরচ" }
            val amountStr = formatAmountBengali(amount, currencyCode)
            return "আরে বস, নিয়মিত খরচ $safeTitle, $amountStr অ্যাড করে দিয়েছি!"
        }
    }
}
