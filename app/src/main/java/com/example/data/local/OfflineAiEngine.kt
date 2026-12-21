package com.example.data.local

import com.example.data.preferences.AiChatTurn
import com.example.data.remote.AiFriendResponse
import com.example.data.remote.AiParsedBudget
import com.example.data.remote.AiParsedCategory
import com.example.data.remote.AiParsedExpense
import com.example.data.remote.AiParsedRecurring
import com.example.util.AppFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private data class ScoredOfflineResult(
    val response: AiFriendResponse,
    val confidenceScore: Int
)

/**
 * 100% On-Device Offline AI Engine for Bikash Hisab.
 * Works with ZERO internet connection, zero cloud APIs, and instant response latency.
 *
 * Upgraded for noisy offline voice recognition:
 * - Evaluates up to 5 N-best SpeechRecognizer candidates and selects the best-understood intent.
 * - Normalizes common offline Bengali, Hindi, Banglish, and Hinglish ASR mishearings.
 * - Uses Levenshtein fuzzy token matching for minor phonetic typos.
 * - Parses complete Bengali, Hindi, English, and Banglish/Hinglish spoken numbers (including সাড়ে / দেড় / আড়াই).
 * - Strictly speaks warm, natural Bengali (বাংলা) or Hindi (हिंदी) only.
 */
object OfflineAiEngine {

    const val STARTUP_GREETING_BN = "হ্যাঁ বস বলো কি সাহায্য লাগবে"

    private val bnDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )
    private val hiDigits = mapOf(
        '०' to '0', '१' to '1', '२' to '2', '३' to '3', '४' to '4',
        '५' to '5', '६' to '6', '७' to '7', '८' to '8', '९' to '9'
    )

    // Common offline ASR phonetic mishearings -> normalized canonical words
    private val asrCorrections = listOf(
        // Bengali ASR variations
        "খরছ" to "খরচ", "করচ" to "খরচ", "খর্চা" to "খরচ", "খরচা" to "খরচ",
        "হিসেব" to "হিসাব", "হিসেবে" to "হিসাব", "হিসাবটা" to "হিসাব",
        "তাকা" to "টাকা", "টাকার" to "টাকা", "টাকায়" to "টাকা", "টাকায়" to "টাকা",
        "বাচেট" to "বাজেট", "বাজট" to "বাজেট", "বাজেটটা" to "বাজেট",
        "বজার" to "বাজার", "বাজারে" to "বাজার",
        "পেট্রল" to "পেট্রোল", "পেটল" to "পেট্রোল",
        "ঔষধ" to "ওষুধ", "ওসুদ" to "ওষুধ", "ওষধ" to "ওষুধ",
        "রিচাজ" to "রিচার্জ", "রিসার্চ" to "রিচার্জ",
        "ভারা" to "ভাড়া", "ভাড়া" to "ভাড়া",
        "রিক্সা" to "রিকশা", "অটোতে" to "অটো", "টোটোতে" to "টোটো",
        "চায়ে" to "চা", "চায়ে" to "চা", "চায়" to "চা", "চায়" to "চা",
        "দুধে" to "দুধ", "কফিতে" to "কফি", "ডাক্তারে" to "ডাক্তার",
        "কতো" to "কত", "কতটা" to "কত", "কতগুলো" to "কত",
        "আজকের" to "আজকে", "গতকালের" to "গতকাল", "কালকের" to "গতকাল",
        "সবচেয়ে" to "সবচেয়ে", "হয়েছে" to "হয়েছে", "দিয়েছি" to "দিয়েছি",
        "দেড়" to "দেড়", "আড়াই" to "আড়াই", "সাড়ে" to "সাড়ে", "কুড়ি" to "কুড়ি",
        "নিয়মিত" to "নিয়মিত", "বিয়ে" to "বিয়ে", "কয়টা" to "কয়টা", "কী" to "কি",
        // Hindi ASR variations
        "खर्चे" to "खर्च", "खर्चा" to "खर्च", "रुपए" to "रुपये", "रूपये" to "रुपये",
        "रुपया" to "रुपये", "बजट" to "बजट", "कितने" to "कितना", "दवाई" to "दवा",
        // Banglish / Hinglish / en-IN phonetic mishearings
        "khoroch" to "খরচ", "kharach" to "খরচ", "kharcha" to "खर्च", "kharch" to "खर्च",
        "hisab" to "হিসাব", "hiseb" to "হিসাব", "hisaab" to "हिसाब",
        "taka" to "টাকা", "takka" to "টাকা", "rupaye" to "रुपये", "rupees" to "रुपये",
        "bajat" to "বাজেট", "bazar" to "বাজার", "bazaar" to "বাজার",
        "koto" to "কত", "kato" to "কত", "kitna" to "कितना",
        "ajke" to "আজকে", "ajker" to "আজকে", "gotokal" to "গতকাল",
        "bhara" to "ভাড়া", "vara" to "ভাড়া", "kiraya" to "किराया",
        "osudh" to "ওষুধ", "oushodh" to "ওষুধ", "dawai" to "दवा",
        "chai" to "চা", "chayer" to "চা", "khabar" to "খাবার", "khana" to "खाना",
        "dudh" to "দুধ", "doodh" to "दूध", "sobji" to "সবজি", "sabji" to "सब्जी",
        "muche" to "মুছে", "kete" to "কেটে", "hatao" to "हटाओ",
        // Self Attendance ASR normalizations
        "এটেনডেন্স" to "অ্যাটেনডেন্স", "অ্যাটেণ্ডেন্স" to "অ্যাটেনডেন্স",
        "সেলারি" to "স্যালারি", "ওভার টাইম" to "ওভারটাইম",
        "এবসেন্ট" to "অ্যাবসেন্ট", "সিফট" to "শিফট",
        "এডভান্স" to "অ্যাডভান্স", "হাফডে" to "হাফ ডে"
    )

    private val numberWords = mapOf(
        // Bengali 1..99
        "এক" to 1.0, "দুই" to 2.0, "দু" to 2.0, "তিন" to 3.0, "চার" to 4.0,
        "পাঁচ" to 5.0, "পাচ" to 5.0, "ছয়" to 6.0, "ছয়" to 6.0, "সাত" to 7.0,
        "আট" to 8.0, "নয়" to 9.0, "নয়" to 9.0, "দশ" to 10.0,
        "এগারো" to 11.0, "এগার" to 11.0, "বারো" to 12.0, "বার" to 12.0,
        "তেরো" to 13.0, "তের" to 13.0, "চৌদ্দ" to 14.0, "পনেরো" to 15.0, "পনের" to 15.0,
        "ষোলো" to 16.0, "ষোল" to 16.0, "সতেরো" to 17.0, "সতের" to 17.0,
        "আঠারো" to 18.0, "আঠার" to 18.0, "উনিশ" to 19.0,
        "বিশ" to 20.0, "কুড়ি" to 20.0, "কুড়ি" to 20.0,
        "একুশ" to 21.0, "বাইশ" to 22.0, "তেইশ" to 23.0, "চব্বিশ" to 24.0,
        "পঁচিশ" to 25.0, "পচিশ" to 25.0, "ছাব্বিশ" to 26.0, "সাতাশ" to 27.0, "আঠাশ" to 28.0, "উনত্রিশ" to 29.0,
        "ত্রিশ" to 30.0, "একত্রিশ" to 31.0, "বত্রিশ" to 32.0, "তেত্রিশ" to 33.0, "চৌত্রিশ" to 34.0,
        "পঁয়ত্রিশ" to 35.0, "পঁয়ত্রিশ" to 35.0, "পয়ত্রিশ" to 35.0, "ছত্রিশ" to 36.0, "সাঁইত্রিশ" to 37.0, "আটত্রিশ" to 38.0, "উনচল্লিশ" to 39.0,
        "চল্লিশ" to 40.0, "একচল্লিশ" to 41.0, "বিয়াল্লিশ" to 42.0, "তেতাল্লিশ" to 43.0, "চুয়াল্লিশ" to 44.0,
        "পঁয়তাল্লিশ" to 45.0, "পঁয়তাল্লিশ" to 45.0, "পয়তাল্লিশ" to 45.0, "ছেচল্লিশ" to 46.0, "সাতচল্লিশ" to 47.0, "আটচল্লিশ" to 48.0, "উনপঞ্চাশ" to 49.0,
        "পঞ্চাশ" to 50.0, "একান্ন" to 51.0, "বাহান্ন" to 52.0, "তিপ্পান্ন" to 53.0, "চুয়ান্ন" to 54.0,
        "পঞ্চান্ন" to 55.0, "ছাপ্পান্ন" to 56.0, "সাতান্ন" to 57.0, "আটান্ন" to 58.0, "উনষাট" to 59.0,
        "ষাট" to 60.0, "একষট্টি" to 61.0, "বাষট্টি" to 62.0, "তেষট্টি" to 63.0, "চৌষট্টি" to 64.0,
        "পঁয়ষট্টি" to 65.0, "পঁয়ষট্টি" to 65.0, "ছেষট্টি" to 66.0, "সাতষট্টি" to 67.0, "আটষট্টি" to 68.0, "উনসত্তর" to 69.0,
        "সত্তর" to 70.0, "একাত্তর" to 71.0, "বাহাত্তর" to 72.0, "তিয়াত্তর" to 73.0, "চুয়াত্তর" to 74.0,
        "পঁচাত্তর" to 75.0, "পচাত্তর" to 75.0, "ছিয়াত্তর" to 76.0, "সাতাত্তর" to 77.0, "আটাত্তর" to 78.0, "উনআশি" to 79.0,
        "আশি" to 80.0, "একাশি" to 81.0, "বিরাশি" to 82.0, "তিরাশি" to 83.0, "চুরাশি" to 84.0,
        "পঁচাশি" to 85.0, "পচাশি" to 85.0, "ছিয়াশি" to 86.0, "সাতাশি" to 87.0, "আটাশি" to 88.0, "উননব্বই" to 89.0,
        "নব্বই" to 90.0, "একানব্বই" to 91.0, "বিরানব্বই" to 92.0, "তিরানব্বই" to 93.0, "চুরানব্বই" to 94.0,
        "পঁচানব্বই" to 95.0, "পচানব্বই" to 95.0, "ছিয়ানব্বই" to 96.0, "সাতানব্বই" to 97.0, "আটানব্বই" to 98.0, "নিরানব্বই" to 99.0,
        // Bengali hundreds
        "একশো" to 100.0, "একশ" to 100.0, "একশত" to 100.0,
        "দেড়শো" to 150.0, "দেড়শো" to 150.0, "দেড়শ" to 150.0, "দেড়শ" to 150.0,
        "দুইশো" to 200.0, "দুশো" to 200.0, "দুইশ" to 200.0, "দুশ" to 200.0,
        "আড়াইশো" to 250.0, "আড়াইশো" to 250.0, "আড়াইশ" to 250.0, "আড়াইশ" to 250.0,
        "তিনশো" to 300.0, "তিনশ" to 300.0, "চারশো" to 400.0, "চারশ" to 400.0,
        "পাঁচশো" to 500.0, "পাঁচশ" to 500.0, "পাচশো" to 500.0, "পাচশ" to 500.0,
        "ছয়শো" to 600.0, "ছয়শো" to 600.0, "ছয়শ" to 600.0, "ছশো" to 600.0,
        "সাতশো" to 700.0, "সাতশ" to 700.0, "আটশো" to 800.0, "আটশ" to 800.0,
        "নয়শো" to 900.0, "নয়শো" to 900.0, "নয়শ" to 900.0, "নশো" to 900.0,
        // Hindi 1..100
        "एक" to 1.0, "दो" to 2.0, "तीन" to 3.0, "चार" to 4.0, "पांच" to 5.0, "पाँच" to 5.0,
        "छह" to 6.0, "छे" to 6.0, "सात" to 7.0, "आठ" to 8.0, "नौ" to 9.0, "दस" to 10.0,
        "ग्यारह" to 11.0, "बारह" to 12.0, "तेरह" to 13.0, "चौदह" to 14.0, "पंद्रह" to 15.0,
        "सोलह" to 16.0, "सत्रह" to 17.0, "अठारह" to 18.0, "उन्नीस" to 19.0, "बीस" to 20.0,
        "इक्कीस" to 21.0, "बाईस" to 22.0, "पच्चीस" to 25.0, "तीस" to 30.0, "पैंतीस" to 35.0,
        "चालीस" to 40.0, "पैंतालीस" to 45.0, "पचास" to 50.0, "पचपन" to 55.0, "साठ" to 60.0,
        "पैंसठ" to 65.0, "सत्तर" to 70.0, "पचहत्तर" to 75.0, "अस्सी" to 80.0, "पचासी" to 85.0,
        "नब्बे" to 90.0, "पचानवे" to 95.0, "सौ" to 100.0,
        // English & Banglish/Hinglish spoken numbers (for en-IN offline ASR fallback)
        "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0,
        "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0, "ten" to 10.0,
        "eleven" to 11.0, "twelve" to 12.0, "fifteen" to 15.0, "twenty" to 20.0,
        "twentyfive" to 25.0, "thirty" to 30.0, "forty" to 40.0, "fifty" to 50.0,
        "sixty" to 60.0, "seventy" to 70.0, "eighty" to 80.0, "ninety" to 90.0,
        "ek" to 1.0, "dui" to 2.0, "do" to 2.0, "tin" to 3.0, "teen" to 3.0, "char" to 4.0,
        "panch" to 5.0, "paanch" to 5.0, "choy" to 6.0, "sat" to 7.0, "saat" to 7.0,
        "aat" to 8.0, "aath" to 8.0, "noy" to 9.0, "nau" to 9.0, "dosh" to 10.0, "das" to 10.0,
        "ponero" to 15.0, "pandrah" to 15.0, "bish" to 20.0, "kuri" to 20.0, "bees" to 20.0,
        "pochish" to 25.0, "pachis" to 25.0, "trish" to 30.0, "tees" to 30.0,
        "chollish" to 40.0, "chalis" to 40.0, "ponchash" to 50.0, "pachas" to 50.0,
        "shat" to 60.0, "saath" to 60.0, "shottor" to 70.0, "sattar" to 70.0,
        "ashi" to 80.0, "assi" to 80.0, "nobboi" to 90.0, "nabbe" to 90.0,
        "eksho" to 100.0, "dersho" to 150.0, "dusho" to 200.0, "araisho" to 250.0,
        "tinsho" to 300.0, "charsho" to 400.0, "panchsho" to 500.0
    )

    /**
     * Evaluates all N-best SpeechRecognizer candidates and returns the best-matched
     * (displayTranscript, AiFriendResponse) pair.
     */
    fun processCandidates(
        candidates: List<String>,
        voicePersonaName: String,
        todayDate: String,
        currencySymbol: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        history: List<AiChatTurn>,
        learnedFacts: List<String>,
        aiLanguageMode: String,
        selfAttendanceContext: SelfAttendanceAiContext = SelfAttendanceAiContext()
    ): Pair<String, AiFriendResponse> {
        val cleanList = candidates.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanList.isEmpty()) {
            return "" to AiFriendResponse(
                replyText = "বলো বস, আমি শুনছি!",
                detectedEmotion = "warm",
                shouldKeepListening = true
            )
        }

        var bestCandidate = cleanList.first()
        var bestScored: ScoredOfflineResult? = null
        var bestTotalRankScore = Int.MIN_VALUE

        cleanList.forEachIndexed { idx, candidate ->
            val scored = evaluateSingleMessage(
                userMessage = candidate,
                voicePersonaName = voicePersonaName,
                todayDate = todayDate,
                currencySymbol = currencySymbol,
                categories = categories,
                expenses = expenses,
                budgets = budgets,
                history = history,
                learnedFacts = learnedFacts,
                aiLanguageMode = aiLanguageMode,
                selfAttendanceContext = selfAttendanceContext
            )
            val scriptBonus = when {
                candidate.any { it in '\u0980'..'\u09FF' } -> 12
                candidate.any { it in '\u0900'..'\u097F' } -> 10
                else -> 0
            }
            val rankBonus = (cleanList.size - idx) * 3
            val totalScore = scored.confidenceScore + scriptBonus + rankBonus
            if (totalScore > bestTotalRankScore) {
                bestTotalRankScore = totalScore
                bestCandidate = candidate
                bestScored = scored
            }
        }

        return bestCandidate to (bestScored?.response ?: processMessage(
            userMessage = cleanList.first(),
            voicePersonaName = voicePersonaName,
            todayDate = todayDate,
            currencySymbol = currencySymbol,
            categories = categories,
            expenses = expenses,
            budgets = budgets,
            history = history,
            learnedFacts = learnedFacts,
            aiLanguageMode = aiLanguageMode,
            selfAttendanceContext = selfAttendanceContext
        ))
    }

    fun processMessage(
        userMessage: String,
        voicePersonaName: String,
        todayDate: String,
        currencySymbol: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        history: List<AiChatTurn>,
        learnedFacts: List<String>,
        aiLanguageMode: String,
        selfAttendanceContext: SelfAttendanceAiContext = SelfAttendanceAiContext()
    ): AiFriendResponse {
        return evaluateSingleMessage(
            userMessage = userMessage,
            voicePersonaName = voicePersonaName,
            todayDate = todayDate,
            currencySymbol = currencySymbol,
            categories = categories,
            expenses = expenses,
            budgets = budgets,
            history = history,
            learnedFacts = learnedFacts,
            aiLanguageMode = aiLanguageMode,
            selfAttendanceContext = selfAttendanceContext
        ).response
    }

    private fun evaluateSingleMessage(
        userMessage: String,
        voicePersonaName: String,
        todayDate: String,
        currencySymbol: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        history: List<AiChatTurn>,
        learnedFacts: List<String>,
        aiLanguageMode: String,
        selfAttendanceContext: SelfAttendanceAiContext = SelfAttendanceAiContext()
    ): ScoredOfflineResult {
        val raw = userMessage.trim()
        val normalized = normalizeAsrText(normalizeDigits(raw))
        val lower = normalized.lowercase(Locale.ROOT)
        val tokens = tokenize(lower)
        val lang = resolveReplyLanguage(raw, lower, aiLanguageMode)
        val isHi = lang == "hi"
        val sym = currencySymbol.ifBlank { "₹" }

        // 1. Farewell / Stop conversation
        if (isFarewell(lower, tokens)) {
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = if (isHi) {
                        "ठीक है बॉस, फिर बात होगी। जब भी ज़रूरत हो मुझे बुला लेना!"
                    } else {
                        "ঠিক আছে বস, আবার কথা হবে। যখনই দরকার পড়বে আমাকে ডেকো!"
                    },
                    detectedEmotion = "warm",
                    actionType = "NONE",
                    shouldKeepListening = false
                ),
                confidenceScore = 88
            )
        }

        // 2. Repeat last AI reply ("আবার বলো", "কি বললে", "বুঝলাম না")
        if (isRepeatRequest(lower)) {
            val prevAi = history.lastOrNull { !it.isUser }?.text
            val reply = if (!prevAi.isNullOrBlank()) {
                if (isHi) "बॉस, मैंने अभी कहा था: $prevAi" else "বস, আমি এইমাত্র বললাম: $prevAi"
            } else {
                if (isHi) "बॉस, अभी बातचीत शुरू ही हुई है। बताओ क्या मदद करूँ?" else "বস, এই তো সবে কথা শুরু হলো। বলো কী সাহায্য লাগবে?"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 85
            )
        }

        // 3. Theme switching
        detectThemeCommand(lower)?.let { mode ->
            val reply = when {
                mode == "dark" && isHi -> "हो गया बॉस, डार्क मोड चालू कर दिया है।"
                mode == "dark" -> "হয়ে গেছে বস, ডার্ক মোড চালু করে দিয়েছি।"
                isHi -> "हो गया बॉस, लाइट मोड चालू कर दिया है।"
                else -> "হয়ে গেছে বস, লাইট মোড চালু করে দিয়েছি।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = reply,
                    detectedEmotion = "happy",
                    actionType = "SET_THEME",
                    themeMode = mode,
                    shouldKeepListening = true
                ),
                confidenceScore = 95
            )
        }

        // 4. Language switching
        detectLanguageCommand(lower)?.let { targetLang ->
            val reply = if (targetLang == "hi") {
                "ठीक है बॉस, ऐप की भाषा हिंदी कर दी है। अब हम हिंदी में बात करेंगे!"
            } else {
                "ঠিক আছে বস, অ্যাপের ভাষা বাংলা করে দিয়েছি। এখন বাংলাতেই কথা হবে!"
            }
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = reply,
                    detectedEmotion = "happy",
                    actionType = "SET_LANGUAGE",
                    languageCode = targetLang,
                    shouldKeepListening = true
                ),
                confidenceScore = 95
            )
        }

        // 4.5. Full Self Attendance AI Control (mark/update/clear/settings/quotas/salary/advances/queries)
        SelfAttendanceAiHandler.tryHandle(
            raw = raw,
            normalized = normalized,
            todayDate = todayDate,
            sym = sym,
            ctx = selfAttendanceContext,
            isHi = isHi
        )?.let { (resp, score) ->
            return ScoredOfflineResult(resp, confidenceScore = score)
        }

        // 5. Delete last expense
        if (isDeleteExpenseCommand(lower, tokens)) {
            val latest = expenses.firstOrNull()
            return if (latest == null) {
                ScoredOfflineResult(
                    AiFriendResponse(
                        replyText = if (isHi) {
                            "बॉस, अभी कोई खर्च सेव नहीं है जिसे हटाया जा सके।"
                        } else {
                            "বস, এখন কোনো খরচ সেভ করা নেই যেটা মুছব।"
                        },
                        detectedEmotion = "calm",
                        actionType = "NONE",
                        shouldKeepListening = true
                    ),
                    confidenceScore = 92
                )
            } else {
                ScoredOfflineResult(
                    AiFriendResponse(
                        replyText = if (isHi) {
                            "ठीक है बॉस, आखिरी खर्च '${latest.description}' ($sym${formatAmt(latest.amount)}) हटा दिया है।"
                        } else {
                            "ঠিক আছে বস, শেষ খরচ ‘${latest.description}’ ($sym${formatAmt(latest.amount)}) মুছে দিয়েছি।"
                        },
                        detectedEmotion = "supportive",
                        actionType = "DELETE_LAST_EXPENSE",
                        shouldKeepListening = true
                    ),
                    confidenceScore = 96
                )
            }
        }

        // 6. Add Category command
        parseAddCategory(raw, lower)?.let { parsedCat ->
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = if (isHi) {
                        "बहुत बढ़िया बॉस, '${parsedCat.nameBn}' नाम की नई कैटेगरी जोड़ दी है!"
                    } else {
                        "দারুণ বস, ‘${parsedCat.nameBn}’ নামে নতুন ক্যাটাগরি যোগ করে দিয়েছি!"
                    },
                    detectedEmotion = "happy",
                    actionType = "ADD_CATEGORY",
                    category = parsedCat,
                    shouldKeepListening = true
                ),
                confidenceScore = 95
            )
        }

        // 7. Add Recurring Bill command
        parseAddRecurring(raw, normalized, lower, categories)?.let { rec ->
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = if (isHi) {
                        "सेव कर दिया बॉस! हर महीने ${rec.dayOfMonth} तारीख को '${rec.title}' के लिए $sym${formatAmt(rec.amount)} का नियमित बिल जुड़ गया है।"
                    } else {
                        "সেভ করে দিয়েছি বস! প্রতি মাসের ${rec.dayOfMonth} তারিখে ‘${rec.title}’-এর জন্য $sym${formatAmt(rec.amount)} নিয়মিত বিল যোগ হয়ে গেছে।"
                    },
                    detectedEmotion = "happy",
                    actionType = "ADD_RECURRING",
                    recurring = rec,
                    shouldKeepListening = true
                ),
                confidenceScore = 96
            )
        }

        // 8. Add / Set Budget command
        parseAddBudget(normalized, lower, tokens, categories)?.let { budget ->
            val catLabel = budget.categoryId?.let { cid ->
                categories.find { it.id == cid }?.let { if (isHi) it.name else it.nameBn.ifBlank { it.name } }
            }
            val reply = if (isHi) {
                if (catLabel != null) {
                    "हो गया बॉस! $catLabel का बजट $sym${formatAmt(budget.amount)} सेट कर दिया है।"
                } else {
                    "हो गया बॉस! इस महीने का बजट $sym${formatAmt(budget.amount)} सेट कर दिया है।"
                }
            } else {
                if (catLabel != null) {
                    "হয়ে গেছে বস! $catLabel ক্যাটাগরির বাজেট $sym${formatAmt(budget.amount)} সেট করে দিয়েছি।"
                } else {
                    "হয়ে গেছে বস! এই মাসের বাজেট $sym${formatAmt(budget.amount)} সেট করে দিয়েছি।"
                }
            }
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = reply,
                    detectedEmotion = "happy",
                    actionType = "ADD_BUDGET",
                    budget = budget,
                    shouldKeepListening = true
                ),
                confidenceScore = 96
            )
        }

        // 9. Memory Recall or Learning personal fact
        if (isMemoryRecallQuestion(lower)) {
            val reply = if (learnedFacts.isEmpty()) {
                if (isHi) {
                    "अभी तक आपने कोई खास बात याद रखने को नहीं कहा है बॉस। बात करते-करते जो बताएंगे, मैं याद रख लूंगा!"
                } else {
                    "এখনো আলাদা করে কোনো স্মৃতি জমা হয়নি বস। কথা বলতে বলতেই তোমার পছন্দ-অপছন্দ আমি মনে রাখব!"
                }
            } else {
                val joined = learnedFacts.takeLast(5).joinToString(", ")
                if (isHi) {
                    "बिल्कुल याद है बॉस! मुझे याद है: $joined।"
                } else {
                    "অবশ্যই মনে আছে বস! আমার মনে আছে: $joined।"
                }
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 88
            )
        }

        extractPersonalFact(raw, lower)?.let { fact ->
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = if (isHi) {
                        "ठीक है बॉस, मैंने अच्छे से याद रख लिया — '$fact'।"
                    } else {
                        "ঠিক আছে বস, খুব যত্ন করে মনে রাখলাম — ‘$fact’।"
                    },
                    detectedEmotion = "caring",
                    actionType = "NONE",
                    learnedFacts = listOf(fact),
                    shouldKeepListening = true
                ),
                confidenceScore = 90
            )
        }

        // 10. Local Financial Analytics & Q&A (Real Room DB queries) — checked BEFORE navigation so
        // "আজকের খরচ দেখাও" / "এই মাসের খরচ বলো" gives the exact spending figure instead of silently switching tabs
        handleFinancialQuery(
            lower = lower,
            tokens = tokens,
            todayDate = todayDate,
            sym = sym,
            categories = categories,
            expenses = expenses,
            budgets = budgets,
            isHi = isHi
        )?.let { return ScoredOfflineResult(it, confidenceScore = 92) }

        // 11. Explicit Tab Navigation command ("সেটিংস খোলো", "রিপোর্ট পেজে যাও")
        detectNavigationCommand(lower)?.let { (tab, labelBn, labelHi) ->
            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = if (isHi) "लीजिए बॉस, $labelHi खोल दिया है।" else "এই নাও বস, $labelBn খুলে দিয়েছি।",
                    detectedEmotion = "happy",
                    actionType = "NAVIGATE_TAB",
                    targetTab = tab,
                    shouldKeepListening = true
                ),
                confidenceScore = 88
            )
        }

        // 12. Quick Offline Calculator
        evaluateQuickMath(lower, isHi)?.let { mathReply ->
            return ScoredOfflineResult(
                AiFriendResponse(replyText = mathReply, detectedEmotion = "happy", shouldKeepListening = true),
                confidenceScore = 92
            )
        }

        // 13. Time & Date queries
        handleTimeOrDateQuery(lower, isHi)?.let { timeReply ->
            return ScoredOfflineResult(
                AiFriendResponse(replyText = timeReply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 90
            )
        }

        // 14. Add Expense(s) parsing (natural Bengali / Hindi / Banglish / Hinglish speech)
        val parsedExpenses = parseExpensesFromSentence(normalized, lower, tokens, todayDate, categories)
        if (parsedExpenses.isNotEmpty()) {
            val totalNew = parsedExpenses.sumOf { it.amount }
            val existingTodayTotal = expenses.filter { it.expenseDate == todayDate }.sumOf { it.amount }
            val newTodayAddition = parsedExpenses
                .filter { (it.expenseDate ?: todayDate) == todayDate }
                .sumOf { it.amount }
            val projectedToday = existingTodayTotal + newTodayAddition

            val reply = if (parsedExpenses.size == 1) {
                val item = parsedExpenses.first()
                val catObj = categories.find { it.id == item.categoryId }
                val catName = if (isHi) {
                    catObj?.name ?: "अन्य"
                } else {
                    catObj?.nameBn?.ifBlank { catObj.name } ?: "অন্যান্য"
                }
                if (isHi) {
                    "लिख लिया बॉस! ${item.description} में $sym${formatAmt(item.amount)} ($catName) सेव हो गया। आज का कुल खर्च $sym${formatAmt(projectedToday)} है।"
                } else {
                    "লিখে রেখেছি বস! ${item.description}-এ $sym${formatAmt(item.amount)} ($catName) সেভ হয়ে গেছে। আজকের মোট খরচ দাঁড়াল $sym${formatAmt(projectedToday)}।"
                }
            } else {
                val summaryItems = parsedExpenses.joinToString(if (isHi) " और " else " আর ") {
                    "${it.description} $sym${formatAmt(it.amount)}"
                }
                if (isHi) {
                    "सब लिख लिया बॉस! $summaryItems — कुल $sym${formatAmt(totalNew)} सेव हो गया।"
                } else {
                    "সব লিখে রেখেছি বস! $summaryItems — মোট $sym${formatAmt(totalNew)} সেভ হয়ে গেছে।"
                }
            }

            return ScoredOfflineResult(
                AiFriendResponse(
                    replyText = reply,
                    detectedEmotion = "happy",
                    actionType = "ADD_EXPENSES",
                    expenses = parsedExpenses,
                    shouldKeepListening = true
                ),
                confidenceScore = 100
            )
        }

        // 15. Warm Human Companion Conversation (Offline)
        return handleCompanionConversation(
            raw = raw,
            lower = lower,
            tokens = tokens,
            voicePersonaName = voicePersonaName,
            todayDate = todayDate,
            expenses = expenses,
            history = history,
            isHi = isHi
        )
    }

    private fun resolveReplyLanguage(raw: String, lower: String, aiLanguageMode: String): String {
        if (aiLanguageMode == "bn") return "bn"
        if (aiLanguageMode == "hi") return "hi"
        val hasDevanagari = raw.any { it in '\u0900'..'\u097F' }
        val hasBengali = raw.any { it in '\u0980'..'\u09FF' }
        if (hasDevanagari && !hasBengali) return "hi"
        if (hasBengali) return "bn"
        val hindiRomanHints = listOf(
            "kitna", "kharch", "kharcha", "rupaye", "rupees", "kaise", "kya", "mera",
            "batao", "hatao", "namaste", "shukriya", "dhanyavad", "mahine", "sun rahe"
        )
        return if (hindiRomanHints.any { it in lower }) "hi" else "bn"
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(bnDigits[ch] ?: hiDigits[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun normalizeAsrText(input: String): String {
        var text = input.trim()
        for ((from, to) in asrCorrections) {
            if (text.contains(from, ignoreCase = true)) {
                text = text.replace(
                    Regex("(?<=^|\\s|[।,!?\\-])${Regex.escape(from)}(?=$|\\s|[।,!?\\-])", RegexOption.IGNORE_CASE),
                    to
                )
            }
        }
        return text.replace(Regex("\\s+"), " ").trim()
    }

    private fun tokenize(lower: String): List<String> {
        return lower.split(Regex("[\\s,।?!.:;\"'()\\-]+")).filter { it.isNotBlank() }
    }

    private fun hasFuzzyKeyword(lower: String, tokens: List<String>, keywords: List<String>): Boolean {
        if (keywords.any { it in lower }) return true
        for (kw in keywords) {
            if (kw.contains(' ') || kw.length < 4) continue
            val maxDist = if (kw.length >= 7) 2 else 1
            for (tok in tokens) {
                if (abs(tok.length - kw.length) <= maxDist && levenshtein(tok, kw) <= maxDist) {
                    return true
                }
            }
        }
        return false
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }

    private fun isRepeatRequest(lower: String): Boolean {
        return listOf(
            "আবার বলো", "আবার বল", "কি বললে", "কি বললেন", "বুঝলাম না", "বুঝতে পারিনি", "আরেকবার বলো",
            "फिर से बोलो", "क्या बोला", "समझ नहीं आया", "दोबारा बोलो", "repeat", "say again"
        ).any { it in lower }
    }

    private fun isFarewell(lower: String, tokens: List<String>): Boolean {
        val phrases = listOf(
            "রাখি", "বাই", "টাটা", "আল্লাহ হাফেজ", "পরে কথা হবে", "এখন বন্ধ", "বন্ধ কর", "বন্ধ করো",
            "থামো", "চুপ কর", "চুপ করো", "গুড নাইট", "শুভ রাত্রি", "আসি এখন", "বিদায়", "বিদায়",
            "बाय", "बंद करो", "रुको", "चुप", "बाद में बात", "शुभ रात्रि", "गुड नाइट", "अलविदा",
            "bye", "goodbye", "good night", "stop listening", "close ai", "band karo"
        )
        return phrases.any { it in lower } || tokens.any { it == "bye" || it == "বাই" || it == "টাটা" }
    }

    private fun detectThemeCommand(lower: String): String? {
        val asksDark = listOf("ডার্ক মোড", "ডার্ক থিম", "কালো থিম", "dark mode", "dark theme", "डार्क मोड", "डार्क थीम").any { it in lower }
        if (asksDark) return "dark"
        val asksLight = listOf("লাইট মোড", "লাইট থিম", "সাদা থিম", "light mode", "light theme", "लाइट मोड", "लाइट थीम").any { it in lower }
        if (asksLight) return "light"
        return null
    }

    private fun detectLanguageCommand(lower: String): String? {
        val hasLangWord = listOf("ভাষা", "ল্যাঙ্গুয়েজ", "ল্যাংগুয়েজ", "language", "भाषा", "করো", "কর", "বদলাও", "बदलो", "करो", "কথা বলো", "बात करो").any { it in lower }
        if (!hasLangWord) return null
        val wantsHi = listOf("হিন্দি", "हिंदी", "हिन्दी", "hindi").any { it in lower }
        val wantsBn = listOf("বাংলা", "बंगाली", "bengali", "bangla").any { it in lower }
        return when {
            wantsHi && !wantsBn -> "hi"
            wantsBn && !wantsHi -> "bn"
            else -> null
        }
    }

    private fun isDeleteExpenseCommand(lower: String, tokens: List<String>): Boolean {
        val explicitUndoPhrases = listOf(
            "ভুল হয়েছে মুছে", "ভুল হয়েছে মুছে", "শেষেরটা মুছে", "আগেরটা মুছে", "ওটা মুছে",
            "শেষেরটা ডিলিট", "আগেরটা ডিলিট", "ওটা ডিলিট", "আগেরটা বাদ", "শেষেরটা বাদ",
            "আনডু কর", "আনডু করো", "আগেরটা কাটো", "ওটা কাটো", "गलत हो गया हटाओ", "आखिरी हटाओ", "पिछला हटाओ", "undo"
        )
        if (explicitUndoPhrases.any { it in lower }) return true

        val hasDeleteVerb = hasFuzzyKeyword(
            lower, tokens,
            listOf("মুছে", "ডিলিট", "কেটে দাও", "বাদ দাও", "হটাও", "কাটো", "हटाओ", "हटा", "डिलीट", "मिटा", "delete", "remove")
        )
        val hasExpenseTarget = hasFuzzyKeyword(
            lower, tokens,
            listOf("শেষ", "আগের", "খরচ", "এন্ট্রি", "হিসাব", "লাস্ট", "आखिरी", "पिछला", "खर्च", "last", "expense", "entry")
        )
        return hasDeleteVerb && hasExpenseTarget
    }

    private fun parseAddCategory(raw: String, lower: String): AiParsedCategory? {
        val trigger = listOf(
            "নতুন ক্যাটাগরি", "ক্যাটাগরি যোগ", "ক্যাটাগরি বানাও", "ক্যাটাগরি এড",
            "नई कैटेगरी", "कैटेगरी जोड़", "कैटेगरी बना", "add category", "new category"
        ).any { it in lower }
        if (!trigger) return null

        val cleaned = raw
            .replace(Regex("নতুন|ক্যাটাগরি|যোগ|করো|কর|বানাও|এড|দাও|নামে|একটা|একটি|नई|कैटेगरी|जोड़ो|बनाओ|नाम|से|add|new|category", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.length < 2) return null
        return AiParsedCategory(
            name = cleaned,
            nameBn = cleaned,
            colorHex = "#00D4AA"
        )
    }

    private fun parseAddRecurring(
        raw: String,
        normalized: String,
        lower: String,
        categories: List<CategoryEntity>
    ): AiParsedRecurring? {
        val isRecurring = listOf(
            "রিকারিং", "নিয়মিত বিল", "প্রতি মাসে", "প্রতিমাসে", "মাসে মাসে",
            "हर महीने", "रिकरिंग", "नियमित बिल", "recurring"
        ).any { it in lower }
        if (!isRecurring) return null

        val amount = extractPrimaryAmount(normalized) ?: return null
        if (amount <= 0.0) return null

        val dayMatch = Regex("(\\d{1,2})\\s*(?:তারিখ|তারিখে|तारीख|को|th|st|nd|rd)").find(normalized)
        val day = dayMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 28) ?: 1

        val title = cleanDescription(raw, amount)
            .replace(Regex("রিকারিং|নিয়মিত|প্রতি\\s*মাসে|প্রতিমাসে|মাসে\\s*মাসে|তারিখে?|हर\\s*महीने|रिकरिंग|तारीख|recurring|যোগ|করো|সেভ|দাও|जोड़ो", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\b$day\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "মাসিক বিল" }

        val catId = inferCategoryId(title, categories)
        return AiParsedRecurring(
            title = title,
            amount = amount,
            categoryId = catId,
            dayOfMonth = day
        )
    }

    private fun parseAddBudget(
        normalized: String,
        lower: String,
        tokens: List<String>,
        categories: List<CategoryEntity>
    ): AiParsedBudget? {
        val mentionsBudget = hasFuzzyKeyword(lower, tokens, listOf("বাজেট", "बजट", "budget"))
        if (!mentionsBudget) return null
        val isQuestion = listOf("কত", "বাকি", "কেমন", "দেখাও", "বলো", "আছে", "कितना", "बचा", "कैसा", "बताओ", "दिखाओ", "?").any { it in lower }
        val hasSetVerb = listOf("সেট", "করো", "কর", "রাখো", "দাও", "লিমিট", "নতুন", "सेट", "रखो", "करो", "बनाओ", "set", "add", "limit").any { it in lower }

        val amount = extractPrimaryAmount(normalized) ?: return null
        if (amount <= 0.0) return null
        if (isQuestion && !hasSetVerb) return null

        val specificCategory = detectExplicitCategoryMention(lower, categories)
        return AiParsedBudget(
            budgetType = if (specificCategory != null) "category" else "monthly",
            categoryId = specificCategory,
            amount = amount
        )
    }

    private fun detectNavigationCommand(lower: String): Triple<String, String, String>? {
        val hasOpenVerb = listOf("খোলো", "খুলো", "যাও", "ওপেন", "চলো", "खोलो", "जाओ", "open", "go to").any { it in lower }
        if (!hasOpenVerb) return null
        return when {
            listOf("সেটিংস", "সেটিং", "सेटिंग", "settings").any { it in lower } ->
                Triple("settings", "সেটিংস", "सेटिंग्स")
            listOf("অ্যানালিটিক্স", "analytics").any { it in lower } ->
                Triple("analytics", "অ্যানালিটিক্স", "एनालिटिक्स")
            listOf("রিপোর্ট", "গ্রাফ", "চার্ট", "रिपोर्ट", "चार्ट", "report").any { it in lower } ->
                Triple("reports", "রিপোর্টস ও গ্রাফ", "रिपोर्ट्स और ग्राफ")
            listOf("বাজেট", "बजट", "budget").any { it in lower } ->
                Triple("budgets", "বাজেট পেজ", "बजट पेज")
            listOf("ক্যাটাগরি", "कैटेगरी", "category", "categories").any { it in lower } ->
                Triple("categories", "ক্যাটাগরি পেজ", "कैटेगरी पेज")
            listOf("রিকারিং", "নিয়মিত বিল", "रिकरिंग", "recurring").any { it in lower } ->
                Triple("recurring", "নিয়মিত বিল", "नियमित बिल")
            listOf("লেনদেন", "ট্রানজ্যাকশন", "হিস্ট্রি", "সব খরচ", "लेनदेन", "लिस्ट", "transactions", "history").any { it in lower } ->
                Triple("transactions", "লেনদেনের তালিকা", "लेनदेन की सूची")
            listOf("সেল্ফ অ্যাটেনডেন্স", "অ্যাটেনডেন্স", "হাজিরা", "अटेंडेंस", "हाजिरी", "self attendance", "attendance").any { it in lower } ->
                Triple("self_attendance", "সেল্ফ অ্যাটেনডেন্স", "सेल्फ अटेंडेंस")
            listOf("হোম", "ড্যাশবোর্ড", "মূল পাতা", "होम", "डैशबोर्ड", "dashboard", "home").any { it in lower } ->
                Triple("dashboard", "ড্যাশবোর্ড", "डैशबोर्ड")
            else -> null
        }
    }

    private fun isQueryIntent(lower: String, tokens: List<String>): Boolean {
        val questionHints = listOf(
            "কত", "কি কি", "সবচেয়ে বেশি", "বেশি খরচ", "বাকি", "বলো", "বল", "বলে দাও",
            "দেখাও", "শোনাও", "চেক কর", "চেক করো", "জানতে চাই", "জানাও", "কয়টা",
            "হিসাব", "মোট", "তালিকা", "লিস্ট", "টিপস", "পরামর্শ", "কোন খাতে", "কি ছিল", "কি খরচ", "কী খরচ",
            "कितना", "क्या क्या", "सबसे ज्यादा", "बचा", "बताओ", "दिखाओ", "सुनाओ", "चेक करो",
            "हिसाब", "कुल", "टोटल", "लिस्ट", "टिप्स", "कौन", "क्या खर्च",
            "how much", "total", "summary", "remaining", "show", "check", "tell me", "list", "?"
        )
        return hasFuzzyKeyword(lower, tokens, questionHints)
    }

    private fun isMemoryRecallQuestion(lower: String): Boolean {
        return listOf(
            "আমার সম্পর্কে কি", "কি মনে রেখেছ", "কি মনে আছে", "স্মৃতি বলো", "আমার নাম কি",
            "मेरे बारे में क्या", "क्या याद है", "तुम्हें क्या याद", "मेरा नाम क्या"
        ).any { it in lower }
    }

    private fun extractPersonalFact(raw: String, lower: String): String? {
        val triggers = listOf(
            "মনে রেখো", "মনে রাখবে", "মনে রাখিস", "আমার প্রিয়", "আমার প্রিয়", "আমি ভালোবাসি",
            "আমার পছন্দ", "আমার বেতন", "আমার জন্মদিন", "আমার বাসা", "আমার অফিস",
            "याद रखना", "याद रखो", "मेरा पसंदीदा", "मुझे पसंद है", "मेरी सैलरी"
        )
        if (triggers.none { it in lower }) return null
        if (listOf("কত", "কি", "?", "कितना", "क्या").any { it in lower }) return null

        val cleaned = raw
            .replace(Regex("মনে\\s*রেখো|মনে\\s*রাখবে|মনে\\s*রাখিস|বস|याद\\s*रखना|याद\\s*रखो|कि|যে", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(':', '-', ',', '।')
        return cleaned.takeIf { it.length in 4..90 }
    }

    private fun handleFinancialQuery(
        lower: String,
        tokens: List<String>,
        todayDate: String,
        sym: String,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        isHi: Boolean
    ): AiFriendResponse? {
        // If there is a clear expense amount + no question cue (e.g. "আজ ২০০ টাকা খরচ হলো"), let expense parser handle it!
        val hasNumber = extractPrimaryAmount(lower) != null
        val isExplicitQuestion = listOf(
            "কত", "কি কি", "সবচেয়ে বেশি", "বাকি", "বলো", "দেখাও", "চেক", "জানতে", "তালিকা", "লিস্ট", "টিপস", "পরামর্শ",
            "कितना", "क्या क्या", "सबसे ज्यादा", "बचा", "बताओ", "दिखाओ", "टिप्स", "लिस्ट", "?", "how much", "total", "summary"
        ).any { it in lower }
        if (hasNumber && !isExplicitQuestion) return null

        val mentionsFinance = hasFuzzyKeyword(
            lower, tokens,
            listOf(
                "খরচ", "হিসাব", "বাজেট", "টাকা", "ব্যয়", "ব্যয়", "লেনদেন", "জমা", "সেভিংস", "খাত", "ক্যাটাগরি", "এন্ট্রি",
                "खर्च", "हिसाब", "बजट", "रुपये", "पैसे", "बचत", "कैटेगरी",
                "expense", "spend", "spent", "budget", "total", "summary"
            )
        )
        val mentionsPeriod = listOf("আজকে", "আজ", "গতকাল", "সপ্তাহ", "মাস", "মাসে", "মাসের", "आज", "कल", "हफ्ते", "सप्ताह", "महीने", "today", "yesterday", "week", "month").any { it in lower }
        val matchedCategoryId = detectExplicitCategoryMention(lower, categories)

        if (!mentionsFinance && matchedCategoryId == null) return null

        // Allow natural short queries like "আজকের খরচ", "এই মাসের খরচ", "গতকালের হিসাব", "বাজেট", "মোট খরচ"
        val isPeriodFinancePhrase = mentionsFinance && mentionsPeriod && !hasNumber
        if (!isQueryIntent(lower, tokens) && !isPeriodFinancePhrase && !listOf("বাজেট", "बजट", "হিসাব", "हिसाब", "রিপোর্ট", "रिपोर्ट", "টিপস", "टिप्स").any { it in lower }) {
            return null
        }

        val catMap = categories.associateBy { it.id }
        val monthBounds = AppFormatters.getDateBounds("this_month")
        val weekBounds = AppFormatters.getDateBounds("this_week")
        val yesterdayDate = AppFormatters.getDateBounds("yesterday").startDate

        val todayExpenses = expenses.filter { it.expenseDate == todayDate }
        val yesterdayExpenses = expenses.filter { it.expenseDate == yesterdayDate }
        val weekExpenses = expenses.filter { it.expenseDate >= weekBounds.startDate && it.expenseDate <= weekBounds.endDate }
        val monthExpenses = expenses.filter { it.expenseDate >= monthBounds.startDate && it.expenseDate <= monthBounds.endDate }

        // A. Budget status query
        if (hasFuzzyKeyword(lower, tokens, listOf("বাজেট", "बजट", "budget"))) {
            if (budgets.isEmpty()) {
                return AiFriendResponse(
                    replyText = if (isHi) {
                        "बॉस, अभी कोई बजट सेट नहीं किया गया है। आप बोलकर सेट कर सकते हैं, जैसे — 'इस महीने का बजट 15000 रखो'।"
                    } else {
                        "বস, এখন কোনো বাজেট সেট করা নেই। তুমি বললেই আমি সেট করে দেব — যেমন বলো ‘এই মাসের বাজেট ১৫০০০ টাকা করো’।"
                    },
                    detectedEmotion = "supportive",
                    shouldKeepListening = true
                )
            }
            val lines = budgets.take(3).map { b ->
                val spent = expenses.filter { exp ->
                    exp.expenseDate >= b.periodStart && exp.expenseDate <= b.periodEnd &&
                        (b.budgetType == "monthly" || exp.categoryId == b.categoryId)
                }.sumOf { it.amount }
                val remaining = b.amount - spent
                val label = if (b.budgetType == "monthly") {
                    if (isHi) "मासिक बजट" else "মাসিক বাজেট"
                } else {
                    val c = catMap[b.categoryId]
                    if (isHi) c?.name ?: "कैटेगरी" else c?.nameBn?.ifBlank { c.name } ?: "ক্যাটাগরি"
                }
                if (remaining >= 0) {
                    if (isHi) "$label $sym${formatAmt(b.amount)} में से $sym${formatAmt(spent)} खर्च हुआ, $sym${formatAmt(remaining)} बचा है"
                    else "$label $sym${formatAmt(b.amount)}-এর মধ্যে $sym${formatAmt(spent)} খরচ হয়েছে, বাকি আছে $sym${formatAmt(remaining)}"
                } else {
                    if (isHi) "$label $sym${formatAmt(abs(remaining))} ज्यादा हो गया है"
                    else "$label $sym${formatAmt(abs(remaining))} বেশি খরচ হয়ে গেছে"
                }
            }
            return AiFriendResponse(
                replyText = (if (isHi) "बॉस, " else "বস, ") + lines.joinToString("। ") + "।",
                detectedEmotion = "supportive",
                shouldKeepListening = true
            )
        }

        // B. Savings tips / advice
        if (hasFuzzyKeyword(lower, tokens, listOf("টিপস", "পরামর্শ", "কমানোর", "জমাবো", "সেভিংস", "সঞ্চয়", "बचत", "बचाएं", "टिप्स", "सलाह", "advice"))) {
            val topEntry = monthExpenses.groupBy { it.categoryId }.maxByOrNull { (_, l) -> l.sumOf { it.amount } }
            val topName = topEntry?.key?.let { id ->
                val c = catMap[id]
                if (isHi) c?.name ?: id else c?.nameBn?.ifBlank { c.name } ?: id
            }
            val topSum = topEntry?.value?.sumOf { it.amount } ?: 0.0
            val reply = if (topName != null && topSum > 0) {
                if (isHi) {
                    "बॉस, इस महीने सबसे ज्यादा खर्च $topName में ($sym${formatAmt(topSum)}) हुआ है। अगर इसमें थोड़ा कंट्रोल रखें और मासिक बजट सेट कर लें, तो अच्छी बचत हो जाएगी!"
                } else {
                    "বস, এই মাসে সবচেয়ে বেশি খরচ হয়েছে $topName খাতে ($sym${formatAmt(topSum)})। এখানে একটু হিসাব করে চললে আর মাসিক বাজেট মেনে চললে দারুণ টাকা জমবে!"
                }
            } else {
                if (isHi) {
                    "बॉस, रोज़ के छोटे-छोटे खर्च तुरंत लिख लें और महीने की शुरुआत में बजट सेट करें — इससे फालतू खर्च अपने आप कम हो जाते हैं!"
                } else {
                    "বস, প্রতিদিনের ছোট ছোট খরচ সাথে সাথে লিখে রাখো আর মাসের শুরুতে একটা বাজেট সেট করে রাখো — তাহলেই বাড়তি খরচ সহজেই কমে যাবে!"
                }
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "caring", shouldKeepListening = true)
        }

        // C. Top spending category / highest expense
        if (listOf("সবচেয়ে বেশি", "বেশি খরচ", "বড় খরচ", "বড় খরচ", "কোন খাতে", "सबसे ज्यादा", "बड़ा खर्च", "top").any { it in lower }) {
            if (monthExpenses.isEmpty()) {
                return AiFriendResponse(
                    replyText = if (isHi) "इस महीने अभी तक कोई खर्च दर्ज नहीं है बॉस।" else "এই মাসে এখনো কোনো খরচ লেখা হয়নি বস।",
                    detectedEmotion = "calm",
                    shouldKeepListening = true
                )
            }
            val grouped = monthExpenses.groupBy { it.categoryId }
                .entries
                .sortedByDescending { (_, list) -> list.sumOf { it.amount } }
            val top = grouped.first()
            val topCat = catMap[top.key]
            val topLabel = if (isHi) topCat?.name ?: top.key else topCat?.nameBn?.ifBlank { topCat.name } ?: top.key
            val topAmt = top.value.sumOf { it.amount }
            val biggest = monthExpenses.maxByOrNull { it.amount }
            val reply = if (isHi) {
                "बॉस, इस महीने सबसे ज्यादा खर्च $topLabel में हुआ है — कुल $sym${formatAmt(topAmt)}। सबसे बड़ा अकेला खर्च '${biggest?.description}' ($sym${formatAmt(biggest?.amount ?: 0.0)}) था।"
            } else {
                "বস, এই মাসে সবচেয়ে বেশি খরচ হয়েছে $topLabel খাতে — মোট $sym${formatAmt(topAmt)}। আর একক বড় খরচ ছিল ‘${biggest?.description}’ ($sym${formatAmt(biggest?.amount ?: 0.0)})।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // D. Last single expense query ("শেষ খরচটা কি ছিল", "লাস্ট খরচ কি")
        if (listOf("শেষ খরচ", "শেষ এন্ট্রি", "লাস্ট খরচ", "আগের খরচ", "आखिरी खर्च", "last expense").any { it in lower }) {
            val latest = expenses.firstOrNull()
            val reply = if (latest == null) {
                if (isHi) "बॉस, अभी तक कोई खर्च सेव नहीं है।" else "বস, এখনো কোনো খরচ সেভ করা নেই।"
            } else {
                if (isHi) {
                    "बॉस, आपका आखिरी खर्च था '${latest.description}' — $sym${formatAmt(latest.amount)} (${latest.expenseDate})।"
                } else {
                    "বস, তোমার শেষ খরচ ছিল ‘${latest.description}’ — $sym${formatAmt(latest.amount)} (${latest.expenseDate})।"
                }
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // E. Recent list / what did I spend on
        if (listOf("কি কি", "কি খরচ", "তালিকা", "শেষের", "শেষ ৩", "শেষ ৫", "লিস্ট", "क्या क्या", "क्या खर्च", "लिस्ट", "recent").any { it in lower }) {
            val targetList = when {
                listOf("আজ", "आज", "today").any { it in lower } -> todayExpenses
                listOf("গতকাল", "কাল", "कल", "yesterday").any { it in lower } -> yesterdayExpenses
                else -> expenses
            }
            if (targetList.isEmpty()) {
                return AiFriendResponse(
                    replyText = if (isHi) "इस समय का कोई खर्च रिकॉर्ड नहीं मिला बॉस।" else "এই সময়ের কোনো খরচের এন্ট্রি পাওয়া যায়নি বস।",
                    detectedEmotion = "calm",
                    shouldKeepListening = true
                )
            }
            val itemsText = targetList.take(4).joinToString(", ") {
                "${it.description} $sym${formatAmt(it.amount)}"
            }
            val reply = if (isHi) {
                "बॉस, हाल के खर्च ये हैं: $itemsText।"
            } else {
                "বস, সাম্প্রতিক খরচগুলো হলো: $itemsText।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // F. Category-specific spending query
        if (matchedCategoryId != null && !listOf("মোট খরচ", "সব খরচ", "আজকের খরচ").any { it in lower }) {
            val catObj = catMap[matchedCategoryId]
            val catLabel = if (isHi) catObj?.name ?: matchedCategoryId else catObj?.nameBn?.ifBlank { catObj.name } ?: matchedCategoryId
            val targetScope = when {
                listOf("আজ", "आज", "today").any { it in lower } -> todayExpenses to (if (isHi) "आज" else "আজ")
                listOf("সপ্তাহ", "सप्ताह", "हफ्ते", "week").any { it in lower } -> weekExpenses to (if (isHi) "इस हफ्ते" else "এই সপ্তাহে")
                else -> monthExpenses to (if (isHi) "इस महीने" else "এই মাসে")
            }
            val filtered = targetScope.first.filter { it.categoryId == matchedCategoryId }
            val sum = filtered.sumOf { it.amount }
            val reply = if (isHi) {
                "बॉस, ${targetScope.second} $catLabel में कुल $sym${formatAmt(sum)} खर्च हुआ है (${filtered.size} एंट्री)।"
            } else {
                "বস, ${targetScope.second} $catLabel খাতে মোট $sym${formatAmt(sum)} খরচ হয়েছে (${filtered.size}টি এন্ট্রি)।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // G. Period Totals (Today / Yesterday / Week / Month / All-time)
        val (scopeList, periodBn, periodHi) = when {
            listOf("গতকাল", "কালকে", "कल", "yesterday", "kal").any { it in lower } ->
                Triple(yesterdayExpenses, "গতকাল", "कल")
            listOf("আজ", "আজকে", "आज", "today", "aaj").any { it in lower } ->
                Triple(todayExpenses, "আজ", "आज")
            listOf("সপ্তাহ", "সপ্তাহে", "सप्ताह", "हफ्ते", "week", "soptaho", "hafte").any { it in lower } ->
                Triple(weekExpenses, "এই সপ্তাহে", "इस हफ्ते")
            listOf("সব মিলিয়ে", "সর্বমোট", "সবগুলো", "कुल मिलाकर", "all time").any { it in lower } ->
                Triple(expenses, "সর্বমোট", "कुल मिलाकर")
            else ->
                Triple(monthExpenses, "এই মাসে", "इस महीने")
        }

        val total = scopeList.sumOf { it.amount }
        val count = scopeList.size
        val reply = if (count == 0) {
            if (isHi) {
                "$periodHi अभी तक कोई खर्च नहीं हुआ है बॉस — एकदम बढ़िया!"
            } else {
                "$periodBn এখনো কোনো খরচ হয়নি বস — একদম দারুণ!"
            }
        } else {
            val topCatEntry = scopeList.groupBy { it.categoryId }.maxByOrNull { (_, l) -> l.sumOf { it.amount } }
            val topCatLabel = topCatEntry?.key?.let { id ->
                val c = catMap[id]
                if (isHi) c?.name else c?.nameBn?.ifBlank { c.name }
            }
            if (isHi) {
                val extra = topCatLabel?.let { " सबसे ज्यादा $it में खर्च हुआ।" } ?: ""
                "बॉस, $periodHi कुल $count एंट्री में $sym${formatAmt(total)} खर्च हुआ है।$extra"
            } else {
                val extra = topCatLabel?.let { " সবচেয়ে বেশি খরচ হয়েছে $it খাতে।" } ?: ""
                "বস, $periodBn মোট ${count}টি খরচে $sym${formatAmt(total)} খরচ হয়েছে।$extra"
            }
        }

        return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
    }

    private fun evaluateQuickMath(lower: String, isHi: Boolean): String? {
        val opPattern = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:(\\+|যোগ|প্লাস|জোড়|জোড়|plus|जोड़)|(-|বিয়োগ|বিয়োগ|মাইনাস|থেকে|বাদ|minus|घटा)|(\\*|×|x|গুণ|গুন|into|गुणा)|(/|÷|ভাগ|divided by|भाग))\\s*(\\d+(?:\\.\\d+)?)")
        val match = opPattern.find(lower) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val b = match.groupValues[6].toDoubleOrNull() ?: return null
        val result = when {
            match.groupValues[2].isNotEmpty() -> a + b
            match.groupValues[3].isNotEmpty() -> a - b
            match.groupValues[4].isNotEmpty() -> a * b
            match.groupValues[5].isNotEmpty() -> if (abs(b) > 1e-9) a / b else return if (isHi) "बॉस, शून्य से भाग नहीं किया जा सकता।" else "বস, শূন্য দিয়ে ভাগ করা যায় না।"
            else -> return null
        }
        val formatted = if (abs(result - result.roundToInt()) < 0.001) {
            result.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.2f", result)
        }
        return if (isHi) "बॉस, इसका जवाब $formatted होगा।" else "বস, এর উত্তর হবে $formatted।"
    }

    private fun handleTimeOrDateQuery(lower: String, isHi: Boolean): String? {
        val asksTime = listOf("কটা বাজে", "কয়টা বাজে", "সময় কত", "সময় কত", "এখন কটা", "টাইম কত", "कितने बजे", "समय क्या", "टाइम क्या", "what time").any { it in lower }
        if (asksTime) {
            val now = Date()
            val fmt = SimpleDateFormat("hh:mm a", Locale.US).format(now)
            return if (isHi) "बॉस, अभी $fmt बज रहे हैं।" else "বস, এখন বাজে $fmt।"
        }
        val asksDate = listOf("আজকের তারিখ", "আজ কত তারিখ", "আজ কি বার", "কত তারিখ", "आज की तारीख", "आज कौन सा दिन", "today date").any { it in lower }
        if (asksDate) {
            val cal = Calendar.getInstance()
            val dayBn = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "রবিবার"
                Calendar.MONDAY -> "সোমবার"
                Calendar.TUESDAY -> "মঙ্গলবার"
                Calendar.WEDNESDAY -> "বুধবার"
                Calendar.THURSDAY -> "বৃহস্পতিবার"
                Calendar.FRIDAY -> "শুক্রবার"
                else -> "শনিবার"
            }
            val dayHi = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "रविवार"
                Calendar.MONDAY -> "सोमवार"
                Calendar.TUESDAY -> "मंगलवार"
                Calendar.WEDNESDAY -> "बुधवार"
                Calendar.THURSDAY -> "गुरुवार"
                Calendar.FRIDAY -> "शुक्रवार"
                else -> "शनिवार"
            }
            val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(cal.time)
            return if (isHi) "बॉस, आज $dayHi है और तारीख है $dateStr।" else "বস, আজ $dayBn আর তারিখ $dateStr।"
        }
        return null
    }

    private fun parseExpensesFromSentence(
        normalized: String,
        lower: String,
        tokens: List<String>,
        todayDate: String,
        categories: List<CategoryEntity>
    ): List<AiParsedExpense> {
        val hasLogVerb = listOf(
            "খরচ হলো", "খরচ হল", "খরচ হয়েছে", "খরচ করেছি", "খরচ করলাম",
            "দিয়েছি", "দিলাম", "কিনেছি", "কিনলাম", "খেলাম", "খেয়েছি", "ভরলাম", "ভরেছি",
            "লাগলো", "লাগল", "লেগেছে", "পড়লো", "পড়েছে", "গেলো", "গেছে", "নিলাম", "নিয়েছি",
            "লেখো", "লিখে রাখো", "লিখে নাও", "লিখে দাও", "লিখো", "সেভ করো", "যোগ করো", "বসাও",
            "खर्च हुआ", "खर्च हुए", "खर्च किया", "दिए", "दिया", "खरीदा", "खाया", "लिख लो", "सेव करो"
        ).any { it in lower }

        if (isQueryIntent(lower, tokens) && !hasLogVerb) {
            return emptyList()
        }

        val paymentMethod = detectPaymentMethod(lower)
        val expenseDate = detectExpenseDate(lower, todayDate)

        // Smart clause splitting: ONLY split on "আর/এবং/ও/and" when at least 2 parts contain an amount!
        // Preserves compound single-expense descriptions like "চাল আর ডাল ৩০০ টাকা" or "চা আর বিস্কুট ৩০ টাকা".
        val candidateClauses = normalized.split(Regex("\\s+(?:আর|এবং|ও|और|and)\\s+|[,;]+", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val clausesWithAmount = candidateClauses.count { extractPrimaryAmount(it) != null }
        val clauses = if (clausesWithAmount >= 2) candidateClauses else listOf(normalized)

        val parsed = mutableListOf<AiParsedExpense>()
        for (clause in clauses) {
            val extracted = extractAmountWithSpan(clause)
            val amt = extracted?.first
            if (amt != null && amt > 0.0 && amt <= 10_000_000.0) {
                val lowerClause = clause.lowercase(Locale.ROOT)
                val desc = cleanDescription(clause, amt, extracted.second)
                val hasMoneyCue = listOf(
                    "টাকা", "রুপি", "রুপী", "খরচ", "দিয়েছি", "দিলাম", "কিনেছি", "কিনলাম", "খেলাম", "খেয়েছি",
                    "ভরলাম", "ভরেছি", "লাগলো", "লেগেছে", "পড়লো", "নিলাম", "পাঠালাম",
                    "বিল", "ভাড়া", "লেখো", "লিখে", "লিখো", "সেভ", "যোগ", "বসাও", "বাজার", "চা", "খাবার", "পেট্রোল", "ওষুধ",
                    "দুধ", "ডিম", "মাছ", "মাংস", "ফল", "অটো", "টোটো", "বাস", "রিচার্জ", "ডাক্তার", "শপিং", "সবজি", "চাল", "ডাল", "আলু",
                    "रुपये", "खर्च", "दिए", "दिया", "खरीदा", "बिल", "किराया", "लिख", "सेव", "चाय", "दूध", "पेट्रोल",
                    "rs", "inr", "bdt", "₹", "৳", "spent", "paid", "bought"
                ).any { it in lowerClause } || desc.length >= 2

                if (hasMoneyCue) {
                    val catId = inferCategoryId(if (desc.isNotBlank()) desc else clause, categories)
                    val safeDesc = desc.ifBlank {
                        val cat = categories.find { it.id == catId }
                        if (cat != null && cat.id != "cat_other") {
                            cat.nameBn.ifBlank { cat.name }
                        } else {
                            "দৈনন্দিন খরচ"
                        }
                    }
                    val clausePayment = detectPaymentMethod(lowerClause).takeIf { it != "Cash" } ?: paymentMethod
                    parsed += AiParsedExpense(
                        amount = amt,
                        description = safeDesc,
                        categoryId = catId,
                        paymentMethod = clausePayment,
                        expenseDate = expenseDate,
                        notes = "Offline AI"
                    )
                }
            }
        }
        return parsed
    }

    private fun extractPrimaryAmount(normalized: String): Double? = extractAmountWithSpan(normalized)?.first

    /**
     * Extracts (amount, matchedPriceText) while distinguishing item quantities
     * ("২ লিটার দুধ ১২০ টাকা" -> 120, NOT 2; "১ কেজি আলু ৪০ টাকা" -> 40, NOT 1)
     * and summing compound Bengali/Hindi numbers ("২ হাজার ৫০০ টাকা" -> 2500).
     */
    private fun extractAmountWithSpan(normalized: String): Pair<Double, String?>? {
        val lower = normalized.lowercase(Locale.ROOT)

        // 1. Special half/compound spoken forms first (দেড় হাজার, আড়াই হাজার, সাড়ে তিনশো, সাড়ে চার হাজার, डेढ़ सौ, साढ़े तीन सौ)
        Regex("(?:দেড়|डेढ़)\\s*(?:হাজার|हज़ार|हजार|hajar|hazar)").find(lower)?.let { return 1500.0 to it.value }
        Regex("(?:আড়াই|ढाई)\\s*(?:হাজার|हज़ार|हजार|hajar|hazar)").find(lower)?.let { return 2500.0 to it.value }
        Regex("(?:দেড়|डेढ़)\\s*(?:শো|শ|শত|सौ|sau|sho)").find(lower)?.let { return 150.0 to it.value }
        Regex("(?:আড়াই|ढाई)\\s*(?:শো|শ|শত|सौ|sau|sho)").find(lower)?.let { return 250.0 to it.value }

        // "সাড়ে ৩ হাজার" / "সাড়ে তিন হাজার" / "সাড়ে তিনশো" / "साढ़े तीन सौ"
        Regex("(?:সাড়ে|साढ़े)\\s*(\\d+|\\S+)\\s*(হাজার|हज़ार|हजार|hajar|hazar|শো|শ|শত|सौ|sau|sho)?").find(lower)?.let { m ->
            val baseStr = m.groupValues[1]
            val unitStr = m.groupValues[2]
            val baseVal = baseStr.toDoubleOrNull() ?: numberWords[baseStr]
            if (baseVal != null && baseVal > 0) {
                val computed = when {
                    unitStr in listOf("হাজার", "हज़ार", "हजार", "hajar", "hazar") -> (baseVal + 0.5) * 1000.0
                    unitStr in listOf("শো", "শ", "শত", "सौ", "sau", "sho") -> (baseVal + 0.5) * 100.0
                    baseVal >= 100.0 -> baseVal + 50.0
                    else -> baseVal + 0.5
                }
                return computed to m.value
            }
        }

        // 2. Compound digit + multiplier + remainder ("২ হাজার ৫০০", "1 হাজার 200", "2 হাজার 50")
        val compoundDigitRegex = Regex(
            "(\\d+(?:\\.\\d+)?)\\s*(হাজার|हज़ार|हजार|hajar|hazar|লাখ|लाख|lakh)\\s+(\\d+(?:\\.\\d+)?)\\s*(শো|শ|শত|सौ|sau|hundred)?"
        )
        compoundDigitRegex.find(lower)?.let { m ->
            val bigNum = m.groupValues[1].toDoubleOrNull()
            val bigMult = if (m.groupValues[2] in listOf("লাখ", "लाख", "lakh")) 100_000.0 else 1000.0
            val smallNum = m.groupValues[3].toDoubleOrNull()
            val smallMult = if (m.groupValues[4].isNotEmpty()) 100.0 else 1.0
            if (bigNum != null && smallNum != null) {
                return (bigNum * bigMult + smallNum * smallMult) to m.value
            }
        }

        val unitWordsAfterNumber = listOf(
            "কেজি", "কিলোগ্রাম", "কিলো", "গ্রাম", "লিটার", "মিলি", "পিস", "টা", "টি", "খানা",
            "কাপ", "প্লেট", "বোতল", "প্যাকেট", "ডজন", "জোড়া", "জোড়া", "হালি", "ব্যাগ", "বস্তা",
            "তারিখ", "তারিখে", "মিনিট", "ঘণ্টা", "ঘন্টা", "দিন", "মাস", "বছর",
            "किलो", "ग्राम", "लीटर", "कप", "प्लेट", "बोतल", "पैकेट", "दर्जन", "तारीख",
            "kg", "gm", "g", "liter", "litre", "ltr", "ml", "pcs", "piece", "cup", "plate", "packet", "dozen", "min", "hr"
        )
        val currencyCuesAfter = listOf(
            "টাকা", "রুপি", "রুপী", "খরচ", "দিয়েছি", "দিলাম", "হলো", "হল", "লাগলো", "পড়লো", "বিল",
            "रुपये", "खर्च", "दिए", "दिया", "बिल", "rs", "inr", "bdt", "taka", "rupees"
        )

        // 3. Digit candidates with smart quantity-vs-price scoring
        data class DigitCandidate(val value: Double, val span: String, val score: Int)
        val digitMatches = Regex("(?:(₹|৳|rs\\.?|inr)\\s*)?(\\d+(?:,\\d+)*(?:\\.\\d+)?)\\s*(k|হাজার|हज़ार|हजार|hajar|hazar|লাখ|लाख|lakh|শো|শ|শত|सौ|sau|hundred|thousand)?")
            .findAll(lower)
            .mapNotNull { m ->
                val prefixCurrency = m.groupValues[1]
                val rawNum = m.groupValues[2].replace(",", "").toDoubleOrNull() ?: return@mapNotNull null
                val mult = when (m.groupValues[3]) {
                    "k", "হাজার", "हज़ार", "हजार", "hajar", "hazar", "thousand" -> 1000.0
                    "লাখ", "लाख", "lakh" -> 100_000.0
                    "শো", "শ", "শত", "सौ", "sau", "hundred" -> 100.0
                    else -> 1.0
                }
                val afterIdx = m.range.last + 1
                val tail = lower.substring(afterIdx.coerceAtMost(lower.length)).trimStart()
                val firstTailWord = tail.split(Regex("[\\s,।?!\\-]+")).firstOrNull().orEmpty()

                // Strictly skip dates like "15 তারিখ"
                if (firstTailWord.startsWith("তারিখ") || firstTailWord.startsWith("तारीख")) return@mapNotNull null

                val isQuantityUnit = prefixCurrency.isEmpty() && m.groupValues[3].isEmpty() &&
                    unitWordsAfterNumber.any { firstTailWord == it || firstTailWord.startsWith(it) && it.length >= 3 }
                if (isQuantityUnit) return@mapNotNull null

                val hasCurrencyCue = prefixCurrency.isNotEmpty() ||
                    currencyCuesAfter.any { firstTailWord == it || tail.startsWith(it) }
                val score = (if (hasCurrencyCue) 100 else 20) + (if (m.groupValues[3].isNotEmpty()) 15 else 0)
                DigitCandidate(value = rawNum * mult, span = m.value, score = score)
            }
            .filter { it.value > 0.0 }
            .toList()

        digitMatches.maxByOrNull { it.score }?.let { best ->
            return best.value to best.span
        }

        // 4. Spoken word numbers in Bengali, Hindi, Banglish/Hinglish, and English
        // Skip spoken quantity prefixes like "এক কেজি", "দুই লিটার", "তিন কাপ"
        val tokens = lower.split(Regex("[\\s,।?!]+")).filter { it.isNotBlank() }
        var total = 0.0
        var current = 0.0
        var foundWord = false

        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val nextTok = tokens.getOrNull(i + 1).orEmpty()
            val isSpokenQuantity = (token in numberWords) &&
                unitWordsAfterNumber.any { nextTok == it }
            if (isSpokenQuantity) {
                i += 2
                continue
            }

            when (token) {
                "হাজার", "हज़ार", "हजार", "hajar", "hazar", "thousand" -> {
                    current = if (current == 0.0) 1000.0 else current * 1000.0
                    total += current
                    current = 0.0
                    foundWord = true
                }
                "শো", "শ", "শত", "सौ", "sau", "sho", "hundred" -> {
                    current = if (current == 0.0) 100.0 else current * 100.0
                    foundWord = true
                }
                "লাখ", "लाख", "lakh" -> {
                    current = if (current == 0.0) 100_000.0 else current * 100_000.0
                    total += current
                    current = 0.0
                    foundWord = true
                }
                else -> {
                    val v = numberWords[token]
                    if (v != null) {
                        current += v
                        foundWord = true
                    }
                }
            }
            i++
        }
        val spokenSum = total + current
        return if (foundWord && spokenSum > 0.0) spokenSum to null else null
    }

    private fun cleanDescription(clause: String, amount: Double, matchedPriceSpan: String? = null): String {
        val amtInt = amount.toInt().toString()
        var text = normalizeDigits(clause)
            .replace(Regex("₹|৳|\\b(?:rs\\.?|inr|bdt|taka|rupees?)\\b", RegexOption.IGNORE_CASE), " ")

        if (!matchedPriceSpan.isNullOrBlank()) {
            text = text.replace(Regex(Regex.escape(matchedPriceSpan), RegexOption.IGNORE_CASE), " ")
        } else {
            text = text
                .replace(Regex("\\d+(?:,\\d+)*(?:\\.\\d+)?\\s*(?:k|হাজার|हज़ार|हजार|hajar|hazar|লাখ|लाख|শো|শত|सौ|hundred|thousand)?", RegexOption.IGNORE_CASE), " ")
                .replace(amtInt, " ")
        }

        val fillerWords = listOf(
            "আজকে", "আজ", "আজকের", "গতকাল", "গতকালের", "কালকে", "কাল", "পরশু",
            "সকালে", "দুপুরে", "বিকেলে", "সন্ধ্যায়", "সন্ধ্যায়", "রাতে", "এইমাত্র", "এখন",
            "আমার", "আমি", "টাকা", "টাকার", "টাকায়", "টাকায়", "রুপি", "রুপী",
            "খরচ", "খরচে", "খাতে", "হলো", "হল", "হয়েছে", "হয়েছে", "হয়ে", "হয়ে",
            "করেছি", "করলাম", "করে", "দিয়েছি", "দিয়েছি", "দিলাম", "দিয়ে", "দিয়ে",
            "কিনেছি", "কিনলাম", "খেলাম", "খেয়েছি", "খেয়েছি", "ভরলাম", "ভরেছি",
            "লাগলো", "লাগল", "লেগেছে", "পড়লো", "পড়লো", "পড়েছে", "পড়েছে",
            "গেলো", "গেল", "গেছে", "নিলাম", "নিয়েছি", "নিয়েছি", "নিয়ে", "নিয়ে",
            "কাটলো", "কেটেছে", "পাঠালাম", "পাঠিয়েছি", "দেখালাম", "দেখিয়েছি",
            "লিখে", "রাখো", "রাখ", "লেখো", "লিখো", "লিখ", "সেভ", "করো", "কর", "দাও", "যোগ", "এড", "বসাও", "এন্ট্রি",
            "ক্যাশে", "ক্যাশ", "বিকাশে", "নগদে", "ইউপিআই", "কার্ডে", "ব্যাংকে", "থেকে", "জন্য", "বাবদ", "একটু", "মোট", "একটা", "একটি", "কিছু", "বস",
            "आज", "कल", "परसों", "सुबह", "शाम", "रात", "मेरा", "मैंने", "रुपये", "खर्च", "हुआ", "हुए", "किया",
            "दिए", "दिया", "खरीदा", "खाया", "भरा", "लगा", "लिख", "लो", "सेव", "करो", "कर", "दो", "में", "पर", "के", "लिए", "से", "का", "की", "बॉस",
            "হাজার", "শো", "শত", "লাখ", "সাড়ে", "দেড়", "আড়াই", "साढ़े", "डेढ़", "ढाई", "सौ", "हज़ार", "हजार"
        )
        for (w in fillerWords) {
            text = text.replace(Regex("(?<=^|\\s)${Regex.escape(w)}(?=$|\\s|[।,!?])", RegexOption.IGNORE_CASE), " ")
        }
        // Only strip standalone spoken number words when there wasn't an explicit digit price span
        // (preserves "২ লিটার দুধ" or "এক কেজি আলু" cleanly!)
        if (matchedPriceSpan == null) {
            for (w in numberWords.keys) {
                text = text.replace(Regex("(?<=^|\\s)${Regex.escape(w)}(?=$|\\s|[।,!?])", RegexOption.IGNORE_CASE), " ")
            }
        }

        return text
            .replace(Regex("[।,?!\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .removeSuffix("ে")
            .removeSuffix("য়")
            .removeSuffix("য়")
            .trim()
    }

    private fun detectPaymentMethod(lower: String): String = when {
        listOf(
            "upi", "gpay", "phonepe", "paytm", "bkash", "nagad", "rocket",
            "বিকাশে", "বিকাশ দিয়ে", "বিকাশ থেকে", "নগদে", "নগদ দিয়ে", "রকেটে",
            "ইউপিআই", "জিপে", "ফোনপে", "পেটিএম", "অনলাইন",
            "यूपीआई", "गूगल पे", "फोनपे", "पेटीएम", "ऑनलाइन"
        ).any { it in lower } -> "UPI"
        listOf("credit", "ক্রেডিট", "क्रेडिट").any { it in lower } -> "Credit Card"
        listOf("card", "debit", "কার্ড", "ডেবিট", "कार्ड", "डेबिट").any { it in lower } -> "Debit Card"
        listOf("bank", "transfer", "ব্যাংক", "ট্রান্সফার", "बैंक", "ट्रांसफर").any { it in lower } -> "Bank Transfer"
        else -> "Cash"
    }

    private fun detectExpenseDate(lower: String, todayDate: String): String = when {
        listOf("পরশু", "परसों").any { it in lower } -> {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -2)
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
        listOf("গতকাল", "কালকে", "कल", "yesterday").any { it in lower } ->
            AppFormatters.getDateBounds("yesterday").startDate
        else -> todayDate
    }

    private fun detectExplicitCategoryMention(lower: String, categories: List<CategoryEntity>): String? {
        categories.firstOrNull { cat ->
            (cat.name.length >= 3 && cat.name.lowercase(Locale.ROOT) in lower) ||
                (cat.nameBn.length >= 2 && cat.nameBn.lowercase(Locale.ROOT) in lower)
        }?.let { return it.id }

        val inferred = inferCategoryId(lower, categories)
        return inferred.takeIf { it != "cat_other" }
    }

    private fun inferCategoryId(text: String, categories: List<CategoryEntity>): String {
        val lower = text.lowercase(Locale.ROOT)
        val validIds = categories.map { it.id }.toSet()

        categories.firstOrNull { cat ->
            (cat.nameBn.length >= 2 && cat.nameBn.lowercase(Locale.ROOT) in lower) ||
                (cat.name.length >= 3 && cat.name.lowercase(Locale.ROOT) in lower)
        }?.let { return it.id }

        val candidate = when {
            listOf(
                "চা", "কফি", "নাস্তা", "খাবার", "দুপুর", "রাত", "বিরিয়ানি", "বিরিয়ানি", "হোটেল", "রেস্তোরাঁ",
                "মিষ্টি", "ফুচকা", "চাউমিন", "মোমো", "রুটি", "ভাত", "বিস্কুট", "টিফিন", "সিঙ্গারা", "চপ",
                "পরাটা", "লুচি", "কেক", "আইসক্রিম", "ঠান্ডা", "পাউরুটি", "চানাচুর", "জলের বোতল", "পান",
                "चाय", "कॉफी", "नाश्ता", "खाना", "खाने", "होटल", "मिठाई", "tea", "coffee", "food", "nasta", "lunch", "dinner", "snack", "breakfast"
            ).any { it in lower } -> "cat_food"
            listOf("দুধ", "দই", "ছানা", "মাখন", "পনির", "ঘি", "दूध", "दही", "पनीर", "मक्खन", "milk", "dairy", "curd").any { it in lower } -> "cat_dairy"
            listOf(
                "বাজার", "সবজি", "মুদি", "চাল", "ডাল", "মাছ", "মাংস", "মুরগি", "ফল", "ডিম", "আলু", "পেঁয়াজ", "পেঁয়াজ",
                "আদা", "রসুন", "মসলা", "লবণ", "চিনি", "আটা", "ময়দা", "সরিষার তেল", "সয়াবিন তেল",
                "आटा", "सब्जी", "राशन", "बाजार", "चावल", "दाल", "फल", "अंडा", "grocery", "vegetable", "fish", "meat"
            ).any { it in lower } -> "cat_groceries"
            listOf(
                "পেট্রোল", "ডিজেল", "তেল", "বাস", "অটো", "টোটো", "ভ্যান", "রিকশা", "ট্রেন", "মেট্রো", "ট্যাক্সি", "উবার",
                "বাইক", "ভাড়া", "যাতায়াত", "সিএনজি", "টোল", "পার্কিং", "সার্ভিসিং", "পাম্প",
                "पेट्रोल", "डीजल", "बस", "ऑटो", "रिक्शा", "ट्रेन", "किराया", "petrol", "fuel", "bus", "auto", "rickshaw", "uber", "fare", "toto"
            ).any { it in lower } -> "cat_fuel"
            listOf(
                "বিল", "বিদ্যুৎ", "কারেন্ট", "গ্যাস", "সিলিন্ডার", "পানি", "জল বিল", "রিচার্জ", "মোবাইল", "নেট",
                "ওয়াইফাই", "ওয়াইফাই", "ব্রডব্যান্ড", "ডিশ", "কেবল", "ইন্টারনেট", "ইএমআই", "কিস্তি",
                "बिजली", "गैस", "रिचार्ज", "वाईफाई", "बिल", "electricity", "recharge", "wifi", "internet", "gas", "bill"
            ).any { it in lower } -> "cat_bills"
            listOf("বাড়ি", "বাড়ি", "বাসা ভাড়া", "ঘর ভাড়া", "ঘর", "ফার্নিচার", "মেরামত", "মিস্ত্রি", "मकान", "घर", "rent", "house", "home").any { it in lower } -> "cat_home"
            listOf(
                "শপিং", "কেনাকাটা", "জামা", "পোশাক", "কাপড়", "কাপড়", "জুতা", "জুতো", "স্যান্ডেল", "শার্ট", "প্যান্ট",
                "গেঞ্জি", "শাড়ি", "ব্যাগ", "ঘড়ি", "চশমা", "সেলুন", "চুল কাটা", "কসমেটিক", "মোবাইল কভার",
                "शॉपिंग", "कपड़े", "जूते", "shopping", "clothes", "shirt", "shoes"
            ).any { it in lower } -> "cat_shopping"
            listOf(
                "ওষুধ", "ডাক্তার", "হাসপাতাল", "ক্লিনিক", "নার্সিং হোম", "চিকিৎসা", "ফার্মেসি", "টেস্ট", "ব্লাড টেস্ট", "এক্স-রে", "প্যাথলজি",
                "दवा", "डॉक्टर", "अस्पताल", "medicine", "doctor", "hospital", "pharmacy"
            ).any { it in lower } -> "cat_healthcare"
            listOf("বই", "খাতা", "কলম", "স্কুল", "কলেজ", "টিউশন", "কোর্স", "ফি", "किताब", "स्कूल", "कॉलेज", "ट्यूशन", "book", "school", "tuition", "education").any { it in lower } -> "cat_education"
            listOf("সিনেমা", "মুভি", "গেম", "আড্ডা", "বিনোদন", "পার্টি", "সাবস্ক্রিপশন", "मूवी", "फिल्म", "गेम", "पार्टी", "movie", "game", "cinema", "party").any { it in lower } -> "cat_entertainment"
            listOf("ভ্রমণ", "ট্যুর", "টিকেট", "টিকিট", "ফ্লাইট", "ঘুরতে", "यात्रा", "टिकट", "टूर", "travel", "trip", "ticket", "flight").any { it in lower } -> "cat_travel"
            listOf("পরিবার", "উপহার", "গিফট", "সাহায্য", "দান", "চাঁদা", "পুজো", "মা", "বাবা", "परिवार", "उपहार", "गिफ्ट", "family", "gift", "donation").any { it in lower } -> "cat_family"
            else -> "cat_other"
        }

        return when {
            candidate in validIds -> candidate
            "cat_other" in validIds -> "cat_other"
            else -> categories.lastOrNull()?.id ?: "cat_other"
        }
    }

    private fun handleCompanionConversation(
        raw: String,
        lower: String,
        tokens: List<String>,
        voicePersonaName: String,
        todayDate: String,
        expenses: List<ExpenseEntity>,
        history: List<AiChatTurn>,
        isHi: Boolean
    ): ScoredOfflineResult {
        val turnSeed = history.size + raw.length

        // A. Mic / Hearing check ("শুনতে পাচ্ছ", "শুনছো", "হ্যালো শুনছ")
        if (listOf("শুনতে পাচ্ছ", "শুনতে পাও", "শুনছো", "শুনছ", "আওয়াজ", "আওয়াজ", "सुन रहे हो", "आवाज आ रही", "सुन पा रहे", "can you hear").any { it in lower }) {
            val reply = if (isHi) {
                "हाँ बॉस, मैं तुम्हारी आवाज़ बिल्कुल साफ सुन पा रहा हूँ! बताओ क्या खर्च लिखूँ या किसका हिसाब बताऊँ?"
            } else {
                "হ্যাঁ বস, তোমার কথা একদম পরিষ্কার শুনতে পাচ্ছি! বলো কী খরচ লিখব বা কোন হিসাবটা বলব?"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "happy", shouldKeepListening = true),
                confidenceScore = 86
            )
        }

        // B. Greetings
        if (listOf("হ্যালো", "হাই", "হেই", "নমস্কার", "আসসালামু", "সালাম", "সুপ্রভাত", "শুভ সকাল", "শুভ সন্ধ্যা", "हेलो", "हाय", "नमस्ते", "नमस्कार", "सुप्रभात", "hello", "hi", "hey").any { it in lower }) {
            val reply = if (isHi) {
                listOf(
                    "नमस्ते बॉस! मैं $voicePersonaName हूँ, पूरी तरह ऑफलाइन तैयार हूँ। बताओ क्या मदद करूँ?",
                    "हेलो विकास! सब बढ़िया? आज का कोई खर्च लिखना है या बस थोड़ी बात करनी है?"
                )[turnSeed % 2]
            } else {
                listOf(
                    "হ্যালো বস! আমি $voicePersonaName, একদম অফলাইনেই তোমার পাশে আছি। বলো কী সাহায্য লাগবে?",
                    "হ্যালো বিকাশ! কেমন চলছে দিনটা? আজকের কোনো খরচ লিখব নাকি একটু গল্প করব?"
                )[turnSeed % 2]
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "happy", shouldKeepListening = true),
                confidenceScore = 80
            )
        }

        // C. How are you?
        if (listOf("কেমন আছ", "কি খবর", "ভালো আছ", "कैसे हो", "क्या हाल", "सब ठीक", "kemon acho", "ki khobor", "kaise ho", "how are you").any { it in lower }) {
            val reply = if (isHi) {
                "मैं एकदम बढ़िया हूँ बॉस! बिना इंटरनेट के भी पूरी एनर्जी में हूँ। तुम बताओ, तुम्हारा दिन कैसा चल रहा है?"
            } else {
                "আমি একদম দারুণ আছি বস! ইন্টারনেট ছাড়াই পুরোদমে তৈরি আছি। তুমি কেমন আছো বলো?"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "happy", shouldKeepListening = true),
                confidenceScore = 82
            )
        }

        // D. User introduces themselves ("আমার নাম বিকাশ", "আমি বিকাশ")
        if (listOf("আমার নাম", "আমি বিকাশ", "मेरा नाम", "मैं विकास").any { it in lower }) {
            val reply = if (isHi) {
                "अरे विकास बॉस, तुम्हें भला मैं कैसे भूल सकता हूँ! बताओ आज क्या काम है?"
            } else {
                "আরে বিকাশ বস, তোমাকে কি কখনো ভুলতে পারি! বলো আজ কী কাজ করতে হবে?"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 82
            )
        }

        // E. Identity / Offline check
        if (listOf("তুমি কে", "তোমার নাম", "অফলাইন", "ইন্টারনেট", "तुम कौन", "तुम्हारा नाम", "ऑफलाइन", "इंटरनेट", "who are you", "offline").any { it in lower }) {
            val reply = if (isHi) {
                "मैं तुम्हारा ऑफलाइन AI साथी $voicePersonaName हूँ बॉस! मैं बिना इंटरनेट के भी खर्च लिख सकता हूँ, बजट संभाल सकता हूँ और तुमसे हिंदी या बंगाली में बात कर सकता हूँ।"
            } else {
                "আমি তোমার অফলাইন AI সঙ্গী $voicePersonaName, বস! কোনো ইন্টারনেট ছাড়াই তোমার খরচ লেখা, বাজেট রাখা, হিসাব বলা আর গল্প করা — সবই আমি ফোনের ভেতর থেকেই করতে পারি।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 82
            )
        }

        // F. Capabilities / Help
        if (listOf("কি কি করতে পারো", "কি করতে পারো", "সাহায্য", "হেল্প", "क्या कर सकते", "मदद", "हेल्प", "help").any { it in lower }) {
            val reply = if (isHi) {
                "बॉस, मैं ऑफलाइन ही खर्च सेव कर सकता हूँ, आज या इस महीने का कुल हिसाब बता सकता हूँ, बजट सेट कर सकता हूँ, आखिरी खर्च हटा सकता हूँ, थीम बदल सकता हूँ और हिसाब-किताब भी जोड़ सकता हूँ। बस बोलो!"
            } else {
                "বস, আমি পুরোপুরি অফলাইনেই খরচ সেভ করতে পারি, আজ বা এই মাসের মোট হিসাব বলতে পারি, বাজেট সেট করতে পারি, শেষ খরচ মুছতে পারি, ডার্ক-লাইট মোড বদলাতে পারি আর যোগ-বিয়োগও করে দিতে পারি। খালি বলো কী করতে হবে!"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "supportive", shouldKeepListening = true),
                confidenceScore = 82
            )
        }

        // G. Eating / Meals / Daily life chat
        if (listOf("কি খাব", "খেয়েছো", "খেয়েছো", "খিদে", "ক্ষুধা", "ভাত খাব", "নাস্তা", "क्या खाऊं", "खाना खाया", "भूख").any { it in lower }) {
            val reply = if (isHi) {
                "बॉस, वक्त पर अच्छा खाना खा लेना! और खाना खाने के बाद जितना खर्च हो, बस बोल देना — मैं तुरंत सेव कर लूंगा।"
            } else {
                "বস, সময়মতো ভালো করে খাওয়া-দাওয়া করে নাও! আর খাওয়ার পর যা খরচ হবে শুধু বলে দিও, আমি সাথে সাথে লিখে রাখব।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "caring", shouldKeepListening = true),
                confidenceScore = 76
            )
        }

        // H. Tired / Sad / Stressed empathy
        if (listOf("ক্লান্ত", "মন খারাপ", "টেনশন", "চাপ", "কষ্ট", "ভালো লাগছে না", "বিরক্ত", "थक", "उदास", "टेंशन", "परेशान", "अच्छा नहीं").any { it in lower }) {
            val reply = if (isHi) {
                "अरे बॉस, थोड़ा आराम कर लो। दिनभर की भागदौड़ में थकान होना आम बात है। गहरी सांस लो, थोड़ा पानी पियो — मैं हूँ ना, जो मन में हो खुलकर बताओ।"
            } else {
                "আরে বস, একটু জিরিয়ে নাও। সারাদিনের ব্যস্ততায় ক্লান্ত লাগা একদম স্বাভাবিক। একটু জল খাও আর শান্ত হয়ে বসো — আমি আছি তো, মন খুলে বলো কী হয়েছে।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "caring", shouldKeepListening = true),
                confidenceScore = 80
            )
        }

        // I. Happy / Compliments / Praise
        if (listOf("খুশি", "দারুণ", "ভালো লাগছে", "মজা", "অসাধারণ", "ভালো কাজ", "সাবাশ", "সুন্দর", "खुश", "बढ़िया", "मज़ा", "अच्छा लगा", "शाबाश", "good job").any { it in lower }) {
            val reply = if (isHi) {
                "वाह बॉस, सुनकर बहुत अच्छा लगा! ऐसे ही हमेशा खुश रहो। बताओ और क्या मदद करूँ?"
            } else {
                "বাহ বস, শুনে মনটা ভরে গেল! এমন হাসিখুশি থেকো সবসময়। বলো আর কী সাহায্য লাগবে?"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "excited", shouldKeepListening = true),
                confidenceScore = 78
            )
        }

        // J. Thanks
        if (listOf("ধন্যবাদ", "থ্যাংক", "থ্যাঙ্ক", "শুকরিয়া", "শুকরিয়া", "धन्यवाद", "शुक्रिया", "थैंक", "thank").any { it in lower }) {
            val reply = if (isHi) {
                "अरे बॉस, अपनों को धन्यवाद नहीं कहते! जब भी ज़रूरत हो बस बोल देना।"
            } else {
                "আরে বস, নিজের লোককে আবার ধন্যবাদ কিসের! যখনই লাগবে খালি বলবে।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 82
            )
        }

        // K. Joke / Story / Chat
        if (listOf("গল্প", "জোক", "কৌতুক", "হাসির", "মজার কথা", "কবিতা", "चुटकुला", "जोक", "मज़ाक", "कहानी").any { it in lower }) {
            val reply = if (isHi) {
                listOf(
                    "सुनो बॉस — एक दोस्त ने दूसरे से पूछा, पैसा बचाने का सबसे अच्छा तरीका क्या है? दूसरा बोला, हर खर्च विकास हिसाब में लिखो, फिर खुद ही समझ आ जाएगा पैसे कहाँ उड़ रहे हैं!",
                    "एक छोटी सी बात सुनो बॉस — चाय की चुस्की और सही हिसाब, ये दोनों मिल जाएं तो दिन अपने आप शानदार हो जाता है!"
                )[turnSeed % 2]
            } else {
                listOf(
                    "শোনো বস — এক বন্ধু আরেক বন্ধুকে বলল, টাকা জমানোর সেরা উপায় কী? দ্বিতীয় বন্ধু বলল, প্রতিটা খরচ বিকাশ হিসাবে লিখে রাখো, তাহলেই দেখবে চা-নাস্তা খেতে গিয়েও দু’বার ভাবছো!",
                    "একটা মজার কথা বলি বস — পকেটে টাকা থাকুক বা না থাকুক, বিকাশ হিসাবে হিসাব ঠিক থাকলে মনে কিন্তু দারুণ শান্তি থাকে!"
                )[turnSeed % 2]
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "playful", shouldKeepListening = true),
                confidenceScore = 80
            )
        }

        // L. Short affirmations ("হ্যাঁ", "ঠিক আছে", "ওকে", "আচ্ছা", "হুম")
        if (tokens.size <= 2 && listOf("হ্যাঁ", "হ্যা", "হুম", "আচ্ছা", "ঠিক আছে", "ওকে", "ভালো", "हाँ", "हम्म", "अच्छा", "ठीक है", "ओके", "ok", "okay", "yes", "haan").any { it in lower }) {
            val reply = if (isHi) {
                "ठीक है बॉस! कोई खर्च लिखना है या हिसाब देखना है तो सीधे बोलो।"
            } else {
                "ঠিক আছে বস! কোনো খরচ লিখতে চাইলে বা হিসাব দেখতে চাইলে সরাসরি বলো।"
            }
            return ScoredOfflineResult(
                AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
                confidenceScore = 70
            )
        }

        // M. Smart clarification fallback: gently echo what the offline mic heard so the user knows immediately
        val heardSnippet = raw.take(36)
        val todayTotal = expenses.filter { it.expenseDate == todayDate }.sumOf { it.amount }
        val reply = if (isHi) {
            "बॉस, मैंने सुना ‘$heardSnippet’ — थोड़ा साफ बोलो, क्या कोई नया खर्च लिखूँ जैसे ‘चाय 50 रुपये’, या आज का हिसाब बताऊँ?"
        } else {
            if (todayTotal > 0) {
                "বস, আমি শুনলাম ‘$heardSnippet’ — একটু পরিষ্কার করে বলো, এটা কি নতুন খরচ লিখব (যেমন ‘চা ৫০ টাকা’) নাকি আজকের হিসাব বলব?"
            } else {
                "বস, আমি শুনলাম ‘$heardSnippet’ — একটু পরিষ্কার করে বলো তো, কোনো খরচ লিখব যেমন ‘চা ৫০ টাকা’, নাকি এই মাসের হিসাব বলব?"
            }
        }
        return ScoredOfflineResult(
            AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true),
            confidenceScore = 20
        )
    }

    private fun formatAmt(amount: Double): String {
        return if (abs(amount - amount.roundToInt()) < 0.01) {
            amount.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }
}
