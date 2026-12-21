package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidTtsVoice
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sin

private const val VOICE_TAG = "BengaliVoiceEngine"
private val SPEECH_MARKUP_REGEX = Regex("[*_`#~]+")
private val SPEECH_WHITESPACE_REGEX = Regex("\\s+")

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
    val sampleLineBn: String,
    val vocalDirectionEn: String,
    val fallbackPitch: Float = 1.0f,
    val fallbackRate: Float = 0.98f,
    val isFeaturedHuman: Boolean = false
)

object AiVoiceCatalog {
    val voices: List<AiVoiceModel> = listOf(
        // Female Ultra-Natural Human Voices (8)
        AiVoiceModel(
            id = "Sulafat",
            displayNameBn = "সুহানা",
            displayNameEn = "Suhana (Sulafat)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "একদম মানুষের মতো উষ্ণ, ঘরোয়া ও প্রাণবন্ত কণ্ঠ",
            toneDescEn = "Ultra-warm, intimate & lifelike human",
            sampleLineBn = "হ্যালো বিকাশ! আমি সুহানা। কেমন আছো আজ? চলো গল্প করতে করতে হিসাবটাও গুছিয়ে নিই।",
            vocalDirectionEn = "warm intimate natural female companion speaking gently face-to-face with subtle warmth and natural breaths",
            fallbackPitch = 1.02f,
            fallbackRate = 0.97f,
            isFeaturedHuman = true
        ),
        AiVoiceModel(
            id = "Vindemiatrix",
            displayNameBn = "সায়ন্তনী",
            displayNameEn = "Sayantani (Vindemiatrix)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "মায়াময়, ধীরস্থির ও আবেগঘন বাস্তব কণ্ঠ",
            toneDescEn = "Gentle, soulful & deeply natural",
            sampleLineBn = "সারাদিনের ব্যস্ততা একটু পাশে রাখো বিকাশ। আমি সায়ন্তনী, মন খুলে বলো আজ দিনটা কেমন গেল।",
            vocalDirectionEn = "soft soulful empathetic female voice with unhurried human cadence, gentle warmth, and natural pauses",
            fallbackPitch = 0.99f,
            fallbackRate = 0.94f,
            isFeaturedHuman = true
        ),
        AiVoiceModel(
            id = "Kore",
            displayNameBn = "রাইমা",
            displayNameEn = "Raima (Kore)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "প্রাণবন্ত, মিষ্টি ও বন্ধুসুলভ",
            toneDescEn = "Warm, lively & friendly",
            sampleLineBn = "হ্যালো! আমি রাইমা। আজকের হিসাব আর গল্প দুটোই দারুণ জমবে, বলো কী খবর?",
            vocalDirectionEn = "lively sweet friendly young woman speaking spontaneously with cheerful conversational energy",
            fallbackPitch = 1.04f,
            fallbackRate = 0.99f
        ),
        AiVoiceModel(
            id = "Aoede",
            displayNameBn = "অদিতি",
            displayNameEn = "Aditi (Aoede)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "কোমল, স্বাভাবিক ও আন্তরিক",
            toneDescEn = "Soft, natural & caring",
            sampleLineBn = "কেমন আছো বিকাশ? আমি অদিতি, বলো আজ কী নিয়ে কথা বলবে।",
            vocalDirectionEn = "soft sincere caring woman speaking in an authentic everyday conversational voice",
            fallbackPitch = 1.01f,
            fallbackRate = 0.96f
        ),
        AiVoiceModel(
            id = "Achernar",
            displayNameBn = "ইরা",
            displayNameEn = "Ira (Achernar)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "মিষ্টি, প্রাণখোলা ও আড্ডাবাজ মানুষের কণ্ঠ",
            toneDescEn = "Soft, expressive & conversational",
            sampleLineBn = "আরে, অনেকক্ষণ পর কথা হলো! বলো আজ কোথায় কত খরচ হলো, এক্ষুনি লিখে রাখছি।",
            vocalDirectionEn = "expressive light-hearted female friend chatting naturally with genuine warmth and conversational ease",
            fallbackPitch = 1.05f,
            fallbackRate = 1.00f,
            isFeaturedHuman = true
        ),
        AiVoiceModel(
            id = "Leda",
            displayNameBn = "মেঘলা",
            displayNameEn = "Meghla (Leda)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "শান্ত, মধুর ও যত্নশীল",
            toneDescEn = "Calm, gentle & soothing",
            sampleLineBn = "হাই, চিন্তার কিছু নেই। আমি মেঘলা, ধীরে সুস্থে বলো কী সাহায্য লাগবে।",
            vocalDirectionEn = "calm soothing affectionate female voice with gentle human inflection",
            fallbackPitch = 0.98f,
            fallbackRate = 0.95f
        ),
        AiVoiceModel(
            id = "Zephyr",
            displayNameBn = "তারা",
            displayNameEn = "Tara (Zephyr)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "উচ্ছ্বসিত, হাসিখুশি ও চটপটে",
            toneDescEn = "Bright, cheerful & expressive",
            sampleLineBn = "হেই বিকাশ! দারুণ লাগছে কথা বলে। বলো আজ নতুন কী লিখব?",
            vocalDirectionEn = "bright cheerful animated female voice speaking with lively human expression",
            fallbackPitch = 1.06f,
            fallbackRate = 1.02f
        ),
        AiVoiceModel(
            id = "Laomedeia",
            displayNameBn = "তৃষা",
            displayNameEn = "Trisha (Laomedeia)",
            gender = VoiceGender.FEMALE,
            toneDescBn = "হাসিখুশি, চনমনে ও স্বাভাবিক কণ্ঠ",
            toneDescEn = "Upbeat, bright & natural",
            sampleLineBn = "হ্যালো! আমি তৃষা। আজকের বাজেট আর খরচ একসাথে ঝটপট সামলে নিই, চলো!",
            vocalDirectionEn = "upbeat natural woman with engaging conversational rhythm and crisp human articulation",
            fallbackPitch = 1.03f,
            fallbackRate = 1.01f
        ),

        // Male Ultra-Natural Human Voices (7)
        AiVoiceModel(
            id = "Achird",
            displayNameBn = "সৌরভ",
            displayNameEn = "Sourav (Achird)",
            gender = VoiceGender.MALE,
            toneDescBn = "একদম বন্ধুর মতো সহজ, স্বাভাবিক ও বাস্তব কণ্ঠ",
            toneDescEn = "Relatable, warm & deeply human",
            sampleLineBn = "কী খবর বস? আমি সৌরভ। একদম চাপ নিয়ো না, গল্প করতে করতেই আজকের সব হিসাব সেরে ফেলব।",
            vocalDirectionEn = "friendly relatable everyday man speaking casually like a real best friend with warm tone and natural breaths",
            fallbackPitch = 0.93f,
            fallbackRate = 0.98f,
            isFeaturedHuman = true
        ),
        AiVoiceModel(
            id = "Enceladus",
            displayNameBn = "আরিয়ান",
            displayNameEn = "Aryan (Enceladus)",
            gender = VoiceGender.MALE,
            toneDescBn = "নরম, প্রাণবন্ত ও বাস্তবসম্মত শ্বাস-প্রশ্বাসের কণ্ঠ",
            toneDescEn = "Soft, breathy & ultra-natural human",
            sampleLineBn = "হ্যালো বিকাশ, আমি আরিয়ান। মন খুলে বলো, আজকের কথা আর খরচ দুটোই শুনছি।",
            vocalDirectionEn = "soft breathy calm male voice with realistic human proximity, gentle warmth, and unhurried conversational pauses",
            fallbackPitch = 0.91f,
            fallbackRate = 0.95f,
            isFeaturedHuman = true
        ),
        AiVoiceModel(
            id = "Puck",
            displayNameBn = "আবির",
            displayNameEn = "Abir (Puck)",
            gender = VoiceGender.MALE,
            toneDescBn = "হাসিখুশি, চনমনে ও বন্ধুত্বপূর্ণ",
            toneDescEn = "Upbeat, warm & friendly",
            sampleLineBn = "হেই বস! আমি আবির। বলো আজকের দিনটা কেমন যাচ্ছে?",
            vocalDirectionEn = "upbeat warm playful young man talking naturally like a close buddy",
            fallbackPitch = 0.95f,
            fallbackRate = 1.01f
        ),
        AiVoiceModel(
            id = "Charon",
            displayNameBn = "অর্ণব",
            displayNameEn = "Arnab (Charon)",
            gender = VoiceGender.MALE,
            toneDescBn = "গম্ভীর, শান্ত ও ভরসাযোগ্য",
            toneDescEn = "Deep, steady & reliable",
            sampleLineBn = "আমি অর্ণব বলছি বিকাশ। তোমার সব হিসাব-নিকাশ একদম গুছিয়ে রাখব।",
            vocalDirectionEn = "deep resonant trustworthy man speaking calmly and reassuringly with realistic human tone",
            fallbackPitch = 0.87f,
            fallbackRate = 0.95f
        ),
        AiVoiceModel(
            id = "Fenrir",
            displayNameBn = "নীল",
            displayNameEn = "Neel (Fenrir)",
            gender = VoiceGender.MALE,
            toneDescBn = "উদ্যমী, স্মার্ট ও আত্মবিশ্বাসী",
            toneDescEn = "Energetic, smart & confident",
            sampleLineBn = "ও বস! চলো আজকের বাজেট আর খরচ একসাথে ঝটপট দেখে নিই।",
            vocalDirectionEn = "energetic confident sharp male friend speaking naturally with lively human rhythm",
            fallbackPitch = 0.92f,
            fallbackRate = 1.02f
        ),
        AiVoiceModel(
            id = "Orus",
            displayNameBn = "রোহন",
            displayNameEn = "Rohan (Orus)",
            gender = VoiceGender.MALE,
            toneDescBn = "আন্তরিক, স্থির ও সহানুভূতিশীল",
            toneDescEn = "Sincere, calm & supportive",
            sampleLineBn = "কেমন আছো বিকাশ? আমি রোহন, যেকোনো কথা নিশ্চিন্তে বলো।",
            vocalDirectionEn = "sincere empathetic grounded man speaking warmly and attentively",
            fallbackPitch = 0.90f,
            fallbackRate = 0.96f
        ),
        AiVoiceModel(
            id = "Umbriel",
            displayNameBn = "কবীর",
            displayNameEn = "Kabir (Umbriel)",
            gender = VoiceGender.MALE,
            toneDescBn = "গভীর, আড্ডাবাজ ও বন্ধুভাবাপন্ন",
            toneDescEn = "Rich, warm & conversational",
            sampleLineBn = "আরে বস! আজ একটু আড্ডা দেওয়া যাক, সাথে হিসাবটাও সেরে ফেলব।",
            vocalDirectionEn = "rich warm relaxed man chatting easily like an evening conversation with a close friend",
            fallbackPitch = 0.88f,
            fallbackRate = 0.97f,
            isFeaturedHuman = true
        )
    )

    val femaleVoices: List<AiVoiceModel> = voices.filter { it.gender == VoiceGender.FEMALE }
    val maleVoices: List<AiVoiceModel> = voices.filter { it.gender == VoiceGender.MALE }

    fun findById(id: String): AiVoiceModel =
        voices.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: voices.first()
}

class BengaliVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var activeSpeakJob: Job? = null
    private var levelPulseJob: Job? = null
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

    private val _activeVoiceEngineLabel = MutableStateFlow("অফলাইন ভয়েস ইঞ্জিন · ১০০% লোকাল")
    val activeVoiceEngineLabel: StateFlow<String> = _activeVoiceEngineLabel.asStateFlow()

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
        val locales = listOf(
            Locale.forLanguageTag("bn-BD"),
            Locale.forLanguageTag("bn-IN"),
            Locale.forLanguageTag("bn")
        )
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

                // Ensure audio mode is normal media output (keeps Bluetooth in normal mode, never calling mode)
                resetAudioModeForPlayback()

                // 100% Offline On-Device TTS — instant response with zero internet calls
                _isSynthesizing.value = false
                _activeVoiceEngineLabel.value = "অফলাইন ভয়েস ইঞ্জিন · ১০০% লোকাল"
                val playedOffline = speakWithLocalBengaliTts(cleanText, voiceModel)
                if (!playedOffline) {
                    _lastVoiceError.value = "অফলাইন ভয়েস প্লে করা যায়নি — ফোনের Settings > Text-to-Speech থেকে বাংলা/हिंदी অফলাইন ভয়েস ডেটা চালু করুন।"
                }
                onComplete?.invoke()
            } catch (e: CancellationException) {
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _speechLevel.value = 0f
                throw e
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "Offline speak error: ${e.message}")
                _isSynthesizing.value = false
                _isSpeaking.value = false
                _speechLevel.value = 0f
                _lastVoiceError.value = "অফলাইন ভয়েস চালু হতে সমস্যা হয়েছে — আবার চেষ্টা করুন।"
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
        try {
            androidTts?.stop()
        } catch (_: Exception) {
        }
        abandonAudioFocus()
    }

    fun releaseForBackground() {
        stop()
        try {
            androidTts?.shutdown()
        } catch (_: Exception) {
        }
        androidTts = null
        androidTtsReady = false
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

    private fun detectSpokenLanguage(text: String): String {
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        if (hasBengali) return "bn"
        val hasHindi = text.any { it in '\u0900'..'\u097F' }
        if (hasHindi) return "hi"
        return "bn"
    }

    private fun applyBestLocaleForLanguage(tts: TextToSpeech, langCode: String): Boolean {
        val locales = when (langCode) {
            "hi" -> listOf(Locale.forLanguageTag("hi-IN"), Locale.forLanguageTag("hi"))
            else -> listOf(
                Locale.forLanguageTag("bn-BD"),
                Locale.forLanguageTag("bn-IN"),
                Locale.forLanguageTag("bn")
            )
        }
        for (loc in locales) {
            val res = tts.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return applyBestBengaliLocale(tts)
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

        val langCode = detectSpokenLanguage(spokenText)
        configureTtsAudioAttributes(tts)
        val installedLocalVoice = pickBestInstalledVoiceForLanguage(tts.voices.orEmpty(), voiceModel, langCode)

        // First attempt: best installed local voice matching spoken language & requested gender
        if (installedLocalVoice != null) {
            val ok = runSingleTtsUtterance(
                tts = tts,
                spokenText = spokenText,
                voice = installedLocalVoice,
                voiceModel = voiceModel,
                langCode = langCode,
                matchedGender = voiceMatchesGender(installedLocalVoice.name, voiceModel.gender)
            )
            if (ok) return true
        }

        // Second attempt: default system locale for detected language without forcing a specific voice object
        return runSingleTtsUtterance(
            tts = tts,
            spokenText = spokenText,
            voice = null,
            voiceModel = voiceModel,
            langCode = langCode,
            matchedGender = false
        )
    }

    private suspend fun runSingleTtsUtterance(
        tts: TextToSpeech,
        spokenText: String,
        voice: AndroidTtsVoice?,
        voiceModel: AiVoiceModel,
        langCode: String,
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
                        applyBestLocaleForLanguage(tts, langCode)
                    }
                } else {
                    applyBestLocaleForLanguage(tts, langCode)
                }

                // Subtle natural persona pitch/rate tuning for human-like cadence even offline
                val pitch = when {
                    matchedGender -> voiceModel.fallbackPitch.coerceIn(0.92f, 1.06f)
                    voiceModel.gender == VoiceGender.MALE -> (voiceModel.fallbackPitch - 0.04f).coerceIn(0.84f, 0.96f)
                    else -> (voiceModel.fallbackPitch + 0.03f).coerceIn(1.00f, 1.08f)
                }
                tts.setPitch(pitch)
                tts.setSpeechRate(voiceModel.fallbackRate.coerceIn(0.92f, 1.04f))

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
        val femaleHints = listOf(
            "bnf", "bna", "bnd", "bnx", "ban", "hif", "hia", "hic", "hid",
            "female", "woman", "sfb", "sfa", "kfb", "sfh"
        )
        val maleHints = listOf(
            "bnm", "bnb", "bne", "bnc", "him", "hib", "hie",
            "male", "man", "smb", "sma", "kmb", "smh"
        )
        val hints = if (gender == VoiceGender.MALE) maleHints else femaleHints
        return hints.any { it in name }
    }

    private fun pickBestInstalledVoiceForLanguage(
        allVoices: Set<AndroidTtsVoice>,
        target: AiVoiceModel,
        langCode: String
    ): AndroidTtsVoice? {
        val matchingVoices = allVoices.filter { v ->
            val isLang = v.locale.language.equals(langCode, ignoreCase = true)
            val isNotInstalled = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            isLang && !isNotInstalled
        }
        if (matchingVoices.isEmpty()) return null

        // Strictly prefer offline local voices so TTS never blocks or fails when internet is off
        val offlineOnlyVoices = matchingVoices.filter { v ->
            !v.isNetworkConnectionRequired && "network" !in v.name.lowercase(Locale.US)
        }
        val pool = offlineOnlyVoices.ifEmpty { matchingVoices }

        return pool.maxByOrNull { v ->
            val name = v.name.lowercase(Locale.US)
            var score = 0
            if (!v.isNetworkConnectionRequired && "network" !in name) {
                score += 200
            }
            if ("local" in name) {
                score += 30
            }
            score += when {
                v.quality >= AndroidTtsVoice.QUALITY_VERY_HIGH -> 45
                v.quality >= AndroidTtsVoice.QUALITY_HIGH -> 35
                v.quality >= AndroidTtsVoice.QUALITY_NORMAL -> 20
                else -> 5
            }
            if (voiceMatchesGender(name, target.gender)) {
                score += 55
            }
            if (v.locale.country.equals("BD", ignoreCase = true) || v.locale.country.equals("IN", ignoreCase = true)) {
                score += 12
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

    private fun sanitizeForSpeech(text: String): String =
        text.replace(SPEECH_MARKUP_REGEX, " ")
            .replace(SPEECH_WHITESPACE_REGEX, " ")
            .trim()

    private fun resetAudioModeForPlayback() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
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
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }
}
