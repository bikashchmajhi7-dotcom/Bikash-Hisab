package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale
import kotlin.math.roundToLong

private const val TTS_TAG = "BengaliVoiceAnnouncer"

class BengaliVoiceAnnouncer(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isInitializing = false
    private var pendingUtterance: String? = null

    fun warmUp() {
        ensureInitialized()
    }

    private fun ensureInitialized() {
        if (isInitialized || isInitializing) return
        isInitializing = true
        try {
            tts = TextToSpeech(appContext) { status ->
                isInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    configureBengaliVoice()
                    isInitialized = true
                    val queued = pendingUtterance
                    pendingUtterance = null
                    if (!queued.isNullOrBlank()) {
                        speakInternal(queued)
                    }
                } else {
                    Log.w(TTS_TAG, "TextToSpeech initialization failed with status=$status")
                }
            }
        } catch (e: Throwable) {
            isInitializing = false
            Log.w(TTS_TAG, "TextToSpeech unavailable: ${e.message}")
        }
    }

    private fun configureBengaliVoice() {
        val engine = tts ?: return
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            engine.setSpeechRate(1.02f)
            engine.setPitch(1.03f)

            val bestVoice = selectBestBengaliVoice(engine)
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
            Log.w(TTS_TAG, "Unable to configure Bengali TTS voice: ${e.message}")
        }
    }

    private fun selectBestBengaliVoice(engine: TextToSpeech): Voice? {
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

    fun speak(message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return
        if (!isInitialized) {
            pendingUtterance = clean
            ensureInitialized()
            return
        }
        speakInternal(clean)
    }

    private fun speakInternal(message: String) {
        val engine = tts ?: return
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
            Log.w(TTS_TAG, "Failed to speak utterance: ${e.message}")
        }
    }

    fun stop() {
        pendingUtterance = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun shutdown() {
        pendingUtterance = null
        isInitialized = false
        isInitializing = false
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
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
            return "বস, $itemLabel, $amtText $unit অ্যাড করে দিয়েছি।"
        }

        fun buildMultipleExpensesAddedMessage(
            items: List<Pair<String, Double>>,
            currencyCode: String
        ): String {
            if (items.isEmpty()) return "বস, খরচ অ্যাড করে দিয়েছি।"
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
            return "বস, $shown$extra, মোট ${formatBengaliAmount(total)} $unit অ্যাড করে দিয়েছি।"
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
            return "বস, $label $amtText $unit অ্যাড করে দিয়েছি।"
        }

        fun buildRecurringAddedMessage(
            title: String,
            amount: Double,
            currencyCode: String
        ): String {
            val cleanTitle = title.trim().ifBlank { "নিয়মিত বিল" }
            val amtText = formatBengaliAmount(amount)
            val unit = currencyWordInBengali(currencyCode)
            return "বস, $cleanTitle বিল, $amtText $unit অ্যাড করে দিয়েছি।"
        }

        fun buildCategoryAddedMessage(nameBn: String): String {
            val cleanName = nameBn.trim().ifBlank { "নতুন" }
            return "বস, $cleanName ক্যাটাগরি অ্যাড করে দিয়েছি।"
        }
    }
}
