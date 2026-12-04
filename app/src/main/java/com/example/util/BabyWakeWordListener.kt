package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat

private const val WAKE_TAG = "BabyWakeWord"

/**
 * Foreground-only wake-word detector that listens for "বেবী" ("Baby") via Android SpeechRecognizer
 * whenever the app is active, mic permission is granted, wake word is enabled, and the AI dialog
 * or TTS playback is not actively using audio hardware.
 */
class BabyWakeWordListener(
    private val context: Context,
    private val onWakeTriggered: (initialCommand: String?) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var shouldRun = false
    private var isListening = false
    private var triggeredForSession = false
    private var latestPartial = ""
    private var delayedWakeRunnable: Runnable? = null
    private var restartRunnable: Runnable? = null

    val isSupported: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }

    fun updateActiveState(active: Boolean) {
        mainHandler.post {
            shouldRun = active
            if (active) {
                if (!isListening && delayedWakeRunnable == null) {
                    scheduleRestart(350L)
                }
            } else {
                cancelPendingRunnables()
                destroyRecognizerInternal()
            }
        }
    }

    fun release() {
        mainHandler.post {
            shouldRun = false
            cancelPendingRunnables()
            destroyRecognizerInternal()
        }
    }

    private fun cancelPendingRunnables() {
        delayedWakeRunnable?.let { mainHandler.removeCallbacks(it) }
        delayedWakeRunnable = null
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!shouldRun) return
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            restartRunnable = null
            if (shouldRun && !isListening) {
                startListeningInternal()
            }
        }
        restartRunnable = r
        mainHandler.postDelayed(r, delayMs)
    }

    private fun destroyRecognizerInternal() {
        isListening = false
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    private fun startListeningInternal() {
        if (!shouldRun || isListening) return
        if (!isSupported) return
        val hasPerm = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return

        destroyRecognizerInternal()
        triggeredForSession = false
        latestPartial = ""

        try {
            val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!shouldRun || triggeredForSession) return
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isBlank()) return
                    latestPartial = partial

                    if (containsWakeWord(partial)) {
                        // Brief 650ms window so if user spoke "বেবী চা ৩০ টাকা" in one breath, we get the whole phrase
                        if (delayedWakeRunnable == null) {
                            val wakeRun = Runnable {
                                delayedWakeRunnable = null
                                if (!shouldRun || triggeredForSession) return@Runnable
                                val extracted = extractCommandAfterWakeWord(latestPartial)
                                triggerWake(extracted)
                            }
                            delayedWakeRunnable = wakeRun
                            mainHandler.postDelayed(wakeRun, 650L)
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    if (!shouldRun || triggeredForSession) return
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                        .ifBlank { latestPartial }

                    if (containsWakeWord(spoken)) {
                        val extracted = extractCommandAfterWakeWord(spoken)
                        triggerWake(extracted)
                    } else {
                        destroyRecognizerInternal()
                        scheduleRestart(550L)
                    }
                }

                override fun onError(error: Int) {
                    isListening = false
                    if (triggeredForSession) return
                    val captured = latestPartial
                    if (containsWakeWord(captured)) {
                        triggerWake(extractCommandAfterWakeWord(captured))
                        return
                    }
                    destroyRecognizerInternal()
                    if (!shouldRun) return

                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            Log.w(WAKE_TAG, "Wake listener paused: mic permission missing")
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleRestart(1600L)
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> scheduleRestart(3500L)
                        else -> scheduleRestart(700L)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 2)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }

            recognizer = sr
            isListening = true
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.w(WAKE_TAG, "Wake listener start error: ${e.message}")
            destroyRecognizerInternal()
            scheduleRestart(2500L)
        }
    }

    private fun triggerWake(command: String?) {
        if (triggeredForSession) return
        triggeredForSession = true
        shouldRun = false
        cancelPendingRunnables()
        destroyRecognizerInternal()
        onWakeTriggered(command?.takeIf { it.isNotBlank() })
    }

    companion object {
        private val WAKE_REGEX = Regex(
            pattern = """(?:^|\s|,)(?:হেই\s+|হে\s+|ও\s+|এই\s+|hey\s+|hi\s+|ok\s+|okay\s+)?(?:বেবীকে|বেবী|বেবিকে|বেবি|বেবিই|baby|bebi|bebe|baybi)(?:$|\s|,|!|\?|।)""",
            option = RegexOption.IGNORE_CASE
        )

        fun containsWakeWord(text: String): Boolean {
            if (text.isBlank()) return false
            return WAKE_REGEX.containsMatchIn(text.trim())
        }

        fun extractCommandAfterWakeWord(text: String): String? {
            val trimmed = text.trim()
            val match = WAKE_REGEX.find(trimmed) ?: return null
            val after = trimmed.substring(match.range.last + 1)
                .trimStart(' ', ',', '।', '!', '?', '-', ':')
                .trim()
            return after.takeIf { it.isNotBlank() }
        }
    }
}
