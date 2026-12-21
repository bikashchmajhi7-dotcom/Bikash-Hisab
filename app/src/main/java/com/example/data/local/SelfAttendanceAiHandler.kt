package com.example.data.local

import com.example.data.preferences.LeaveBalanceQuotas
import com.example.data.preferences.SalaryAdjustment
import com.example.data.preferences.SalaryRules
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceSettings
import com.example.data.preferences.SelfAttendanceStatus
import com.example.data.remote.AiFriendResponse
import com.example.data.remote.AiSelfAttendanceCommand
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

data class SelfAttendanceAiContext(
    val days: Map<String, SelfAttendanceDay> = emptyMap(),
    val settings: SelfAttendanceSettings = SelfAttendanceSettings(),
    val quotas: LeaveBalanceQuotas = LeaveBalanceQuotas(),
    val salaryRules: SalaryRules = SalaryRules(),
    val adjustments: List<SalaryAdjustment> = emptyList(),
    val hideInsights: Boolean = false,
    val isScreenOpen: Boolean = false
)

/**
 * Full-featured natural Bengali / Hindi / Banglish / Hinglish AI handler for Self Attendance.
 * Supports:
 * - Opening Self Attendance
 * - Marking single date or date ranges: Present, Absent, Half Day, Weekly Off, Holiday, Leave (PL/CL/SL/OL)
 * - Adding/editing OverTime (hours), Shift (Morning/Afternoon/Night/General/A/B/C/M/G/N), Work Mode (Office/WFH/Field/Site/Remote),
 *   In/Out Time, and Day Notes (individually or combined in one sentence)
 * - Clearing a specific day, current/target month, or all records
 * - Updating title, target %, hide/show insights, leave balance quotas (PL/CL/SL/OL)
 * - Updating salary rules (monthly/daily pay, OT rate, paid leave/weekly off/holiday, half-day %, cycle day)
 * - Adding/removing salary advances, deductions, and bonuses
 * - Answering attendance stats, percentages, target advice, leave balance, specific day lookup, notes search, and full net salary calculation
 */
object SelfAttendanceAiHandler {

    fun tryHandle(
        raw: String,
        normalized: String,
        todayDate: String,
        sym: String,
        ctx: SelfAttendanceAiContext,
        isHi: Boolean
    ): Pair<AiFriendResponse, Int>? {
        val normLower = normalized.lowercase(Locale.ROOT)

        // 1. Open Self Attendance Screen
        if (isOpenAttendanceCommand(normLower)) {
            return AiFriendResponse(
                replyText = if (isHi) {
                    "लीजिए बॉस, सेल्फ अटेंडेंस खोल दिया है।"
                } else {
                    "এই নাও বস, সেল্ফ অ্যাটেনডেন্স খুলে দিয়েছি।"
                },
                detectedEmotion = "happy",
                actionType = "NAVIGATE_TAB",
                targetTab = "self_attendance",
                shouldKeepListening = true
            ) to 96
        }

        // 2. Hide / Show Insights
        detectInsightsToggle(normLower)?.let { hide ->
            val reply = when {
                hide && isHi -> "ठीक है बॉस, सेल्फ अटेंडेंस के इनसाइट्स छुपा दिए हैं।"
                hide -> "ঠিক আছে বস, সেল্ফ অ্যাটেনডেন্সের ইনসাইটস লুকিয়ে দিয়েছি।"
                isHi -> "हो गया बॉस, सेल्फ अटेंडेंस के इनसाइट्स फिर से दिखा दिए हैं।"
                else -> "হয়ে গেছে বস, সেল্ফ অ্যাটেনডেন্সের ইনসাইটস আবার দেখানো চালু করে দিয়েছি।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = AiSelfAttendanceCommand(
                    operation = "SET_HIDE_INSIGHTS",
                    hideInsights = hide
                ),
                shouldKeepListening = true
            ) to 95
        }

        // 3. Update Target Attendance Percentage
        parseUpdateTargetPercent(normalized, normLower, ctx.isScreenOpen)?.let { pct ->
            val reply = if (isHi) {
                "हो गया बॉस, अटेंडेंस का टारगेट $pct% सेट कर दिया है।"
            } else {
                "হয়ে গেছে বস, অ্যাটেনডেন্সের টার্গেট $pct% সেট করে দিয়েছি।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = AiSelfAttendanceCommand(
                    operation = "UPDATE_TARGET",
                    targetPercent = pct
                ),
                shouldKeepListening = true
            ) to 96
        }

        // 4. Update Workplace / Subject Title
        parseUpdateTitle(raw, normLower, ctx.isScreenOpen)?.let { newTitle ->
            val reply = if (isHi) {
                "ठीक है बॉस, सेल्फ अटेंडेंस का नाम बदलकर '$newTitle' कर दिया है।"
            } else {
                "ঠিক আছে বস, সেল্ফ অ্যাটেনডেন্সের নাম বদলে ‘$newTitle’ করে দিয়েছি।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = AiSelfAttendanceCommand(
                    operation = "UPDATE_TITLE",
                    title = newTitle
                ),
                shouldKeepListening = true
            ) to 95
        }

        // 5. Update Leave Balance Quotas (PL / CL / SL / OL)
        parseUpdateLeaveQuotas(normalized, normLower)?.let { cmd ->
            val parts = buildList {
                cmd.quotaPrivileged?.let { add("PL $it") }
                cmd.quotaCasual?.let { add("CL $it") }
                cmd.quotaSick?.let { add("SL $it") }
                cmd.quotaOther?.let { add("OL $it") }
            }.joinToString(", ")
            val reply = if (isHi) {
                "सेव कर दिया बॉस, लीव बैलेंस कोटा अपडेट हो गया ($parts)।"
            } else {
                "সেভ করে দিয়েছি বস, লিভ ব্যালেন্স কোটা আপডেট হয়ে গেছে ($parts)।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = cmd,
                shouldKeepListening = true
            ) to 96
        }

        // 6. Delete last Advance / Bonus / Deduction
        if (isDeleteLastAdjustmentCommand(normLower)) {
            val latest = ctx.adjustments.firstOrNull()
            return if (latest == null) {
                AiFriendResponse(
                    replyText = if (isHi) {
                        "बॉस, अभी कोई एडवांस, बोनस या डिडक्शन सेव नहीं है।"
                    } else {
                        "বস, এখনো কোনো অ্যাডভান্স, বোনাস বা ডিডাকশন সেভ করা নেই।"
                    },
                    detectedEmotion = "calm",
                    actionType = "NONE",
                    shouldKeepListening = true
                ) to 94
            } else {
                AiFriendResponse(
                    replyText = if (isHi) {
                        "ठीक है बॉस, आखिरी ${adjustmentLabelHi(latest.type)} ($sym${fmtNum(latest.amount)}) हटा दिया है।"
                    } else {
                        "ঠিক আছে বস, শেষ ${adjustmentLabelBn(latest.type)} ($sym${fmtNum(latest.amount)}) মুছে দিয়েছি।"
                    },
                    detectedEmotion = "supportive",
                    actionType = "SELF_ATTENDANCE",
                    selfAttendance = AiSelfAttendanceCommand(operation = "DELETE_LAST_SALARY_ADJUSTMENT"),
                    shouldKeepListening = true
                ) to 96
            }
        }

        // 7. Add Salary Advance / Bonus / Deduction
        parseAddSalaryAdjustment(raw, normalized, normLower, todayDate, ctx.isScreenOpen)?.let { cmd ->
            val amt = cmd.adjustmentAmount ?: 0.0
            val type = cmd.adjustmentType ?: "ADVANCE"
            val reply = if (isHi) {
                "लिख लिया बॉस! $sym${fmtNum(amt)} का ${adjustmentLabelHi(type)} सेल्फ अटेंडेंस में जोड़ दिया है।"
            } else {
                "লিখে রেখেছি বস! $sym${fmtNum(amt)} ${adjustmentLabelBn(type)} সেল্ফ অ্যাটেনডেন্সে যোগ হয়ে গেছে।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = cmd,
                shouldKeepListening = true
            ) to 97
        }

        // 8. Update Salary Rules (Base Pay, Daily Wage, OT Rate, Paid toggles, Cycle Day, Half Day %)
        parseUpdateSalaryRules(normalized, normLower, ctx.isScreenOpen)?.let { cmd ->
            val changes = buildList {
                cmd.salaryBasePay?.let {
                    val label = if (cmd.salaryPayType == "DAILY") {
                        if (isHi) "दैनिक वेतन $sym${fmtNum(it)}" else "দৈনিক মজুরি $sym${fmtNum(it)}"
                    } else {
                        if (isHi) "मासिक सैलरी $sym${fmtNum(it)}" else "মাসিক বেতন $sym${fmtNum(it)}"
                    }
                    add(label)
                }
                cmd.salaryOtRate?.let {
                    add(if (isHi) "ओटी रेट $sym${fmtNum(it)}/घंटा" else "ওটি রেট $sym${fmtNum(it)}/ঘণ্টা")
                }
                cmd.salaryHalfDayPercent?.let {
                    add(if (isHi) "हाफ डे $it%" else "হাফ ডে $it%")
                }
                cmd.salaryCycleStartDay?.let {
                    add(if (isHi) "सैलरी साइकिल $it तारीख" else "স্যালারি সাইকেল $it তারিখ")
                }
                cmd.salaryPaidLeave?.let {
                    add(if (isHi) "पेड लीव ${if (it) "चालू" else "बंद"}" else "পেড লিভ ${if (it) "চালু" else "বন্ধ"}")
                }
                cmd.salaryPaidWeeklyOff?.let {
                    add(if (isHi) "पेड वीकली ऑफ ${if (it) "चालू" else "बंद"}" else "পেড উইকলি অফ ${if (it) "চালু" else "বন্ধ"}")
                }
                cmd.salaryPaidHoliday?.let {
                    add(if (isHi) "पेड हॉलिडे ${if (it) "चालू" else "बंद"}" else "পেড হলিডে ${if (it) "চালু" else "বন্ধ"}")
                }
            }.joinToString(", ")
            val reply = if (isHi) {
                "हो गया बॉस! सैलरी नियम अपडेट कर दिए हैं: $changes।"
            } else {
                "হয়ে গেছে বস! স্যালারি নিয়ম আপডেট করে দিয়েছি: $changes।"
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = cmd,
                shouldKeepListening = true
            ) to 97
        }

        // 9. Clear Attendance (All / Month / Specific Day(s))
        parseClearAttendanceCommand(normalized, normLower, todayDate, ctx.isScreenOpen)?.let { cmd ->
            val reply = when (cmd.operation) {
                "CLEAR_ALL" -> if (isHi) {
                    "ठीक है बॉस, सेल्फ अटेंडेंस का सारा डेटा क्लियर कर दिया है।"
                } else {
                    "ঠিক আছে বস, সেল্ফ অ্যাটেনডেন্সের সব ডেটা ক্লিয়ার করে দিয়েছি।"
                }
                "CLEAR_MONTH" -> if (isHi) {
                    "हो गया बॉस, ${cmd.yearMonthPrefix ?: todayDate.take(7)} महीने की सारी अटेंडेंस हटा दी है।"
                } else {
                    "হয়ে গেছে বস, ${cmd.yearMonthPrefix ?: todayDate.take(7)} মাসের সব অ্যাটেনডেন্স মুছে দিয়েছি।"
                }
                else -> {
                    val dateLabel = formatDateLabel(cmd.dates.firstOrNull() ?: todayDate, todayDate, isHi)
                    if (isHi) {
                        "हो गया बॉस, $dateLabel की अटेंडेंस क्लियर कर दी है।"
                    } else {
                        "হয়ে গেছে বস, $dateLabel-এর অ্যাটেনডেন্স ক্লিয়ার করে দিয়েছি।"
                    }
                }
            }
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "supportive",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = cmd,
                shouldKeepListening = true
            ) to 97
        }

        // 10. Queries: Salary Calculation, Leave Balance, Notes Search, Specific Day Check, Summary / Percentage / Advice
        handleAttendanceQueries(normalized, normLower, todayDate, sym, ctx, isHi)?.let { resp ->
            return resp to 95
        }

        // 11. Mark / Update Attendance Day(s): Status, OT, Shift, Work Mode, In/Out Time, Note (single or combined)
        parseMarkAttendanceCommand(raw, normalized, normLower, todayDate, ctx)?.let { cmd ->
            val reply = buildMarkConfirmationReply(cmd, todayDate, isHi)
            return AiFriendResponse(
                replyText = reply,
                detectedEmotion = "happy",
                actionType = "SELF_ATTENDANCE",
                selfAttendance = cmd,
                shouldKeepListening = true
            ) to 99
        }

        return null
    }

    private fun isOpenAttendanceCommand(lower: String): Boolean {
        val mentionsAttendance = listOf(
            "সেল্ফ অ্যাটেনডেন্স", "সেল্ফ এটেনডেন্স", "অ্যাটেনডেন্স", "এটেনডেন্স", "অ্যাটেণ্ডেন্স", "হাজিরা",
            "सेल्फ अटेंडेंस", "अटेंडेंस", "हाजिरी", "हाज़िरी",
            "self attendance", "attendance"
        ).any { it in lower }
        if (!mentionsAttendance) return false
        val hasOpenVerb = listOf(
            "খোলো", "খুলো", "খুলে দাও", "যাও", "ওপেন", "চলো", "দেখতে চাই",
            "खोलो", "जाओ", "ओपन", "open", "go to", "show calendar"
        ).any { it in lower }
        // Don't hijack "অ্যাটেনডেন্স দেখাও" / "অ্যাটেনডেন্স বলো" if user is asking stats
        val isStatQuery = listOf("কত", "রিপোর্ট", "পার্সেন্ট", "কয়দিন", "কয়দিন", "कितना", "कितने", "रिपोर्ट", "percent", "%").any { it in lower }
        return hasOpenVerb && !isStatQuery
    }

    private fun detectInsightsToggle(lower: String): Boolean? {
        val mentionsInsights = listOf("ইনসাইটস", "ইনসাইট", "इनसाइट", "insights", "insight").any { it in lower }
        if (!mentionsInsights) return null
        val wantsHide = listOf("লুকাও", "লুকিয়ে", "হাইড", "বন্ধ", "ছাপাও", "छुपा", "हाइड", "बंद", "hide", "off").any { it in lower }
        if (wantsHide) return true
        val wantsShow = listOf("দেখাও", "শো", "চালু", "অন", "दिखाओ", "शो", "चालू", "show", "on").any { it in lower }
        if (wantsShow) return false
        return null
    }

    private fun parseUpdateTargetPercent(normalized: String, lower: String, isScreenOpen: Boolean): Int? {
        val mentionsTarget = listOf("টার্গেট", "ট্যার্গেট", "टारगेट", "target").any { it in lower }
        if (!mentionsTarget) return null
        val mentionsAttendanceOrOpen = isScreenOpen || listOf(
            "অ্যাটেনডেন্স", "এটেনডেন্স", "হাজিরা", "পার্সেন্ট", "শতাংশ", "%",
            "अटेंडेंस", "प्रतिशत", "परसेंट", "percent", "attendance"
        ).any { it in lower }
        if (!mentionsAttendanceOrOpen) return null
        val isQuestion = listOf("কত", "কী", "কি", "বলো", "कितना", "क्या", "बताओ", "?").any { it in lower } &&
            listOf("করো", "কর", "সেট", "রাখো", "দাও", "বদলাও", "करो", "सेट", "रखो", "set", "change", "update").none { it in lower }
        if (isQuestion) return null

        val num = extractNumber(normalized)?.toInt() ?: return null
        return num.takeIf { it in 1..100 }
    }

    private fun parseUpdateTitle(raw: String, lower: String, isScreenOpen: Boolean): String? {
        val mentionsTitle = listOf(
            "অ্যাটেনডেন্সের নাম", "অ্যাটেনডেন্স নাম", "কোম্পানির নাম", "অফিসের নাম", "সাবজেক্টের নাম", "টাইটেল",
            "अटेंडेंस का नाम", "कंपनी का नाम", "ऑफिस का नाम", "टाइटल",
            "attendance title", "company name", "change title", "rename attendance"
        ).any { it in lower } || (isScreenOpen && listOf("নাম বদলে", "নাম পরিবর্তন", "নাম রাখো", "नाम बदलकर", "नाम रखो").any { it in lower })
        if (!mentionsTitle) return null
        if (listOf("কত", "কী", "কি আছে", "क्या है", "?").any { it in lower }) return null

        val cleaned = raw
            .replace(
                Regex(
                    "সেল্ফ|অ্যাটেনডেন্সের|অ্যাটেনডেন্স|এটেনডেন্স|কোম্পানির|অফিসের|সাবজেক্টের|টাইটেল|নাম|বদলে|পরিবর্তন|করে|করো|কর|রাখো|সেট|দাও|सेल्फ|अटेंडेंस|कंपनी|ऑफिस|का|की|टाइटल|नाम|बदलकर|रखो|सेट|करो|rename|attendance|company|title|name|to|set|change",
                    RegexOption.IGNORE_CASE
                ),
                " "
            )
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(':', '-', ',', '।', '"', '\'')
        return cleaned.takeIf { it.length in 2..60 }
    }

    private fun parseUpdateLeaveQuotas(normalized: String, lower: String): AiSelfAttendanceCommand? {
        val hasSetVerb = listOf(
            "সেট", "করো", "কর", "রাখো", "আপডেট", "বদলাও", "কোটা", "ব্যালেন্স",
            "सेट", "करो", "रखो", "अपडेट", "कोटा", "set", "update", "quota"
        ).any { it in lower }
        if (!hasSetVerb) return null
        val isQuestion = listOf("কত", "বাকি", "কয়টা", "কয়টা", "বলো", "দেখাও", "कितनी", "कितना", "बची", "बताओ", "?").any { it in lower } &&
            listOf("সেট", "করো", "কর", "রাখো", "আপডেট", "सेट", "करो", "रखो", "set", "update").none { it in lower }
        if (isQuestion) return null

        val pl = extractQuotaFor(normalized, listOf("pl", "পিএল", "পি এল", "প্রিভিলেজ", "প্রিভিলেজড", "पी एल", "प्रिविलेज", "privileged"))
        val cl = extractQuotaFor(normalized, listOf("cl", "সিএল", "সি এল", "ক্যাজুয়াল", "ক্যাজুয়াল", "सी एल", "कैजुअल", "casual"))
        val sl = extractQuotaFor(normalized, listOf("sl", "এসএল", "এস এল", "সিক", "মেডিকেল", "एस एल", "सिक", "sick", "medical"))
        val ol = extractQuotaFor(normalized, listOf("ol", "ওএল", "ও এল", "আদার লিভ", "অন্যান্য ছুটি", "ओ एल", "अदर लीव", "other leave"))

        if (pl == null && cl == null && sl == null && ol == null) return null
        return AiSelfAttendanceCommand(
            operation = "UPDATE_LEAVE_QUOTAS",
            quotaPrivileged = pl,
            quotaCasual = cl,
            quotaSick = sl,
            quotaOther = ol
        )
    }

    private fun extractQuotaFor(text: String, aliases: List<String>): Int? {
        for (alias in aliases) {
            val escaped = Regex.escape(alias)
            val after = Regex("(?:^|\\s)$escaped(?:\\s+(?:লিভ|ছুটি|কোটা|leave|quota|ली|लीव))?\\s*[:=\\-]?\\s*(\\d{1,3})", RegexOption.IGNORE_CASE)
                .find(text)?.groupValues?.get(1)?.toIntOrNull()
            if (after != null) return after.coerceIn(0, 365)
            val before = Regex("(\\d{1,3})\\s*(?:টা|টি|দিন|दिन|days?)?\\s*$escaped(?:\\s|$)", RegexOption.IGNORE_CASE)
                .find(text)?.groupValues?.get(1)?.toIntOrNull()
            if (before != null) return before.coerceIn(0, 365)
        }
        return null
    }

    private fun isDeleteLastAdjustmentCommand(lower: String): Boolean {
        val hasDelete = listOf("মুছে", "ডিলিট", "হটাও", "কাটো", "বাদ দাও", "हटाओ", "डिलीट", "मिटा", "delete", "remove", "undo").any { it in lower }
        val hasTarget = listOf("অ্যাডভান্স", "এডভান্স", "বোনাস", "ডিডাকশন", "ইনসেন্টিভ", "एडवांस", "बोनस", "डिडक्शन", "advance", "bonus", "deduction").any { it in lower }
        return hasDelete && hasTarget
    }

    private fun parseAddSalaryAdjustment(
        raw: String,
        normalized: String,
        lower: String,
        todayDate: String,
        isScreenOpen: Boolean
    ): AiSelfAttendanceCommand? {
        val type = when {
            listOf("বোনাস", "ইনসেন্টিভ", "बोनस", "इंसेंटिव", "bonus", "incentive").any { it in lower } -> "BONUS"
            listOf("ডিডাকশন", "বেতন কাটা", "স্যালারি কাটা", "কাটা গেছে", "डिडक्शन", "कटौती", "सैलरी कट", "deduction").any { it in lower } -> "DEDUCTION"
            listOf("অ্যাডভান্স", "এডভান্স", "অগ্রিম", "एडवांस", "अग्रिम", "advance").any { it in lower } -> "ADVANCE"
            else -> return null
        }
        val isQuestion = listOf("কত", "বাকি", "মোট", "হিসাব", "বলো", "দেখাও", "कितना", "कुल", "बताओ", "दिखाओ", "?").any { it in lower } &&
            listOf("যোগ", "এড", "সেভ", "নিয়েছি", "নিয়েছি", "পেয়েছি", "পেয়েছি", "দাও", "করো", "जोड़ो", "लिया", "मिला", "add", "save").none { it in lower }
        if (isQuestion) return null

        // Make sure it's not an unrelated expense unless screen is open or salary/bonus/advance is explicit
        val amount = extractAmount(normalized) ?: return null
        if (amount <= 0.0) return null
        if (!isScreenOpen && type == "ADVANCE" && listOf("ভাড়া", "দোকান", "বাড়ি", "বাসা").any { it in lower } &&
            listOf("স্যালারি", "বেতন", "অ্যাটেনডেন্স", "salary", "attendance").none { it in lower }) {
            return null
        }

        val dates = resolveDates(normalized, lower, todayDate)
        val date = dates.firstOrNull() ?: todayDate
        val note = raw
            .replace(
                Regex(
                    "স্যালারি|বেতন|অ্যাটেনডেন্স|অ্যাডভান্স|এডভান্স|অগ্রিম|বোনাস|ইনসেন্টিভ|ডিডাকশন|টাকা|যোগ|এড|করো|কর|দাও|সেভ|নিয়েছি|নিয়েছি|পেয়েছি|পেয়েছি|আজ|আজকে|গতকাল|सैलरी|एडवांस|बोनस|डिडक्शन|रुपये|जोड़ो|सेव|करो|add|save|advance|bonus|deduction|salary|\\d+(?:\\.\\d+)?",
                    RegexOption.IGNORE_CASE
                ),
                " "
            )
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)

        return AiSelfAttendanceCommand(
            operation = "ADD_SALARY_ADJUSTMENT",
            adjustmentType = type,
            adjustmentAmount = amount,
            adjustmentDate = date,
            adjustmentNote = note
        )
    }

    private fun parseUpdateSalaryRules(
        normalized: String,
        lower: String,
        isScreenOpen: Boolean
    ): AiSelfAttendanceCommand? {
        val isQuestion = listOf("কত হলো", "কত পাবো", "কত হয়েছে", "কত হয়েছে", "হিসাব করো", "হিসাব বলো", "কত টাকা পাবো", "कितनी हुई", "कितनी बनेगी", "हिसाब बताओ", "calculate", "?", "estimate").any { it in lower }
        val hasUpdateVerb = listOf(
            "সেট", "করো", "কর", "রাখো", "আপডেট", "বদলাও", "চালু", "বন্ধ", "অন", "অফ",
            "सेट", "करो", "रखो", "अपडेट", "बदलो", "चालू", "बंद", "set", "update", "change", "enable", "disable"
        ).any { it in lower }
        if (isQuestion && !hasUpdateVerb) return null

        var payType: String? = null
        var basePay: Double? = null
        var otRate: Double? = null
        var paidLeave: Boolean? = null
        var paidWeeklyOff: Boolean? = null
        var paidHoliday: Boolean? = null
        var halfDayPct: Int? = null
        var cycleDay: Int? = null

        val mentionsOtRate = listOf("ওটি রেট", "ওভারটাইম রেট", "ওটির রেট", "ওটি টাকা", "ओटी रेट", "ओवरटाइम रेट", "ot rate", "overtime rate", "hourly rate").any { it in lower }
        if (mentionsOtRate) {
            otRate = extractAmount(normalized)?.takeIf { it >= 0.0 }
        }

        val mentionsDaily = listOf("ডেইলি ওয়েজ", "ডেইলি ওয়েজ", "ডেইলি রেট", "দৈনিক মজুরি", "দৈনিক বেতন", "রোজের বেতন", "প্রতিদিনের বেতন", "দৈনিক স্যালারি", "दैनिक वेतन", "डेली वेज", "रोज़ की सैलरी", "daily wage", "daily rate", "per day").any { it in lower }
        val mentionsMonthly = listOf("মাসিক বেতন", "মাসিক স্যালারি", "বেস স্যালারি", "মূল বেতন", "বেতন সেট", "স্যালারি সেট", "বেতন করো", "স্যালারি করো", "महीने की सैलरी", "मासिक सैलरी", "बेसिक सैलरी", "सैलरी सेट", "monthly salary", "base pay", "salary set").any { it in lower } ||
            (isScreenOpen && hasUpdateVerb && listOf("বেতন", "স্যালারি", "সেলারি", "सैलरी", "वेतन", "salary").any { it in lower } && !mentionsOtRate &&
                listOf("সাইকেল", "cycle", "অ্যাডভান্স", "advance", "বোনাস", "bonus").none { it in lower })

        if (mentionsDaily && hasUpdateVerb) {
            val amt = extractAmount(normalized)
            if (amt != null && amt > 0.0) {
                payType = "DAILY"
                basePay = amt
            }
        } else if (mentionsMonthly && hasUpdateVerb) {
            val amt = extractAmount(normalized)
            if (amt != null && amt > 0.0) {
                payType = "MONTHLY"
                basePay = amt
            }
        }

        val mentionsCycle = listOf("স্যালারি সাইকেল", "বেতনের তারিখ", "সাইকেল ডে", "सैलरी साइकिल", "salary cycle", "cycle day").any { it in lower }
        if (mentionsCycle && hasUpdateVerb) {
            cycleDay = extractNumber(normalized)?.toInt()?.coerceIn(1, 28)
        }

        val mentionsHalfPct = listOf("হাফ ডে পার্সেন্ট", "হাফ ডে রেট", "হাফ ডের %", "हाफ डे प्रतिशत", "half day percent", "half day %").any { it in lower }
        if (mentionsHalfPct && hasUpdateVerb) {
            halfDayPct = extractNumber(normalized)?.toInt()?.coerceIn(0, 100)
        }

        val wantsOn = listOf("চালু", "অন", "হ্যাঁ", "ইয়েস", "चालू", "ऑन", "enable", "on", "true").any { it in lower }
        val wantsOff = listOf("বন্ধ", "অফ", "না", "বিনা", "बंद", "ऑफ", "disable", "off", "false", "unpaid").any { it in lower }
        if (wantsOn || wantsOff) {
            val flag = if (wantsOff && !wantsOn) false else true
            if (listOf("পেড লিভ", "पेड लीव", "paid leave").any { it in lower }) paidLeave = flag
            if (listOf("পেড উইকলি", "पेड वीकली", "paid weekly").any { it in lower }) paidWeeklyOff = flag
            if (listOf("পেড হলিডে", "पेड हॉलिडे", "paid holiday").any { it in lower }) paidHoliday = flag
        }

        if (payType == null && basePay == null && otRate == null && paidLeave == null &&
            paidWeeklyOff == null && paidHoliday == null && halfDayPct == null && cycleDay == null
        ) {
            return null
        }

        return AiSelfAttendanceCommand(
            operation = "UPDATE_SALARY_RULES",
            salaryPayType = payType,
            salaryBasePay = basePay,
            salaryOtRate = otRate,
            salaryPaidLeave = paidLeave,
            salaryPaidWeeklyOff = paidWeeklyOff,
            salaryPaidHoliday = paidHoliday,
            salaryHalfDayPercent = halfDayPct,
            salaryCycleStartDay = cycleDay
        )
    }

    private fun parseClearAttendanceCommand(
        normalized: String,
        lower: String,
        todayDate: String,
        isScreenOpen: Boolean
    ): AiSelfAttendanceCommand? {
        val hasClearVerb = listOf(
            "মুছে", "ক্লিয়ার", "ক্লিয়ার", "ডিলিট", "হটাও", "রিসেট", "বাদ দাও", "খালি করো",
            "हटाओ", "हटा", "क्लियर", "डिलीट", "रीसेट", "मिटा", "clear", "delete", "remove", "reset"
        ).any { it in lower }
        if (!hasClearVerb) return null

        val mentionsExpense = listOf("খরচ", "টাকা", "বাজেট", "ক্যাটাগরি", "खर्च", "रुपये", "बजट", "expense", "budget").any { it in lower }
        if (mentionsExpense) return null

        val mentionsAttendance = listOf(
            "অ্যাটেনডেন্স", "এটেনডেন্স", "হাজিরা", "প্রেজেন্ট", "অ্যাবসেন্ট", "হাফ ডে", "শিফট", "ওটি", "ওভারটাইম", "ছুটি", "লিভ", "হলিডে", "উইকলি অফ",
            "अटेंडेंस", "हाजिरी", "प्रेजेंट", "एब्सेंट", "शिफ्ट", "ओटी", "छुट्टी",
            "attendance", "present", "absent", "shift", "half day", "leave", "holiday", "weekly off"
        ).any { it in lower }

        if (!mentionsAttendance && !isScreenOpen) return null

        // Clear all
        if (listOf("সব অ্যাটেনডেন্স", "সব হাজিরা", "পুরো অ্যাটেনডেন্স", "অ্যাটেনডেন্স রিসেট", "সব মুছে", "सारी अटेंडेंस", "सब हटा", "clear all", "reset all").any { it in lower } &&
            listOf("এই মাস", "মাসের", "इस महीने", "this month").none { it in lower }) {
            return AiSelfAttendanceCommand(operation = "CLEAR_ALL")
        }

        // Clear month
        if (listOf("এই মাস", "এই মাসের", "পুরো মাস", "মাস ক্লিয়ার", "মাস ক্লিয়ার", "इस महीने", "पूरा महीना", "this month", "clear month").any { it in lower }) {
            val monthPrefix = resolveYearMonthPrefix(normalized, lower, todayDate)
            return AiSelfAttendanceCommand(
                operation = "CLEAR_MONTH",
                yearMonthPrefix = monthPrefix
            )
        }

        // Clear specific day(s)
        val dates = resolveDates(normalized, lower, todayDate)
        return AiSelfAttendanceCommand(
            operation = "CLEAR_DAY",
            dates = dates.ifEmpty { listOf(todayDate) }
        )
    }

    private fun handleAttendanceQueries(
        normalized: String,
        lower: String,
        todayDate: String,
        sym: String,
        ctx: SelfAttendanceAiContext,
        isHi: Boolean
    ): AiFriendResponse? {
        val isQuestion = listOf(
            "কত", "কয়দিন", "কয়দিন", "কয়টা", "কয়টা", "কী", "কি", "কেমন", "বলো", "বল", "দেখাও", "হিসাব", "রিপোর্ট", "বাকি", "পার্সেন্ট", "শতাংশ", "খুঁজো", "পাবো", "হলো", "হয়েছে", "হয়েছে",
            "कितना", "कितने", "कितनी", "क्या", "कैसा", "बताओ", "दिखाओ", "हिसाब", "रिपोर्ट", "बची", "बचा", "प्रतिशत", "परसेंट", "मिलेगी", "हुई",
            "how many", "how much", "what", "show", "report", "summary", "percent", "%", "calculate", "balance", "?"
        ).any { it in lower }
        if (!isQuestion) return null

        // A. Salary calculation query
        val asksSalary = listOf(
            "স্যালারি", "সেলারি", "বেতন", "মজুরি", "আয়", "আয়", "কত টাকা পাবো", "কত পাবো",
            "सैलरी", "वेतन", "तनख्वाह", "कमाई", "salary", "earnings", "net pay"
        ).any { it in lower }
        val asksAdvanceOnly = listOf("অ্যাডভান্স", "এডভান্স", "বোনাস", "ডিডাকশন", "एडवांस", "बोनस", "advance", "bonus", "deduction").any { it in lower }
        if (asksAdvanceOnly && !asksSalary) {
            val monthPrefix = resolveYearMonthPrefix(normalized, lower, todayDate)
            val monthAdj = ctx.adjustments.filter { it.date.startsWith(monthPrefix) }
            val bonus = monthAdj.filter { it.type == "BONUS" }.sumOf { it.amount }
            val adv = monthAdj.filter { it.type == "ADVANCE" }.sumOf { it.amount }
            val ded = monthAdj.filter { it.type == "DEDUCTION" }.sumOf { it.amount }
            val reply = if (isHi) {
                "बॉस, इस महीने एडवांस $sym${fmtNum(adv)}, डिडक्शन $sym${fmtNum(ded)} और बोनस $sym${fmtNum(bonus)} दर्ज है।"
            } else {
                "বস, এই মাসে অ্যাডভান্স $sym${fmtNum(adv)}, ডিডাকশন $sym${fmtNum(ded)} আর বোনাস $sym${fmtNum(bonus)} লেখা আছে।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        if (asksSalary) {
            val monthPrefix = resolveYearMonthPrefix(normalized, lower, todayDate)
            val calc = calculateMonthSalary(monthPrefix, ctx)
            val reply = if (isHi) {
                "बॉस, ${ctx.settings.title} की इस महीने की अनुमानित नेट सैलरी $sym${fmtNum(calc.netSalary)} बन रही है (${calc.present} प्रेजेंट, ${fmtNum(calc.otHours)} घंटे ओटी = $sym${fmtNum(calc.otEarnings)}, बोनस $sym${fmtNum(calc.bonus)}, एडवांस/कटौती $sym${fmtNum(calc.deductions)})।"
            } else {
                "বস, ${ctx.settings.title}-এর এই মাসের আনুমানিক নেট স্যালারি দাঁড়াচ্ছে $sym${fmtNum(calc.netSalary)} (${calc.present} দিন প্রেজেন্ট, ${fmtNum(calc.otHours)} ঘণ্টা ওটি $sym${fmtNum(calc.otEarnings)}, বোনাস $sym${fmtNum(calc.bonus)}, অ্যাডভান্স/কাটা $sym${fmtNum(calc.deductions)})।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "happy", shouldKeepListening = true)
        }

        // B. Leave balance query
        val asksLeaveBalance = listOf(
            "লিভ ব্যালেন্স", "কত ছুটি বাকি", "কয়টা ছুটি বাকি", "কয়টা ছুটি বাকি", "ছুটি বাকি", "লিভ বাকি", "পিএল বাকি", "সিএল বাকি", "এসএল বাকি",
            "लीव बैलेंस", "कितनी छुट्टी बची", "छुट्टी बची", "leave balance", "leaves left"
        ).any { it in lower }
        if (asksLeaveBalance) {
            val usedPl = ctx.days.values.count { it.status == SelfAttendanceStatus.LEAVE && it.leaveType.equals("PL", true) }
            val usedCl = ctx.days.values.count { it.status == SelfAttendanceStatus.LEAVE && it.leaveType.equals("CL", true) }
            val usedSl = ctx.days.values.count { it.status == SelfAttendanceStatus.LEAVE && it.leaveType.equals("SL", true) }
            val usedOl = ctx.days.values.count { it.status == SelfAttendanceStatus.LEAVE && (it.leaveType.equals("OL", true) || it.leaveType.isBlank()) }
            val leftPl = (ctx.quotas.privileged - usedPl).coerceAtLeast(0)
            val leftCl = (ctx.quotas.casual - usedCl).coerceAtLeast(0)
            val leftSl = (ctx.quotas.sick - usedSl).coerceAtLeast(0)
            val leftOl = (ctx.quotas.other - usedOl).coerceAtLeast(0)
            val reply = if (isHi) {
                "बॉस, आपका लीव बैलेंस है — PL $leftPl/${ctx.quotas.privileged}, CL $leftCl/${ctx.quotas.casual}, SL $leftSl/${ctx.quotas.sick} और OL $leftOl/${ctx.quotas.other} बाकी हैं।"
            } else {
                "বস, তোমার লিভ ব্যালেন্স বাকি আছে — PL $leftPl/${ctx.quotas.privileged}, CL $leftCl/${ctx.quotas.casual}, SL $leftSl/${ctx.quotas.sick} আর OL $leftOl/${ctx.quotas.other} দিন।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // C. Attendance notes query
        val asksNotes = listOf("অ্যাটেনডেন্স নোট", "হাজিরার নোট", "কী নোট", "কি নোট", "নোটগুলো", "নোট খুঁজো", "अटेंडेंस नोट", "नोट्स बताओ", "search notes", "attendance notes").any { it in lower } ||
            (ctx.isScreenOpen && listOf("নোট", "नोट", "note").any { it in lower })
        if (asksNotes) {
            val noted = ctx.days.values.filter { it.note.isNotBlank() }.sortedByDescending { it.date }
            val reply = if (noted.isEmpty()) {
                if (isHi) "बॉस, सेल्फ अटेंडेंस में अभी कोई नोट सेव नहीं है।" else "বস, সেল্ফ অ্যাটেনডেন্সে এখনো কোনো নোট লেখা নেই।"
            } else {
                val preview = noted.take(4).joinToString("; ") { "${it.date}: ${it.note}" }
                if (isHi) "बॉस, हाल के अटेंडेंस नोट्स ये हैं: $preview।" else "বস, সাম্প্রতিক অ্যাটেনডেন্স নোটগুলো হলো: $preview।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // D. Specific day lookup ("গতকাল কী মার্ক ছিল", "আজকের অ্যাটেনডেন্স কী")
        val mentionsSpecificDay = listOf("আজকে", "আজকের", "আজ", "গতকাল", "গতকালের", "কালকে", "তারিখ", "आज", "कल", "तारीख", "today", "yesterday").any { it in lower }
        val mentionsAttendanceTopic = ctx.isScreenOpen || listOf(
            "অ্যাটেনডেন্স", "এটেনডেন্স", "হাজিরা", "প্রেজেন্ট", "অ্যাবসেন্ট", "শিফট", "ওটি", "ওভারটাইম", "হাফ ডে", "ছুটি", "লিভ", "ডিউটি",
            "अटेंडेंस", "हाजिरी", "प्रेजेंट", "एब्सेंट", "शिफ्ट", "ओटी", "ड्यूटी", "attendance", "present", "absent", "shift", "overtime"
        ).any { it in lower }
        val asksOverallCount = listOf("কত দিন", "কয়দিন", "কয়দিন", "মোট", "পার্সেন্ট", "শতাংশ", "রিপোর্ট", "টার্গেট", "कितने दिन", "कुल", "प्रतिशत", "परसेंट", "रिपोर्ट", "percent", "%", "total", "month", "মাসে", "মাসের", "महीने").any { it in lower }

        if (mentionsAttendanceTopic && mentionsSpecificDay && !asksOverallCount) {
            val targetDate = resolveDates(normalized, lower, todayDate).firstOrNull() ?: todayDate
            val day = ctx.days[targetDate]
            val dateLabel = formatDateLabel(targetDate, todayDate, isHi)
            val reply = if (day == null) {
                if (isHi) "बॉस, $dateLabel को अभी कुछ मार्क नहीं किया गया है।" else "বস, $dateLabel-এ এখনো কিছু মার্ক করা হয়নি।"
            } else {
                val details = buildList {
                    add(statusLabel(day.status, isHi))
                    if (day.otHours > 0.0) add("OT ${fmtNum(day.otHours)}h")
                    if (day.shift.isNotBlank()) add(if (isHi) "शिफ्ट ${day.shift}" else "শিফট ${day.shift}")
                    if (day.workMode.isNotBlank()) add(day.workMode)
                    if (day.inTime.isNotBlank() || day.outTime.isNotBlank()) add("${day.inTime.ifBlank { "--" }}–${day.outTime.ifBlank { "--" }}")
                    if (day.note.isNotBlank()) add(if (isHi) "नोट: ${day.note}" else "নোট: ${day.note}")
                }.joinToString(", ")
                if (isHi) "बॉस, $dateLabel का रिकॉर्ड है: $details।" else "বস, $dateLabel-এর রেকর্ড হলো: $details।"
            }
            return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
        }

        // E. Attendance summary / percentage / OT / shifts / target advice
        if (!mentionsAttendanceTopic) return null
        val isAllTime = listOf("সব মিলিয়ে", "সর্বমোট", "সব মাসের", "পুরো", "कुल मिलाकर", "सभी महीने", "all time", "all months").any { it in lower }
        val monthPrefix = resolveYearMonthPrefix(normalized, lower, todayDate)
        val scopedDays = if (isAllTime) ctx.days.values else ctx.days.filterKeys { it.startsWith(monthPrefix) }.values
        val present = scopedDays.count { it.status == SelfAttendanceStatus.PRESENT }
        val absent = scopedDays.count { it.status == SelfAttendanceStatus.ABSENT }
        val half = scopedDays.count { it.status == SelfAttendanceStatus.HALF_DAY }
        val woff = scopedDays.count { it.status == SelfAttendanceStatus.WEEKLY_OFF }
        val leave = scopedDays.count { it.status == SelfAttendanceStatus.LEAVE }
        val holiday = scopedDays.count { it.status == SelfAttendanceStatus.HOLIDAY }
        val otHours = scopedDays.sumOf { it.otHours }
        val working = present + absent + half
        val effective = present + half * 0.5
        val pct = if (working > 0) (effective / working.toDouble()) * 100.0 else 0.0
        val target = ctx.settings.targetPercent.coerceIn(1, 99)

        val advice = if (working == 0) {
            ""
        } else if (pct >= target) {
            val canMiss = floor((100.0 * effective / target.toDouble()) - working.toDouble()).toInt().coerceAtLeast(0)
            if (isHi) " टारगेट $target% बनाए रखने के लिए आप अभी $canMiss दिन और छुट्टी ले सकते हैं।"
            else " টার্গেট $target% ঠিক রেখে তুমি আরও $canMiss দিন ছুটি নিতে পারবে।"
        } else {
            val need = ceil(((target * working.toDouble()) - (100.0 * effective)) / (100.0 - target)).toInt().coerceAtLeast(1)
            if (isHi) " $target% टारगेट तक पहुँचने के लिए अगले $need दिन लगातार प्रेजेंट रहना होगा।"
            else " $target% টার্গেটে পৌঁছাতে পরের $need দিন একটানা প্রেজেন্ট থাকতে হবে।"
        }

        val scopeBn = if (isAllTime) "সব মিলিয়ে" else "এই মাসে"
        val scopeHi = if (isAllTime) "कुल मिलाकर" else "इस महीने"
        val pctStr = String.format(Locale.US, "%.1f%%", pct)
        val reply = if (isHi) {
            "बॉस, ${ctx.settings.title} में $scopeHi $present दिन प्रेजेंट, $absent दिन एब्सेंट, $half हाफ डे, $woff वीकली ऑफ, $leave लीव, $holiday हॉलिडे और ${fmtNum(otHours)} घंटे ओटी हैं — अटेंडेंस $pctStr है।$advice"
        } else {
            "বস, ${ctx.settings.title}-এ $scopeBn $present দিন প্রেজেন্ট, $absent দিন অ্যাবসেন্ট, $half হাফ ডে, $woff উইকলি অফ, $leave লিভ, $holiday হলিডে আর ${fmtNum(otHours)} ঘণ্টা ওটি আছে — অ্যাটেনডেন্স $pctStr।$advice"
        }
        return AiFriendResponse(replyText = reply, detectedEmotion = "warm", shouldKeepListening = true)
    }

    private fun parseMarkAttendanceCommand(
        raw: String,
        normalized: String,
        lower: String,
        todayDate: String,
        ctx: SelfAttendanceAiContext
    ): AiSelfAttendanceCommand? {
        val status = detectStatus(lower)
        val leaveType = detectLeaveType(lower)
        val otHours = detectOtHours(normalized, lower)
        val shift = detectShift(normalized, lower)
        val workMode = detectWorkMode(lower)
        val (inTime, outTime) = detectInOutTime(normalized, lower)
        val note = detectNote(raw, lower, ctx.isScreenOpen)

        val resolvedStatus = status ?: if (leaveType != null) SelfAttendanceStatus.LEAVE else null

        if (resolvedStatus == null && otHours == null && shift == null &&
            workMode == null && inTime == null && outTime == null && note == null
        ) {
            return null
        }

        // Guard against expense sentences accidentally matching short words like "টাকা" unless attendance keyword is strong
        val hasMoneyWord = listOf("টাকা", "রুপি", "রুপাই", "रुपये", "rupees", "taka", "₹").any { it in lower }
        if (hasMoneyWord && resolvedStatus == null && otHours == null && shift == null && inTime == null && outTime == null) {
            return null
        }

        val dates = resolveDates(normalized, lower, todayDate).ifEmpty { listOf(todayDate) }
        return AiSelfAttendanceCommand(
            operation = "MARK_DAYS",
            dates = dates,
            statusCode = resolvedStatus?.code,
            otHours = otHours,
            shift = shift,
            workMode = workMode,
            inTime = inTime,
            outTime = outTime,
            note = note,
            leaveType = leaveType
        )
    }

    private fun detectStatus(lower: String): SelfAttendanceStatus? {
        return when {
            listOf("হাফ ডে", "হাফডে", "আধা দিন", "অর্ধেক দিন", "हाफ डे", "आधा दिन", "half day", "halfday").any { it in lower } ->
                SelfAttendanceStatus.HALF_DAY
            listOf("উইকলি অফ", "সাপ্তাহিক ছুটি", "উইকলি ছুটির", "वीकली ऑफ", "साप्ताहिक छुट्टी", "weekly off", "week off", "weekoff").any { it in lower } ->
                SelfAttendanceStatus.WEEKLY_OFF
            listOf("হলিডে", "সরকারি ছুটি", "পাবলিক হলিডে", "हॉलिडे", "होलीडे", "सरकारी छुट्टी", "holiday").any { it in lower } ->
                SelfAttendanceStatus.HOLIDAY
            listOf("অ্যাবসেন্ট", "এবসেন্ট", "অনুপস্থিত", "কাজে যাইনি", "ডিউটি করিনি", "অফিস যাইনি", "एब्सेंट", "अनुपस्थित", "काम पर नहीं", "ड्यूटी नहीं", "absent").any { it in lower } ->
                SelfAttendanceStatus.ABSENT
            listOf("লিভ", "সিক লিভ", "ক্যাজুয়াল লিভ", "ক্যাজুয়াল লিভ", "প্রিভিলেজ লিভ", "ছুটি নিয়েছি", "ছুটি নিয়েছি", "ছুটি দাও", "ছুটি মার্ক", "ছুটি করো", "ছুটি লাগাও", "लीव", "छुट्टी", "leave").any { it in lower } ->
                SelfAttendanceStatus.LEAVE
            listOf("প্রেজেন্ট", "উপস্থিত", "হাজিরা", "ডিউটি করেছি", "কাজে গেছি", "অফিস গেছি", "प्रेजेंट", "उपस्थित", "हाजिरी", "ड्यूटी की", "काम किया", "present").any { it in lower } ->
                SelfAttendanceStatus.PRESENT
            else -> null
        }
    }

    private fun detectLeaveType(lower: String): String? {
        return when {
            listOf("প্রিভিলেজ", "পিএল", "পি এল", "प्रिविलेज", "पी एल", "privileged").any { it in lower } ||
                Regex("\\bpl\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "PL"
            listOf("ক্যাজুয়াল", "ক্যাজুয়াল", "সিএল", "সি এল", "कैजुअल", "सी एल", "casual").any { it in lower } ||
                Regex("\\bcl\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "CL"
            listOf("সিক", "মেডিকেল", "এসএল", "এস এল", "सिक", "मेडिकल", "एस एल", "sick", "medical").any { it in lower } ||
                Regex("\\bsl\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "SL"
            listOf("আদার লিভ", "ওএল", "ও এল", "अदर लीव", "ओ एल", "other leave").any { it in lower } ||
                Regex("\\bol\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower) -> "OL"
            else -> null
        }
    }

    private fun detectOtHours(normalized: String, lower: String): Double? {
        val mentionsOt = listOf("ওটি", "ওভারটাইম", "ওভার টাইম", "অতিরিক্ত কাজ", "ओटी", "ओवरटाइम", "overtime").any { it in lower } ||
            Regex("\\bot\\b", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        if (!mentionsOt) return null
        // Don't confuse "ওটি রেট" with OT hours
        if (listOf("রেট", "টাকা", "रेट", "रुपये", "rate").any { it in lower }) return null

        val patterns = listOf(
            Regex("(\\d+(?:\\.\\d+)?)\\s*(?:ঘণ্টা|ঘন্টা|ঘন্টা|ঘণ্টা|ঘন্টায়|घंटे|घंटा|hr|hrs|hour|hours|h)?\\s*(?:ওটি|ওভারটাইম|ওভার\\s*টাইম|ओटी|ओवरटाइम|ot|overtime)", RegexOption.IGNORE_CASE),
            Regex("(?:ওটি|ওভারটাইম|ওভার\\s*টাইম|ओटी|ओवरटाइम|ot|overtime)\\s*[:=\\-]?\\s*(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
            Regex("(\\d+(?:\\.\\d+)?)\\s*(?:ঘণ্টা|ঘন্টা|घंटे|घंटा|hr|hrs|hour|hours)", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val v = p.find(normalized)?.groupValues?.get(1)?.toDoubleOrNull()
            if (v != null && v in 0.0..24.0) return v
        }
        // Check Bengali/Hindi spoken half-hour / small numbers for OT
        val spokenMap = mapOf(
            "দেড়" to 1.5, "দেড়" to 1.5, "আড়াই" to 2.5, "আড়াই" to 2.5, "আধা" to 0.5, "অর্ধেক" to 0.5,
            "এক" to 1.0, "দুই" to 2.0, "দু" to 2.0, "তিন" to 3.0, "চার" to 4.0, "পাঁচ" to 5.0, "পাচ" to 5.0,
            "ছয়" to 6.0, "ছয়" to 6.0, "সাত" to 7.0, "আট" to 8.0,
            "एक" to 1.0, "दो" to 2.0, "तीन" to 3.0, "चार" to 4.0, "पांच" to 5.0, "पाँच" to 5.0, "छह" to 6.0, "आठ" to 8.0,
            "डेढ़" to 1.5, "ढाई" to 2.5
        )
        for ((word, hrs) in spokenMap) {
            if (Regex("(?<=^|\\s)${Regex.escape(word)}(?=\\s|$)").containsMatchIn(lower)) {
                return hrs
            }
        }
        return null
    }

    private fun detectShift(normalized: String, lower: String): String? {
        val mentionsShift = listOf("শিফট", "সিফট", "शिफ्ट", "shift").any { it in lower }
        if (!mentionsShift) return null
        return when {
            listOf("মর্নিং", "সকাল", "मॉर्निंग", "सुबह", "morning").any { it in lower } -> "M"
            listOf("আফটারনুন", "দুপুর", "বিকেল", "आफ्टरनून", "दोपहर", "afternoon").any { it in lower } -> "A"
            listOf("নাইট", "রাত", "রাতের", "नाइट", "रात", "night").any { it in lower } -> "N"
            listOf("জেনারেল", "সাধারণ", "জনরেল", "जनरल", "general").any { it in lower } -> "G"
            listOf("বি শিফট", "বি সিফট", "बी शिफ्ट", "b shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*b\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "B"
            listOf("সি শিফট", "সি সিফট", "सी शिफ्ट", "c shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*c\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "C"
            listOf("এ শিফট", "এ সিফট", "ए शिफ्ट", "a shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*a\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "A"
            listOf("জি শিফট", "जी शिफ्ट", "g shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*g\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "G"
            listOf("এম শিফট", "एम शिफ्ट", "m shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*m\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "M"
            listOf("এন শিফট", "एन शिफ्ट", "n shift").any { it in lower } ||
                Regex("(?:শিফট|शिफ्ट|shift)\\s*[:=\\-]?\\s*n\\b", RegexOption.IGNORE_CASE).containsMatchIn(normalized) -> "N"
            else -> null
        }
    }

    private fun detectWorkMode(lower: String): String? {
        return when {
            listOf("ওয়ার্ক ফ্রম হোম", "ওয়ার্ক ফ্রম হোম", "বাড়ি থেকে কাজ", "বাড়ি থেকে কাজ", "হোম অফিস", "वर्क फ्रॉम होम", "घर से काम", "work from home", "wfh").any { it in lower } -> "WFH"
            listOf("ফিল্ড ওয়ার্ক", "ফিল্ড ওয়ার্ক", "ফিল্ড ডিউটি", "ফিল্ড মোড", "फील्ड वर्क", "फील्ड ड्यूटी", "field work", "field").any { it in lower } -> "Field"
            listOf("রিমোট মোড", "রিমোট ওয়ার্ক", "রিমোট ওয়ার্ক", "रिमोट वर्क", "remote").any { it in lower } -> "Remote"
            listOf("সাইট ডিউটি", "সাইট ভিজিট", "প্ল্যান্ট ডিউটি", "साइट ड्यूटी", "प्लांट", "on site", "onsite", "site").any { it in lower } -> "Site"
            listOf("অফিস মোড", "অফিস ওয়ার্ক", "অফিস ওয়ার্ক", "অফিস থেকে", "ऑफिस मोड", "work mode office", "office mode", "in office").any { it in lower } -> "Office"
            else -> null
        }
    }

    private fun detectInOutTime(normalized: String, lower: String): Pair<String?, String?> {
        var inTime: String? = null
        var outTime: String? = null

        val inMatch = Regex(
            "(?:ইন\\s*টাইম|ইন|ঢোকার\\s*সময়|ঢোকার\\s*সময়|इन\\s*टाइम|in\\s*time|in)\\s*[:=\\-]?\\s*(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|টা|বাজে|बजे)?",
            RegexOption.IGNORE_CASE
        ).find(normalized)
        if (inMatch != null) {
            inTime = formatTime24(inMatch.groupValues[1], inMatch.groupValues[2], inMatch.groupValues[3], isOutHint = false, lower = lower)
        }

        val outMatch = Regex(
            "(?:আউট\\s*টাইম|আউট|বেরোনোর\\s*সময়|বেরোনোর\\s*সময়|ছুটির\\s*সময়|आउट\\s*टाइम|out\\s*time|out)\\s*[:=\\-]?\\s*(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|টা|বাজে|बजे)?",
            RegexOption.IGNORE_CASE
        ).find(normalized)
        if (outMatch != null) {
            outTime = formatTime24(outMatch.groupValues[1], outMatch.groupValues[2], outMatch.groupValues[3], isOutHint = true, lower = lower)
        }

        // Pattern like "সকাল 9টা থেকে বিকেল 5টা" or "09:00 to 17:30"
        if (inTime == null && outTime == null && listOf("থেকে", "সে", "से", "to", "টাইম", "সময়", "সময়", "time", "টা", "बजे").any { it in lower }) {
            val rangeMatch = Regex(
                "(\\d{1,2})(?:[:.](\\d{2}))?\\s*(?:am|pm|টা|বাজে|बजे)?\\s*(?:থেকে|से|to|\\-)\\s*(?:বিকেল|সন্ধ্যা|রাত|দুপুর|शाम|रात|दोपहर)?\\s*(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|টা|বাজে|बजे)?",
                RegexOption.IGNORE_CASE
            ).find(normalized)
            if (rangeMatch != null && (listOf("টা", "বাজে", "बजे", ":", "am", "pm", "টাইম", "time").any { it in lower })) {
                inTime = formatTime24(rangeMatch.groupValues[1], rangeMatch.groupValues[2], "", isOutHint = false, lower = lower)
                outTime = formatTime24(rangeMatch.groupValues[3], rangeMatch.groupValues[4], rangeMatch.groupValues[5], isOutHint = true, lower = lower)
            }
        }
        return inTime to outTime
    }

    private fun formatTime24(hStr: String, mStr: String, suffix: String, isOutHint: Boolean, lower: String): String? {
        var h = hStr.toIntOrNull() ?: return null
        val m = mStr.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val suf = suffix.lowercase(Locale.ROOT)
        if (suf == "pm" && h in 1..11) h += 12
        else if (suf == "am" && h == 12) h = 0
        else if (isOutHint && h in 1..11 && listOf("বিকেল", "সন্ধ্যা", "সন্ধে", "রাত", "शाम", "रात", "pm").any { it in lower }) {
            h += 12
        }
        if (h !in 0..23) return null
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun detectNote(raw: String, lower: String, isScreenOpen: Boolean): String? {
        val mentionsNote = listOf(
            "অ্যাটেনডেন্স নোট", "হাজিরা নোট", "নোটে লেখো", "নোট লেখো", "নোট যোগ", "নোট রাখো", "নোট সেভ", "নোট দাও",
            "नोट लिखो", "नोट जोड़ो", "नोट सेव", "add note", "set note", "note:"
        ).any { it in lower } || (isScreenOpen && listOf("নোট", "नोट", "note").any { it in lower })
        if (!mentionsNote) return null

        val afterCue = Regex(
            "(?:নোটে\\s*লেখো|নোট\\s*লেখো|নোট\\s*যোগ\\s*করো|নোট\\s*রাখো|নোট\\s*সেভ\\s*করো|নোট\\s*দাও|নোট|नोट\\s*लिखो|नोट\\s*जोड़ो|नोट|note)\\s*[:=\\-]?\\s*(.+)",
            RegexOption.IGNORE_CASE
        ).find(raw)?.groupValues?.get(1)?.trim()

        val cleaned = (afterCue ?: raw)
            .replace(Regex("(?:করো|কর|দাও|সেভ\\s*করো|লিখে\\s*দাও|जोड़ो|लिखो|सेव\\s*करो)$", RegexOption.IGNORE_CASE), "")
            .trim()
            .trim(':', '-', ',', '।', '"', '\'')
        return cleaned.takeIf { it.length in 2..120 }
    }

    private fun resolveDates(normalized: String, lower: String, todayDate: String): List<String> {
        val baseCal = parseIsoToCal(todayDate)

        // ISO explicit date yyyy-MM-dd
        val isoMatches = Regex("\\b(20\\d{2}-\\d{2}-\\d{2})\\b").findAll(normalized).map { it.groupValues[1] }.toList()
        if (isoMatches.isNotEmpty()) return isoMatches.distinct()

        val year = baseCal.get(Calendar.YEAR)
        val month = resolveMonthIndex(lower) ?: baseCal.get(Calendar.MONTH)
        val maxDay = Calendar.getInstance().apply {
            set(year, month, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Date range: "1 থেকে 5 তারিখ" / "10 to 15" / "1 से 5 तारीख"
        val rangeMatch = Regex(
            "(\\d{1,2})\\s*(?:তারিখ|তারিখে|तारीख)?\\s*(?:থেকে|से|to|\\-)\\s*(\\d{1,2})\\s*(?:তারিখ|তারিখে|तारीख|পর্যন্ত|तक)?",
            RegexOption.IGNORE_CASE
        ).find(normalized)
        if (rangeMatch != null && listOf("তারিখ", "তারিখে", "तारीख", "পর্যন্ত", "तक", "dec", "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov").any { it in lower } &&
            listOf("টা", "বাজে", "बजे", ":", "am", "pm").none { it in lower }
        ) {
            val s = rangeMatch.groupValues[1].toIntOrNull()?.coerceIn(1, maxDay)
            val e = rangeMatch.groupValues[2].toIntOrNull()?.coerceIn(1, maxDay)
            if (s != null && e != null) {
                val start = minOf(s, e)
                val end = maxOf(s, e)
                if (end - start <= 31) {
                    return (start..end).map { d ->
                        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, d)
                    }
                }
            }
        }

        // Single day of month: "14 তারিখ" / "14 tarikh" / "14 dec"
        val dayMatch = Regex("(\\d{1,2})\\s*(?:তারিখ|তারিখে|তারিখের|তরিখ|तारीख|को|tarikh|st|nd|rd|th)", RegexOption.IGNORE_CASE).find(normalized)
        if (dayMatch != null) {
            val d = dayMatch.groupValues[1].toIntOrNull()
            if (d != null && d in 1..maxDay) {
                return listOf(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, d))
            }
        }

        // Relative days
        return when {
            listOf("পরশু", "গত পরশু", "परसों", "day before yesterday").any { it in lower } -> {
                baseCal.add(Calendar.DAY_OF_MONTH, -2)
                listOf(calToIso(baseCal))
            }
            listOf("গতকাল", "কালকে", "গত কাল", "कल", "yesterday", "gotokal").any { it in lower } -> {
                baseCal.add(Calendar.DAY_OF_MONTH, -1)
                listOf(calToIso(baseCal))
            }
            listOf("আগামীকাল", "আগামী কাল", "tomorrow").any { it in lower } -> {
                baseCal.add(Calendar.DAY_OF_MONTH, 1)
                listOf(calToIso(baseCal))
            }
            else -> listOf(todayDate)
        }
    }

    private fun resolveYearMonthPrefix(normalized: String, lower: String, todayDate: String): String {
        val cal = parseIsoToCal(todayDate)
        if (listOf("গত মাস", "আগের মাস", "पिछले महीने", "last month").any { it in lower }) {
            cal.add(Calendar.MONTH, -1)
            return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }
        val explicitMonth = resolveMonthIndex(lower)
        if (explicitMonth != null) {
            val yearMatch = Regex("\\b(20\\d{2})\\b").find(normalized)?.groupValues?.get(1)?.toIntOrNull()
            val y = yearMatch ?: cal.get(Calendar.YEAR)
            return String.format(Locale.US, "%04d-%02d", y, explicitMonth + 1)
        }
        return todayDate.take(7)
    }

    private fun resolveMonthIndex(lower: String): Int? = when {
        listOf("জানুয়ারি", "জানুয়ারি", "जनवरी", "january", "jan").any { it in lower } -> 0
        listOf("ফেব্রুয়ারি", "ফেব্রুয়ারি", "फरवरी", "february", "feb").any { it in lower } -> 1
        listOf("মার্চ", "मार्च", "march", "mar").any { it in lower } -> 2
        listOf("এপ্রিল", "अप्रैल", "april", "apr").any { it in lower } -> 3
        listOf("মে মাস", "मई", "may").any { it in lower } -> 4
        listOf("জুন", "जून", "june", "jun").any { it in lower } -> 5
        listOf("জুলাই", "जुलाई", "july", "jul").any { it in lower } -> 6
        listOf("আগস্ট", "अगस्त", "august", "aug").any { it in lower } -> 7
        listOf("সেপ্টেম্বর", "सितंबर", "september", "sep").any { it in lower } -> 8
        listOf("অক্টোবর", "अक्टूबर", "october", "oct").any { it in lower } -> 9
        listOf("নভেম্বর", "नवंबर", "november", "nov").any { it in lower } -> 10
        listOf("ডিসেম্বর", "दिसंबर", "december", "dec").any { it in lower } -> 11
        else -> null
    }

    private data class SalaryCalcResult(
        val present: Int,
        val otHours: Double,
        val otEarnings: Double,
        val bonus: Double,
        val deductions: Double,
        val netSalary: Double
    )

    private fun calculateMonthSalary(monthPrefix: String, ctx: SelfAttendanceAiContext): SalaryCalcResult {
        val parts = monthPrefix.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val monthZero = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
        val cal = Calendar.getInstance().apply {
            set(year, monthZero.coerceIn(0, 11), 1)
        }
        val totalDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val rules = ctx.salaryRules

        val periodDays = ctx.days.filterKeys { it.startsWith(monthPrefix) }.values
        val present = periodDays.count { it.status == SelfAttendanceStatus.PRESENT }
        val half = periodDays.count { it.status == SelfAttendanceStatus.HALF_DAY }
        val leave = periodDays.count { it.status == SelfAttendanceStatus.LEAVE }
        val woff = periodDays.count { it.status == SelfAttendanceStatus.WEEKLY_OFF }
        val holiday = periodDays.count { it.status == SelfAttendanceStatus.HOLIDAY }
        val otHours = periodDays.sumOf { it.otHours }

        val dailyRate = if (rules.payType == "DAILY") rules.basePay else rules.basePay / totalDaysInMonth.toDouble()
        val paidUnits = present.toDouble() +
            half * (rules.halfDayPercent / 100.0) +
            (if (rules.paidLeave) leave.toDouble() else 0.0) +
            (if (rules.paidWeeklyOff) woff.toDouble() else 0.0) +
            (if (rules.paidHoliday) holiday.toDouble() else 0.0)

        val baseEarnings = paidUnits * dailyRate
        val otEarnings = otHours * rules.otHourlyRate
        val periodAdj = ctx.adjustments.filter { it.date.startsWith(monthPrefix) }
        val bonus = periodAdj.filter { it.type == "BONUS" }.sumOf { it.amount }
        val deductions = periodAdj.filter { it.type != "BONUS" }.sumOf { it.amount }
        val net = (baseEarnings + otEarnings + bonus - deductions).coerceAtLeast(0.0)

        return SalaryCalcResult(
            present = present,
            otHours = otHours,
            otEarnings = otEarnings,
            bonus = bonus,
            deductions = deductions,
            netSalary = net
        )
    }

    private fun buildMarkConfirmationReply(
        cmd: AiSelfAttendanceCommand,
        todayDate: String,
        isHi: Boolean
    ): String {
        val dateText = if (cmd.dates.size > 1) {
            if (isHi) "${cmd.dates.first()} से ${cmd.dates.last()} (${cmd.dates.size} दिन)"
            else "${cmd.dates.first()} থেকে ${cmd.dates.last()} (${cmd.dates.size} দিন)"
        } else {
            formatDateLabel(cmd.dates.firstOrNull() ?: todayDate, todayDate, isHi)
        }
        val details = buildList {
            cmd.statusCode?.let { code ->
                SelfAttendanceStatus.fromCode(code)?.let { st ->
                    val lbl = statusLabel(st, isHi)
                    if (st == SelfAttendanceStatus.LEAVE && !cmd.leaveType.isNullOrBlank()) {
                        add("$lbl (${cmd.leaveType})")
                    } else {
                        add(lbl)
                    }
                }
            }
            cmd.otHours?.let { add(if (isHi) "${fmtNum(it)} घंटे ओटी" else "${fmtNum(it)} ঘণ্টা ওটি") }
            cmd.shift?.let { add(if (isHi) "शिफ्ट $it" else "শিফট $it") }
            cmd.workMode?.let { add(it) }
            if (!cmd.inTime.isNullOrBlank() || !cmd.outTime.isNullOrBlank()) {
                val range = listOfNotNull(
                    cmd.inTime?.let { if (isHi) "इन $it" else "ইন $it" },
                    cmd.outTime?.let { if (isHi) "आउट $it" else "আউট $it" }
                ).joinToString(", ")
                add(range)
            }
            cmd.note?.let { add(if (isHi) "नोट सेव" else "নোট সেভ") }
        }.joinToString(", ")

        return if (isHi) {
            "हो गया बॉस! $dateText के लिए सेल्फ अटेंडेंस अपडेट कर दिया है — $details।"
        } else {
            "হয়ে গেছে বস! $dateText-এর সেল্ফ অ্যাটেনডেন্স আপডেট করে দিয়েছি — $details।"
        }
    }

    private fun statusLabel(status: SelfAttendanceStatus, isHi: Boolean): String = when (status) {
        SelfAttendanceStatus.PRESENT -> if (isHi) "प्रेजेंट" else "প্রেজেন্ট"
        SelfAttendanceStatus.ABSENT -> if (isHi) "एब्सेंट" else "অ্যাবসেন্ট"
        SelfAttendanceStatus.HALF_DAY -> if (isHi) "हाफ डे" else "হাফ ডে"
        SelfAttendanceStatus.WEEKLY_OFF -> if (isHi) "वीकली ऑफ" else "উইকলি অফ"
        SelfAttendanceStatus.LEAVE -> if (isHi) "लीव" else "লিভ"
        SelfAttendanceStatus.HOLIDAY -> if (isHi) "हॉलिडे" else "হলিডে"
    }

    private fun adjustmentLabelBn(type: String): String = when (type.uppercase(Locale.US)) {
        "BONUS" -> "বোনাস"
        "DEDUCTION" -> "ডিডাকশন"
        else -> "অ্যাডভান্স"
    }

    private fun adjustmentLabelHi(type: String): String = when (type.uppercase(Locale.US)) {
        "BONUS" -> "बोनस"
        "DEDUCTION" -> "डिडक्शन"
        else -> "एडवांस"
    }

    private fun formatDateLabel(isoDate: String, todayDate: String, isHi: Boolean): String {
        if (isoDate == todayDate) return if (isHi) "आज" else "আজ"
        val yCal = parseIsoToCal(todayDate).apply { add(Calendar.DAY_OF_MONTH, -1) }
        if (isoDate == calToIso(yCal)) return if (isHi) "कल" else "গতকাল"
        return isoDate
    }

    private fun parseIsoToCal(iso: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso)
            if (d != null) cal.time = d
        } catch (_: Exception) {
        }
        return cal
    }

    private fun calToIso(cal: Calendar): String =
        String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    private fun extractNumber(text: String): Double? =
        Regex("(\\d+(?:\\.\\d+)?)").find(text)?.groupValues?.get(1)?.toDoubleOrNull()

    private fun extractAmount(text: String): Double? {
        val direct = Regex("(\\d+(?:,\\d{2,3})*(?:\\.\\d+)?)").findAll(text)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .maxOrNull()
        if (direct != null && direct > 0.0) return direct
        // Fallback for Bengali/Hindi spoken thousands/hundreds
        val lower = text.lowercase(Locale.ROOT)
        val thousandWord = Regex("(\\d+(?:\\.\\d+)?)\\s*(?:হাজার|हजार|हज़ार|k|thousand)", RegexOption.IGNORE_CASE)
            .find(lower)?.groupValues?.get(1)?.toDoubleOrNull()
        if (thousandWord != null) return thousandWord * 1000.0
        return null
    }

    private fun fmtNum(v: Double): String {
        return if (v == v.toLong().toDouble()) v.toLong().toString()
        else String.format(Locale.US, "%.1f", v)
    }
}
