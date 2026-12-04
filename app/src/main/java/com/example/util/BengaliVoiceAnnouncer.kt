package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.roundToLong

private const val TTS_TAG = "BengaliVoiceAnnouncer"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val GEMINI_TTS_TIMEOUT_MS = 12_000L
private const val DEFAULT_PCM_RATE = 24_000
private val RATE_REGEX = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)

@OptIn(PublicPreviewAPI::class)
class BengaliVoiceAnnouncer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activeSpeakJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null

    private var fallbackTts: TextToSpeech? = null
    private var isFallbackInitialized = false
    private var isFallbackInitializing = false
    private var pendingFallbackUtterance: String? = null

    private val geminiTtsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = GEMINI_TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice("Achird") // Warm, friendly human persona
                )
            }
        )
    }

    fun warmUp() {
        ensureFallbackTtsInitialized()
    }

    fun speak(message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return

        stopPlaybackOnly()
        activeSpeakJob?.cancel()
        activeSpeakJob = scope.launch {
            val playedViaGemini = try {
                speakWithGeminiHumanVoice(clean)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(TTS_TAG, "Gemini human TTS failed, falling back to device TTS: ${e.message}")
                false
            }
            if (!playedViaGemini) {
                speakWithFallbackTts(clean)
            }
        }
    }

    private suspend fun speakWithGeminiHumanVoice(text: String): Boolean {
        val styledPrompt = buildFriendlyDirectorPrompt(text)
        var detectedMime = "audio/L16;codec=pcm;rate=$DEFAULT_PCM_RATE"
        var sampleRate = DEFAULT_PCM_RATE
        var audioTrack: AudioTrack? = null
        var totalFramesWritten = 0L
        val nonPcmBuffer = ByteArrayOutputStream()
        var isRawPcm = true
        var receivedAnyAudio = false

        try {
            withTimeout(GEMINI_TTS_TIMEOUT_MS) {
                geminiTtsModel.generateContentStream(styledPrompt).collect { chunk ->
                    val parts = chunk.candidates.firstOrNull()?.content?.parts.orEmpty()
                    for (part in parts) {
                        val audioPart = part as? InlineDataPart ?: continue
                        val bytes = audioPart.inlineData
                        if (bytes.isEmpty()) continue
                        receivedAnyAudio = true

                        if (audioPart.mimeType.isNotBlank()) {
                            detectedMime = audioPart.mimeType
                        }
                        val lowerMime = detectedMime.lowercase(Locale.US)
                        sampleRate = RATE_REGEX.find(lowerMime)?.groupValues?.getOrNull(1)?.toIntOrNull()
                            ?: DEFAULT_PCM_RATE

                        if ("pcm" in lowerMime || "l16" in lowerMime) {
                            isRawPcm = true
                            val track = audioTrack ?: createStreamingPcmTrack(sampleRate).also {
                                audioTrack = it
                                activeAudioTrack = it
                                it.play()
                            }
                            val writtenBytes = writePcmBlocking(track, bytes)
                            totalFramesWritten += (writtenBytes / 2L)
                        } else {
                            isRawPcm = false
                            nonPcmBuffer.write(bytes)
                        }
                    }
                }
            }

            if (!receivedAnyAudio) {
                return false
            }

            if (isRawPcm && audioTrack != null) {
                waitForAudioTrackDrain(audioTrack!!, totalFramesWritten, sampleRate)
                releaseAudioTrack(audioTrack)
                return true
            }

            val encodedBytes = nonPcmBuffer.toByteArray()
            if (encodedBytes.isNotEmpty()) {
                return playEncodedAudioBytes(encodedBytes, detectedMime)
            }
            return false
        } catch (e: CancellationException) {
            releaseAudioTrack(audioTrack)
            throw e
        } catch (e: Throwable) {
            releaseAudioTrack(audioTrack)
            throw e
        }
    }

    private fun buildFriendlyDirectorPrompt(transcript: String): String {
        return """
            # AUDIO PROFILE: Close Bengali Buddy
            ## SCENE
            A warm, relaxed voice chat where a helpful friend confirms an expense entry in natural everyday Bengali.

            ### DIRECTOR'S NOTES
            Style: Completely natural human Bengali voice, warm, upbeat, and friendly like a close buddy talking casually (ChatGPT Voice style). Expressive intonation with a friendly smile, zero robotic cadence.
            Pacing: Smooth conversational rhythm with natural pauses at commas.

            #### TRANSCRIPT
            $transcript
        """.trimIndent()
    }

    private fun createStreamingPcmTrack(sampleRate: Int): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun writePcmBlocking(track: AudioTrack, data: ByteArray): Int {
        var offset = 0
        while (offset < data.size) {
            val written = track.write(data, offset, data.size - offset, AudioTrack.WRITE_BLOCKING)
            if (written <= 0) break
            offset += written
        }
        return offset
    }

    private suspend fun waitForAudioTrackDrain(track: AudioTrack, totalFrames: Long, sampleRate: Int) {
        if (totalFrames <= 0L) return
        val maxWaitMs = ((totalFrames * 1000L) / sampleRate.coerceAtLeast(8000)) + 1500L
        val startMs = System.currentTimeMillis()
        while (System.currentTimeMillis() - startMs < maxWaitMs) {
            val head = try {
                track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
            } catch (_: Throwable) {
                break
            }
            if (head >= totalFrames) break
            delay(60L)
        }
        delay(120L)
    }

    private suspend fun playEncodedAudioBytes(bytes: ByteArray, mimeType: String): Boolean {
        val lower = mimeType.lowercase(Locale.US)
        if ("wav" in lower && bytes.size > 44) {
            val pcmData = bytes.copyOfRange(44, bytes.size)
            val rate = RATE_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: DEFAULT_PCM_RATE
            val track = createStreamingPcmTrack(rate)
            activeAudioTrack = track
            return try {
                track.play()
                val written = writePcmBlocking(track, pcmData)
                waitForAudioTrackDrain(track, written / 2L, rate)
                true
            } finally {
                releaseAudioTrack(track)
            }
        }

        val ext = when {
            "mp3" in lower || "mpeg" in lower -> "mp3"
            "ogg" in lower -> "ogg"
            "wav" in lower -> "wav"
            else -> "m4a"
        }
        val tempFile = File(appContext.cacheDir, "gemini_voice_${System.currentTimeMillis()}.$ext")
        return try {
            tempFile.writeBytes(bytes)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                prepare()
            }
            activeMediaPlayer = player
            player.start()
            while (player.isPlaying) {
                delay(80L)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TTS_TAG, "MediaPlayer playback failed: ${e.message}")
            false
        } finally {
            releaseMediaPlayer()
            try {
                tempFile.delete()
            } catch (_: Throwable) {
            }
        }
    }

    private fun ensureFallbackTtsInitialized() {
        if (isFallbackInitialized || isFallbackInitializing) return
        isFallbackInitializing = true
        try {
            fallbackTts = TextToSpeech(appContext) { status ->
                isFallbackInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    configureFallbackBengaliVoice()
                    isFallbackInitialized = true
                    val queued = pendingFallbackUtterance
                    pendingFallbackUtterance = null
                    if (!queued.isNullOrBlank()) {
                        speakFallbackInternal(queued)
                    }
                } else {
                    Log.w(TTS_TAG, "Device TextToSpeech init failed status=$status")
                }
            }
        } catch (e: Throwable) {
            isFallbackInitializing = false
            Log.w(TTS_TAG, "Device TextToSpeech unavailable: ${e.message}")
        }
    }

    private fun configureFallbackBengaliVoice() {
        val engine = fallbackTts ?: return
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            engine.setSpeechRate(1.02f)
            engine.setPitch(1.03f)

            val bestVoice = selectBestFallbackVoice(engine)
            if (bestVoice != null) {
                engine.voice = bestVoice
            } else {
                val bdResult = engine.setLanguage(Locale("bn", "BD"))
                if (bdResult == TextToSpeech.LANG_MISSING_DATA || bdResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val inResult = engine.setLanguage(Locale("bn", "IN"))
                    if (inResult == TextToSpeech.LANG_MISSING_DATA || inResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale("bn"))
                    }
                }
            }
        } catch (e: Throwable) {
            Log.w(TTS_TAG, "Unable to configure fallback Bengali voice: ${e.message}")
        }
    }

    private fun selectBestFallbackVoice(engine: TextToSpeech): AndroidTtsVoice? {
        val voices = try {
            engine.voices
        } catch (_: Throwable) {
            null
        } ?: return null

        return voices
            .filter { it.locale.language.equals("bn", ignoreCase = true) }
            .maxByOrNull { voice ->
                var score = voice.quality
                if (voice.locale.country.equals("BD", ignoreCase = true)) score += 100
                if (!voice.isNetworkConnectionRequired) score += 20
                score
            }
    }

    private fun speakWithFallbackTts(message: String) {
        if (!isFallbackInitialized) {
            pendingFallbackUtterance = message
            ensureFallbackTtsInitialized()
            return
        }
        speakFallbackInternal(message)
    }

    private fun speakFallbackInternal(message: String) {
        val engine = fallbackTts ?: return
        try {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            engine.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                params,
                "bikash_hisab_${System.currentTimeMillis()}"
            )
        } catch (e: Throwable) {
            Log.w(TTS_TAG, "Fallback TTS speak failed: ${e.message}")
        }
    }

    private fun releaseAudioTrack(track: AudioTrack?) {
        val target = track ?: activeAudioTrack ?: return
        try {
            if (target.playState == AudioTrack.PLAYSTATE_PLAYING) {
                target.stop()
            }
            target.release()
        } catch (_: Throwable) {
        }
        if (activeAudioTrack === target) {
            activeAudioTrack = null
        }
    }

    private fun releaseMediaPlayer() {
        try {
            activeMediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Throwable) {
        }
        activeMediaPlayer = null
    }

    private fun stopPlaybackOnly() {
        pendingFallbackUtterance = null
        releaseAudioTrack(activeAudioTrack)
        releaseMediaPlayer()
        try {
            fallbackTts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun stop() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        stopPlaybackOnly()
    }

    fun shutdown() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        stopPlaybackOnly()
        scope.cancel()
        isFallbackInitialized = false
        isFallbackInitializing = false
        try {
            fallbackTts?.shutdown()
        } catch (_: Throwable) {
        }
        fallbackTts = null
    }

    companion object {
        private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

        fun toBengaliDigits(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                if (ch in '0'..'9') {
                    sb.append(BENGALI_DIGITS[ch - '0'])
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        fun formatBengaliAmount(amount: Double): String {
            val roundedTwo = (amount * 100.0).roundToLong()
            val whole = roundedTwo / 100L
            val fraction = kotlin.math.abs(roundedTwo % 100L)
            val raw = if (fraction == 0L) {
                whole.toString()
            } else if (fraction % 10L == 0L) {
                "$whole.${fraction / 10L}"
            } else {
                String.format(Locale.US, "%d.%02d", whole, fraction)
            }
            return toBengaliDigits(raw)
        }

        fun currencyWordInBengali(currencyCode: String): String {
            return when (currencyCode.uppercase(Locale.US)) {
                "INR", "BDT" -> "টাকা"
                "USD" -> "ডলার"
                "EUR" -> "ইউরো"
                "GBP" -> "পাউন্ড"
                "SAR" -> "রিয়াল"
                "AED" -> "দিরহাম"
                else -> "টাকা"
            }
        }

        fun buildExpenseAddedMessage(
            description: String,
            categoryNameBn: String?,
            amount: Double,
            currencyCode: String
        ): String {
            val itemLabel = when {
                description.isBlank() || description.equals("Daily Expense", ignoreCase = true) ->
                    categoryNameBn?.takeIf { it.isNotBlank() } ?: "নতুন খরচ"
                else -> description.trim()
            }
            val amtText = formatBengaliAmount(amount)
            val unit = currencyWordInBengali(currencyCode)
            return "আরে বস, $itemLabel, $amtText $unit অ্যাড করে দিয়েছি!"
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
            val unit = currencyWordInBengali(currencyCode)
            val total = items.sumOf { it.second }
            val shown = items.take(3).joinToString(", ") { (desc, amt) ->
                "${desc.trim().ifBlank { "খরচ" }} ${formatBengaliAmount(amt)} $unit"
            }
            val extra = if (items.size > 3) " সহ আরও ${toBengaliDigits((items.size - 3).toString())}টি খরচ" else ""
            return "আরে বস, $shown$extra, মোট ${formatBengaliAmount(total)} $unit অ্যাড করে দিয়েছি!"
        }

        fun buildBudgetAddedMessage(
            budgetType: String,
            categoryNameBn: String?,
            amount: Double,
            currencyCode: String
        ): String {
            val label = if (budgetType == "monthly") {
                "মাসিক বাজেট"
            } else {
                "${categoryNameBn?.takeIf { it.isNotBlank() } ?: "ক্যাটাগরি"} বাজেট"
            }
            val amtText = formatBengaliAmount(amount)
            val unit = currencyWordInBengali(currencyCode)
            return "আরে বস, $label $amtText $unit অ্যাড করে দিয়েছি!"
        }

        fun buildRecurringAddedMessage(
            title: String,
            amount: Double,
            currencyCode: String
        ): String {
            val cleanTitle = title.trim().ifBlank { "নিয়মিত বিল" }
            val amtText = formatBengaliAmount(amount)
            val unit = currencyWordInBengali(currencyCode)
            return "আরে বস, $cleanTitle বিল, $amtText $unit অ্যাড করে দিয়েছি!"
        }

        fun buildCategoryAddedMessage(nameBn: String): String {
            val cleanName = nameBn.trim().ifBlank { "নতুন" }
            return "আরে বস, $cleanName ক্যাটাগরি অ্যাড করে দিয়েছি!"
        }
    }
}
