package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

private const val VOICE_TAG = "BengaliVoiceEngine"
private const val GEMINI_TTS_MODEL = "gemini-3.1-flash-tts-preview"
private const val TTS_TIMEOUT_MS = 11_000L
private const val COOLDOWN_MS = 35_000L

enum class VoiceGender(val key: String, val labelBn: String, val labelEn: String) {
    FEMALE("female", "মহিলা কণ্ঠ", "Female"),
    MALE("male", "পুরুষ কণ্ঠ", "Male")
}

data class AiVoiceModel(
    val id: String,
    val displayNameBn: String,
    val displayNameEn: String,
    val gender: VoiceGender,
    val toneDescBn: String,
    val toneDescEn: String,
    val sampleLineBn: String
)

object AiVoiceCatalog {
    val voices: List<AiVoiceModel> = listOf(
        AiVoiceModel(
            id = "Kore",
            displayNameBn = "রাইমা",
            displayNameEn = "Raima (Kore)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "প্রাণবন্ত, মিষ্টি ও বন্ধুসুলভ",
            toneDescEn = "Warm, lively & friendly",
            sampleLineBn = "হ্যালো বস! আমি রাইমা। আপনার হিসাব আর গল্প দুটোই আজ দারুণ জমবে!"
        ),
        AiVoiceModel(
            id = "Aoede",
            displayNameBn = "অদিতি",
            displayNameEn = "Aditi (Aoede)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "কোমল, স্বাভাবিক ও আন্তরিক",
            toneDescEn = "Soft, natural & caring",
            sampleLineBn = "নমস্কার বস, কেমন আছেন? আমি অদিতি, আপনার সব কথা মন দিয়ে শুনছি।"
        ),
        AiVoiceModel(
            id = "Leda",
            displayNameBn = "মেঘলা",
            displayNameEn = "Meghla (Leda)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "শান্ত, মধুর ও যত্নশীল",
            toneDescEn = "Calm, gentle & soothing",
            sampleLineBn = "হাই বস, চিন্তার কিছু নেই। আমি মেঘলা, পাশে আছি সবসময়।"
        ),
        AiVoiceModel(
            id = "Zephyr",
            displayNameBn = "তারা",
            displayNameEn = "Tara (Zephyr)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "উচ্ছ্বসিত, হাসিখুশি ও চটপটে",
            toneDescEn = "Bright, cheerful & expressive",
            sampleLineBn = "আরে বস! দারুণ লাগছে কথা বলে। বলুন আজ কী খরচ লিখব?"
        ),
        AiVoiceModel(
            id = "Puck",
            displayNameBn = "আবির",
            displayNameEn = "Abir (Puck)",
            gender = VoiceGender.MALE,
            toneDescBn = "হাসিখুশি, চনমনে ও বন্ধুত্বপূর্ণ",
            toneDescEn = "Upbeat, warm & friendly",
            sampleLineBn = "হ্যালো বস! আমি আবির। বলুন আজকের দিনটা কেমন যাচ্ছে?"
        ),
        AiVoiceModel(
            id = "Charon",
            displayNameBn = "অর্ণব",
            displayNameEn = "Arnab (Charon)",
            gender = VoiceGender.MALE,
            toneDescBn = "গম্ভীর, শান্ত ও ভরসাযোগ্য",
            toneDescEn = "Deep, steady & reliable",
            sampleLineBn = "বস, আমি অর্ণব বলছি। আপনার সব হিসাব-নিকাশ একদম গুছিয়ে রাখব।"
        ),
        AiVoiceModel(
            id = "Fenrir",
            displayNameBn = "নীল",
            displayNameEn = "Neel (Fenrir)",
            gender = VoiceGender.MALE,
            toneDescBn = "উদ্যমী, স্মার্ট ও আত্মবিশ্বাসী",
            toneDescEn = "Energetic, smart & confident",
            sampleLineBn = "ও বস! চলুন আজকের বাজেট আর খরচ একসাথে ঝটপট দেখে নিই।"
        ),
        AiVoiceModel(
            id = "Orus",
            displayNameBn = "রোহন",
            displayNameEn = "Rohan (Orus)",
            gender = VoiceGender.MALE,
            toneDescBn = "আন্তরিক, স্থির ও সহানুভূতিশীল",
            toneDescEn = "Sincere, calm & supportive",
            sampleLineBn = "কেমন আছেন বস? আমি রোহন, যেকোনো কথা মন খুলে বলুন।"
        ),
        AiVoiceModel(
            id = "Umbriel",
            displayNameBn = "কবীর",
            displayNameEn = "Kabir (Umbriel)",
            gender = VoiceGender.MALE,
            toneDescBn = "গভীর, আড্ডাবাজ ও বন্ধুভাবাপন্ন",
            toneDescEn = "Rich, warm & conversational",
            sampleLineBn = "আরে বস! আজ একটু আড্ডা দেওয়া যাক, সাথে হিসাবটাও সেরে ফেলব।"
        )
    )

    val femaleVoices: List<AiVoiceModel> = voices.filter { it.gender == VoiceGender.FEMALE }
    val maleVoices: List<AiVoiceModel> = voices.filter { it.gender == VoiceGender.MALE }

    fun findById(id: String): AiVoiceModel =
        voices.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: voices.first()
}

private data class SynthesizedAudio(
    val bytes: ByteArray,
    val extension: String,
    val isRawPcm16: Boolean,
    val sampleRate: Int
)

class BengaliVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val diskCacheDir = File(appContext.cacheDir, "ai_voice_cache").apply { mkdirs() }
    private val memoryCache = ConcurrentHashMap<String, SynthesizedAudio>()
    private val ttsModels = ConcurrentHashMap<String, GenerativeModel>()

    @Volatile
    private var geminiTtsCooldownUntilMs: Long = 0L

    private var activeSpeakJob: Job? = null
    private var levelPulseJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var activeAudioTrack: AudioTrack? = null
    private var activeTempFile: File? = null
    private var focusRequest: AudioFocusRequest? = null

    @Volatile
    private var androidTts: TextToSpeech? = null
    @Volatile
    private var androidTtsReady: Boolean = false
    @Volatile
    private var ttsInitDeferred: CompletableDeferred<Boolean> = CompletableDeferred()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizing = MutableStateFlow(false)
    val isSynthesizing: StateFlow<Boolean> = _isSynthesizing.asStateFlow()

    private val _speechLevel = MutableStateFlow(0f)
    val speechLevel: StateFlow<Float> = _speechLevel.asStateFlow()

    private val _lastVoiceError = MutableStateFlow<String?>(null)
    val lastVoiceError: StateFlow<String?> = _lastVoiceError.asStateFlow()

    init {
        initAndroidTtsFallback()
    }

    private fun initAndroidTtsFallback(forceReinit: Boolean = false) {
        if (!forceReinit && androidTtsReady && androidTts != null) return
        try {
            if (forceReinit) {
                try {
                    androidTts?.stop()
                    androidTts?.shutdown()
                } catch (_: Exception) {
                }
                androidTts = null
                androidTtsReady = false
            }
            val deferred = CompletableDeferred<Boolean>()
            ttsInitDeferred = deferred
            androidTts = TextToSpeech(appContext) { status ->
                val ok = (status == TextToSpeech.SUCCESS)
                androidTtsReady = ok
                if (ok) {
                    val tts = androidTts
                    if (tts != null) {
                        configureTtsAudioAttributes(tts)
                        applyBestBengaliLocale(tts)
                    }
                }
                if (!deferred.isCompleted) deferred.complete(ok)
            }
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "Fallback TextToSpeech init skipped: ${e.message}")
            if (!ttsInitDeferred.isCompleted) ttsInitDeferred.complete(false)
        }
    }

    private fun configureTtsAudioAttributes(tts: TextToSpeech) {
        try {
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "Could not set TTS AudioAttributes: ${e.message}")
        }
    }

    private fun applyBestBengaliLocale(tts: TextToSpeech): Boolean {
        val locales = listOf(Locale("bn", "BD"), Locale("bn", "IN"), Locale("bn"))
        for (loc in locales) {
            val res = tts.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return false
    }

    fun clearError() {
        _lastVoiceError.value = null
    }

    fun speak(
        text: String,
        voiceId: String,
        styleHint: String = "warm friendly natural Bengali human voice speaking to boss",
        manualApiKey: String = "",
        onComplete: (() -> Unit)? = null
    ) {
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isBlank()) {
            onComplete?.invoke()
            return
        }

        stop()
        _lastVoiceError.value = null

        val voiceModel = AiVoiceCatalog.findById(voiceId)
        activeSpeakJob = scope.launch {
            try {
                // Warn user politely if phone media volume is muted (0), while still playing audio
                val mediaVol = try {
                    audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                } catch (_: Exception) {
                    1
                }
                if (mediaVol == 0) {
                    _lastVoiceError.value = "ফোনের মিডিয়া ভলিউম বন্ধ (০) আছে — ভলিউম বাটন চেপে সাউন্ড বাড়ান বস।"
                }

                // Ensure audio mode is normal media output (not stuck in SpeechRecognizer mic routing)
                resetAudioModeForPlayback()

                _isSynthesizing.value = true
                val audio = resolveNeuralAudio(
                    spokenText = cleanText,
                    voice = voiceModel,
                    styleHint = styleHint,
                    manualApiKey = manualApiKey.trim()
                )
                _isSynthesizing.value = false

                var playedSuccessfully = false
                if (audio != null && audio.bytes.size > 64) {
                    playedSuccessfully = if (audio.isRawPcm16) {
                        playPcm16ViaAudioTrack(audio.bytes, audio.sampleRate)
                    } else {
                        playEncodedViaMediaPlayer(audio.bytes, audio.extension)
                    }
                    if (!playedSuccessfully) {
                        Log.w(VOICE_TAG, "Cloud audio playback returned false; falling back to local Bengali TTS")
                    }
                }

                if (!playedSuccessfully) {
                    val playedFallback = speakWithLocalBengaliTts(cleanText, voiceModel)
                    if (!playedFallback) {
                        _lastVoiceError.value = "ভয়েস প্লে করা যায়নি — ফোনের Google Text-to-Speech ও ভলিউম চেক করে আবার 'শুনুন' চাপুন।"
                    }
                }
                onComplete?.invoke()
            } catch (e: CancellationException) {
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _speechLevel.value = 0f
                throw e
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "Speak error: ${e.message}")
                _isSynthesizing.value = false
                val playedFallback = speakWithLocalBengaliTts(cleanText, voiceModel)
                if (!playedFallback) {
                    _lastVoiceError.value = "ভয়েস চালু হতে সমস্যা হয়েছে — আবার চেষ্টা করুন।"
                }
                onComplete?.invoke()
            }
        }
    }

    fun stop() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        stopLevelPulse()
        _isSynthesizing.value = false
        _isSpeaking.value = false
        _speechLevel.value = 0f
        releaseAudioTrack()
        releaseMediaPlayer()
        try {
            androidTts?.stop()
        } catch (_: Exception) {
        }
        abandonAudioFocus()
    }

    fun shutdown() {
        stop()
        try {
            androidTts?.shutdown()
        } catch (_: Exception) {
        }
        androidTts = null
        androidTtsReady = false
        scope.cancel()
    }

    private suspend fun resolveNeuralAudio(
        spokenText: String,
        voice: AiVoiceModel,
        styleHint: String,
        manualApiKey: String
    ): SynthesizedAudio? = withContext(Dispatchers.IO) {
        val cacheKey = buildCacheKey(voice.id, spokenText)
        memoryCache[cacheKey]?.let { return@withContext it }

        val cachedWavFile = File(diskCacheDir, "$cacheKey.wav")
        if (cachedWavFile.exists() && cachedWavFile.length() > 100L) {
            val bytes = cachedWavFile.readBytes()
            val parsed = parseAudioBytes(bytes, "audio/wav")
            if (parsed != null) {
                memoryCache[cacheKey] = parsed
                return@withContext parsed
            }
        }

        if (manualApiKey.isNotEmpty()) {
            val manualAudio = synthesizeViaManualRest(spokenText, voice, styleHint, manualApiKey)
            if (manualAudio != null && manualAudio.bytes.size > 64) {
                cacheAudio(cacheKey, cachedWavFile, manualAudio)
                return@withContext manualAudio
            }
            return@withContext null
        }

        val now = System.currentTimeMillis()
        if (now < geminiTtsCooldownUntilMs) {
            return@withContext null
        }

        val firebaseAudio = synthesizeViaFirebaseAi(spokenText, voice, styleHint)
        if (firebaseAudio != null && firebaseAudio.bytes.size > 64) {
            cacheAudio(cacheKey, cachedWavFile, firebaseAudio)
            return@withContext firebaseAudio
        }
        null
    }

    @OptIn(PublicPreviewAPI::class)
    private fun getOrCreateTtsModel(voiceName: String): GenerativeModel {
        return ttsModels.getOrPut(voiceName) {
            Firebase.ai.generativeModel(
                modelName = GEMINI_TTS_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceName))
                }
            )
        }
    }

    private suspend fun synthesizeViaFirebaseAi(
        spokenText: String,
        voice: AiVoiceModel,
        styleHint: String
    ): SynthesizedAudio? {
        return try {
            val model = getOrCreateTtsModel(voice.id)
            val prompt = buildTtsDirectorPrompt(voice, styleHint, spokenText)
            val response = withTimeout(TTS_TIMEOUT_MS) {
                model.generateContent(content { text(prompt) })
            }
            val audioPart = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/") }
                ?: return null

            parseAudioBytes(audioPart.inlineData, audioPart.mimeType)
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Log.w(VOICE_TAG, "Firebase Gemini TTS timed out; falling back to local Bengali TTS")
                null
            } else {
                throw e
            }
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if ("429" in msg || "503" in msg || "quota" in msg || "exhausted" in msg || "overloaded" in msg) {
                geminiTtsCooldownUntilMs = System.currentTimeMillis() + COOLDOWN_MS
            }
            Log.w(VOICE_TAG, "Firebase Gemini TTS unavailable (${e.message}); using local Bengali TTS")
            null
        }
    }

    private suspend fun synthesizeViaManualRest(
        spokenText: String,
        voice: AiVoiceModel,
        styleHint: String,
        apiKey: String
    ): SynthesizedAudio? = withContext(Dispatchers.IO) {
        val aiStudioUrl = "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_TTS_MODEL:generateContent"
        val vertexExpressUrl = "https://aiplatform.googleapis.com/v1/publishers/google/models/$GEMINI_TTS_MODEL:generateContent"
        val endpoints = if (apiKey.startsWith("AQ.")) {
            listOf(vertexExpressUrl, aiStudioUrl)
        } else {
            listOf(aiStudioUrl, vertexExpressUrl)
        }

        val prompt = buildTtsDirectorPrompt(voice, styleHint, spokenText)
        val body = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voice.id)
                            )
                        )
                    )
                }
            )
        }

        for (endpointUrl in endpoints) {
            try {
                val url = URL(endpointUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 11_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("x-goog-api-key", apiKey)
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val code = conn.responseCode
                val raw = BufferedReader(
                    InputStreamReader(if (code in 200..299) conn.inputStream else conn.errorStream, Charsets.UTF_8)
                ).use { it.readText() }
                conn.disconnect()

                if (code !in 200..299) continue

                val root = JSONObject(raw)
                val parts = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: continue

                for (i in 0 until parts.length()) {
                    val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
                    val mime = inlineData.optString("mimeType")
                    val b64 = inlineData.optString("data")
                    if (mime.startsWith("audio/") && b64.isNotBlank()) {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        val parsed = parseAudioBytes(bytes, mime)
                        if (parsed != null) return@withContext parsed
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "Manual REST Gemini TTS attempt failed ($endpointUrl): ${e.message}")
            }
        }
        null
    }

    private fun parseAudioBytes(rawBytes: ByteArray, mimeType: String): SynthesizedAudio? {
        if (rawBytes.size < 64) return null
        val lowerMime = mimeType.lowercase(Locale.US)

        // 1. RIFF WAV header -> extract raw PCM directly if 16-bit mono PCM so AudioTrack plays it reliably
        if (rawBytes.size > 44 &&
            rawBytes[0] == 'R'.code.toByte() &&
            rawBytes[1] == 'I'.code.toByte() &&
            rawBytes[2] == 'F'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte()
        ) {
            val audioFormat = (rawBytes[20].toInt() and 0xFF) or ((rawBytes[21].toInt() and 0xFF) shl 8)
            val channels = (rawBytes[22].toInt() and 0xFF) or ((rawBytes[23].toInt() and 0xFF) shl 8)
            val sampleRate = (rawBytes[24].toInt() and 0xFF) or
                ((rawBytes[25].toInt() and 0xFF) shl 8) or
                ((rawBytes[26].toInt() and 0xFF) shl 16) or
                ((rawBytes[27].toInt() and 0xFF) shl 24)
            val bitsPerSample = (rawBytes[34].toInt() and 0xFF) or ((rawBytes[35].toInt() and 0xFF) shl 8)
            if (audioFormat == 1 && channels == 1 && bitsPerSample == 16 && sampleRate in 8000..48000) {
                val pcmPayload = rawBytes.copyOfRange(44, rawBytes.size)
                if (!hasAudiblePcmEnergy(pcmPayload)) return null
                return SynthesizedAudio(pcmPayload, "wav", isRawPcm16 = true, sampleRate = sampleRate)
            }
            return SynthesizedAudio(rawBytes, "wav", isRawPcm16 = false, sampleRate = 24_000)
        }

        // 2. MP3 (ID3 tag or MPEG sync frame)
        if ("mpeg" in lowerMime || "mp3" in lowerMime ||
            (rawBytes[0] == 'I'.code.toByte() && rawBytes[1] == 'D'.code.toByte() && rawBytes[2] == '3'.code.toByte()) ||
            ((rawBytes[0].toInt() and 0xFF) == 0xFF && (rawBytes[1].toInt() and 0xE0) == 0xE0)
        ) {
            return SynthesizedAudio(rawBytes, "mp3", isRawPcm16 = false, sampleRate = 24_000)
        }

        // 3. OGG / Opus
        if ("ogg" in lowerMime || "opus" in lowerMime ||
            (rawBytes[0] == 'O'.code.toByte() && rawBytes[1] == 'g'.code.toByte() &&
                rawBytes[2] == 'g'.code.toByte() && rawBytes[3] == 'S'.code.toByte())
        ) {
            return SynthesizedAudio(rawBytes, "ogg", isRawPcm16 = false, sampleRate = 24_000)
        }

        // 4. MP4 / M4A / AAC
        if ("mp4" in lowerMime || "aac" in lowerMime || "m4a" in lowerMime) {
            return SynthesizedAudio(rawBytes, "m4a", isRawPcm16 = false, sampleRate = 24_000)
        }

        // 5. Raw PCM 16-bit mono (e.g. audio/L16;codec=pcm;rate=24000 or audio/pcm)
        val sampleRate = Regex("rate=(\\d+)").find(lowerMime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24_000
        val alignedLen = rawBytes.size - (rawBytes.size % 2)
        if (alignedLen < 64) return null
        val pcmBytes = if (alignedLen == rawBytes.size) rawBytes else rawBytes.copyOf(alignedLen)
        if (!hasAudiblePcmEnergy(pcmBytes)) {
            Log.w(VOICE_TAG, "Discarding silent PCM audio buffer (${pcmBytes.size} bytes)")
            return null
        }
        return SynthesizedAudio(pcmBytes, "wav", isRawPcm16 = true, sampleRate = sampleRate.coerceIn(8000, 48000))
    }

    private fun hasAudiblePcmEnergy(pcm: ByteArray): Boolean {
        if (pcm.size < 4) return false
        var peak = 0
        var i = 0
        val step = (pcm.size / 400).coerceAtLeast(2) and 0x7FFFFFFE
        while (i + 1 < pcm.size) {
            val sample = (pcm[i].toInt() and 0xFF) or (pcm[i + 1].toInt() shl 8)
            val absVal = abs(sample)
            if (absVal > peak) peak = absVal
            if (peak > 40) return true
            i += step
        }
        return peak > 40
    }

    /**
     * Plays 16-bit mono PCM directly via Android AudioTrack for zero-overhead, rock-solid playback
     * on all physical Android phones and emulators.
     */
    private suspend fun playPcm16ViaAudioTrack(pcmBytes: ByteArray, sampleRate: Int): Boolean = withContext(Dispatchers.IO) {
        requestAudioFocus()
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                Log.w(VOICE_TAG, "Invalid AudioTrack minBufferSize: $minBuf")
                return@withContext false
            }
            val bufferSize = maxOf(minBuf * 2, 8192)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                Log.w(VOICE_TAG, "AudioTrack failed to initialize (state=${track.state})")
                return@withContext false
            }

            activeAudioTrack = track
            track.setVolume(AudioTrack.getMaxVolume())
            withContext(Dispatchers.Main.immediate) {
                _isSpeaking.value = true
            }
            track.play()

            val chunkSize = 2048
            var offset = 0
            while (offset < pcmBytes.size && isActive) {
                val toWrite = minOf(chunkSize, pcmBytes.size - offset)
                val written = track.write(pcmBytes, offset, toWrite)
                if (written < 0) {
                    Log.w(VOICE_TAG, "AudioTrack write error: $written")
                    return@withContext false
                }
                _speechLevel.value = computeChunkRmsLevel(pcmBytes, offset, toWrite)
                offset += written
            }

            // Wait briefly for the final hardware audio buffer to drain cleanly
            if (isActive) {
                delay(180L)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "AudioTrack playback failed: ${e.message}")
            false
        } finally {
            try {
                track?.pause()
                track?.flush()
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
            withContext(Dispatchers.Main.immediate) {
                _isSpeaking.value = false
                _speechLevel.value = 0f
            }
            abandonAudioFocus()
        }
    }

    private fun computeChunkRmsLevel(pcm: ByteArray, offset: Int, length: Int): Float {
        var sumSq = 0.0
        var samples = 0
        var i = offset
        val end = offset + length - 1
        while (i < end) {
            val s = (pcm[i].toInt() and 0xFF) or (pcm[i + 1].toInt() shl 8)
            sumSq += (s * s).toDouble()
            samples++
            i += 4
        }
        if (samples == 0) return 0.25f
        val rms = sqrt(sumSq / samples) / 14_000.0
        return rms.toFloat().coerceIn(0.18f, 1.0f)
    }

    private suspend fun playEncodedViaMediaPlayer(audioBytes: ByteArray, extension: String): Boolean {
        val tempFile = withContext(Dispatchers.IO) {
            File(appContext.cacheDir, "ai_voice_${System.currentTimeMillis()}.$extension").apply {
                writeBytes(audioBytes)
            }
        }
        activeTempFile = tempFile
        requestAudioFocus()

        val played = withTimeoutOrNull(45_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                try {
                    releaseMediaPlayer(deleteTempFile = false)
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setVolume(1.0f, 1.0f)
                        setDataSource(tempFile.absolutePath)
                        setOnPreparedListener { mp ->
                            _isSpeaking.value = true
                            startLevelPulse()
                            mp.start()
                        }
                        setOnCompletionListener {
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            releaseMediaPlayer()
                            abandonAudioFocus()
                            if (cont.isActive) cont.resume(true)
                        }
                        setOnErrorListener { _, what, extra ->
                            Log.w(VOICE_TAG, "MediaPlayer error what=$what extra=$extra")
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            releaseMediaPlayer()
                            abandonAudioFocus()
                            if (cont.isActive) cont.resume(false)
                            true
                        }
                        prepareAsync()
                    }
                    mediaPlayer = player
                } catch (e: Exception) {
                    Log.w(VOICE_TAG, "MediaPlayer failed: ${e.message}")
                    stopLevelPulse()
                    _isSpeaking.value = false
                    _speechLevel.value = 0f
                    releaseMediaPlayer()
                    abandonAudioFocus()
                    if (cont.isActive) cont.resume(false)
                }

                cont.invokeOnCancellation {
                    stopLevelPulse()
                    _isSpeaking.value = false
                    _speechLevel.value = 0f
                    releaseMediaPlayer()
                    abandonAudioFocus()
                }
            }
        } ?: false

        if (!played) {
            stopLevelPulse()
            _isSpeaking.value = false
            _speechLevel.value = 0f
            releaseMediaPlayer()
            abandonAudioFocus()
        }
        return played
    }

    private fun buildTtsDirectorPrompt(
        voice: AiVoiceModel,
        styleHint: String,
        spokenText: String
    ): String {
        val genderCue = if (voice.gender == VoiceGender.MALE) {
            "natural human Bengali male friend voice"
        } else {
            "natural human Bengali female friend voice"
        }
        return "Read the following Bengali line aloud naturally with genuine human emotion, expressive intonation, and warm conversational pacing ($genderCue; $styleHint). Do not add extra words:\n$spokenText"
    }

    private suspend fun speakWithLocalBengaliTts(
        spokenText: String,
        voiceModel: AiVoiceModel
    ): Boolean {
        if (!androidTtsReady || androidTts == null) {
            initAndroidTtsFallback(forceReinit = androidTts == null)
            withTimeoutOrNull(2_500L) {
                ttsInitDeferred.await()
            }
        }
        val tts = androidTts ?: return false
        if (!androidTtsReady) return false

        configureTtsAudioAttributes(tts)
        val installedLocalVoice = pickBestInstalledBengaliVoice(tts.voices.orEmpty(), voiceModel)

        // First attempt: best installed local Bengali voice matching requested gender
        if (installedLocalVoice != null) {
            val ok = runSingleTtsUtterance(
                tts = tts,
                spokenText = spokenText,
                voice = installedLocalVoice,
                voiceModel = voiceModel,
                matchedGender = voiceMatchesGender(installedLocalVoice.name, voiceModel.gender)
            )
            if (ok) return true
        }

        // Second attempt: default system Bengali locale without forcing a specific voice object
        return runSingleTtsUtterance(
            tts = tts,
            spokenText = spokenText,
            voice = null,
            voiceModel = voiceModel,
            matchedGender = false
        )
    }

    private suspend fun runSingleTtsUtterance(
        tts: TextToSpeech,
        spokenText: String,
        voice: AndroidTtsVoice?,
        voiceModel: AiVoiceModel,
        matchedGender: Boolean
    ): Boolean {
        requestAudioFocus()
        val startedFlag = CompletableDeferred<Boolean>()

        val result = suspendCancellableCoroutine<Boolean> { cont ->
            val utteranceId = "bikash_ai_${System.currentTimeMillis()}"
            var watchdogJob: Job? = null
            try {
                if (voice != null) {
                    val voiceRes = tts.setVoice(voice)
                    if (voiceRes != TextToSpeech.SUCCESS) {
                        applyBestBengaliLocale(tts)
                    }
                } else {
                    applyBestBengaliLocale(tts)
                }

                // Subtle natural pitch distinction only when a distinct gender voice wasn't available
                val pitch = when {
                    matchedGender -> 1.0f
                    voiceModel.gender == VoiceGender.MALE -> 0.88f
                    else -> 1.05f
                }
                tts.setPitch(pitch)
                tts.setSpeechRate(0.98f)

                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {
                        if (!startedFlag.isCompleted) startedFlag.complete(true)
                        scope.launch {
                            _isSpeaking.value = true
                            startLevelPulse()
                        }
                    }

                    override fun onDone(id: String?) {
                        watchdogJob?.cancel()
                        scope.launch {
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            abandonAudioFocus()
                            if (cont.isActive) cont.resume(true)
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        watchdogJob?.cancel()
                        scope.launch {
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            abandonAudioFocus()
                            if (cont.isActive) cont.resume(false)
                        }
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        Log.w(VOICE_TAG, "Android TTS onError code=$errorCode voice=${voice?.name}")
                        watchdogJob?.cancel()
                        scope.launch {
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            abandonAudioFocus()
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                })

                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                }
                val speakResult = tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (speakResult != TextToSpeech.SUCCESS) {
                    abandonAudioFocus()
                    if (cont.isActive) cont.resume(false)
                } else {
                    // Watchdog: if TTS engine hangs without firing onStart within 3.2s, abort so fallback can run
                    watchdogJob = scope.launch {
                        delay(3_200L)
                        if (!startedFlag.isCompleted && cont.isActive) {
                            Log.w(VOICE_TAG, "Android TTS utterance hung without starting; aborting voice=${voice?.name}")
                            try {
                                tts.stop()
                            } catch (_: Exception) {
                            }
                            stopLevelPulse()
                            _isSpeaking.value = false
                            _speechLevel.value = 0f
                            abandonAudioFocus()
                            cont.resume(false)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "Android TTS speak threw: ${e.message}")
                watchdogJob?.cancel()
                abandonAudioFocus()
                if (cont.isActive) cont.resume(false)
            }

            cont.invokeOnCancellation {
                watchdogJob?.cancel()
                try {
                    tts.stop()
                } catch (_: Exception) {
                }
                stopLevelPulse()
                _isSpeaking.value = false
                _speechLevel.value = 0f
                abandonAudioFocus()
            }
        }
        return result
    }

    private fun voiceMatchesGender(voiceName: String, gender: VoiceGender): Boolean {
        val name = voiceName.lowercase(Locale.US)
        val femaleHints = listOf("bnf", "bna", "bnd", "bnx", "ban", "female", "woman", "sfb", "sfa", "kfb")
        val maleHints = listOf("bnm", "bnb", "bne", "bnc", "male", "man", "smb", "sma", "kmb")
        val hints = if (gender == VoiceGender.MALE) maleHints else femaleHints
        return hints.any { it in name }
    }

    private fun pickBestInstalledBengaliVoice(
        allVoices: Set<AndroidTtsVoice>,
        target: AiVoiceModel
    ): AndroidTtsVoice? {
        val bnVoices = allVoices.filter { v ->
            val isBn = v.locale.language.equals("bn", ignoreCase = true)
            val isNotInstalled = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            isBn && !isNotInstalled
        }
        if (bnVoices.isEmpty()) return null

        // Strongly prefer INSTALLED LOCAL voices over network voices (network TTS voices frequently hang or stay silent)
        return bnVoices.maxByOrNull { v ->
            val name = v.name.lowercase(Locale.US)
            var score = 0
            if (!v.isNetworkConnectionRequired && "network" !in name) {
                score += 120
            }
            if ("local" in name) {
                score += 20
            }
            score += when {
                v.quality >= AndroidTtsVoice.QUALITY_VERY_HIGH -> 45
                v.quality >= AndroidTtsVoice.QUALITY_HIGH -> 35
                v.quality >= AndroidTtsVoice.QUALITY_NORMAL -> 20
                else -> 5
            }
            if (voiceMatchesGender(name, target.gender)) {
                score += 50
            }
            if (v.locale.country.equals("BD", ignoreCase = true) || v.locale.country.equals("IN", ignoreCase = true)) {
                score += 10
            }
            score
        }
    }

    private fun startLevelPulse() {
        stopLevelPulse()
        levelPulseJob = scope.launch {
            var tick = 0
            while (isActive && _isSpeaking.value) {
                val wave = abs(sin(tick * 0.42f)) * 0.72f + 0.22f
                _speechLevel.value = wave.coerceIn(0.15f, 1f)
                tick++
                delay(65L)
            }
            _speechLevel.value = 0f
        }
    }

    private fun stopLevelPulse() {
        levelPulseJob?.cancel()
        levelPulseJob = null
    }

    private fun releaseAudioTrack() {
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun releaseMediaPlayer(deleteTempFile: Boolean = true) {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
        if (deleteTempFile) {
            activeTempFile?.let { f ->
                try {
                    if (f.exists()) f.delete()
                } catch (_: Exception) {
                }
            }
            activeTempFile = null
        }
    }

    private fun wrapPcm16MonoAsWav(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        fun writeStr(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeStr("RIFF")
        writeIntLE(chunkSize)
        writeStr("WAVE")
        writeStr("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(channels)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(blockAlign)
        writeShortLE(bitsPerSample)
        writeStr("data")
        writeIntLE(dataSize)
        out.write(pcmData)
        return out.toByteArray()
    }

    private fun cacheAudio(key: String, diskFile: File, audio: SynthesizedAudio) {
        if (memoryCache.size > 30) memoryCache.clear()
        memoryCache[key] = audio
        try {
            val toSave = if (audio.isRawPcm16) {
                wrapPcm16MonoAsWav(audio.bytes, audio.sampleRate)
            } else {
                audio.bytes
            }
            diskFile.writeBytes(toSave)
        } catch (_: Exception) {
        }
    }

    private fun buildCacheKey(voiceId: String, spokenText: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$voiceId::$spokenText".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun sanitizeForSpeech(text: String): String =
        text.replace(Regex("[*_`#~]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun resetAudioModeForPlayback() {
        try {
            if (audioManager.mode != AudioManager.MODE_NORMAL) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        } catch (_: Exception) {
        }
    }

    private fun requestAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                focusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                focusRequest = null
            }
        } catch (_: Exception) {
        }
    }
}
