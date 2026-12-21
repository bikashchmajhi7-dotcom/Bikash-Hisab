package com.example.util

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object AppFormatters {
    private const val MAX_CACHE_ENTRIES = 512

    private val decimalFormatTl = ThreadLocal.withInitial { DecimalFormat("#,##0.00") }
    private val integerFormatTl = ThreadLocal.withInitial { DecimalFormat("#,##0") }
    private val isoDateFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val timeFormatTl = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.US) }
    private val displayDateFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy", Locale.US)
    }
    private val displayDateShortFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM", Locale.US)
    }
    private val time12hFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm a", Locale.US)
    }
    private val monthYearFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.US)
    }
    private val monthShortFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("MMM", Locale.US)
    }
    private val weekdayShortFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("EEE", Locale.US)
    }
    private val dateTimeMillisFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.US)
    }

    private val dateDisplayCache = ConcurrentHashMap<String, String>(128)
    private val dateShortCache = ConcurrentHashMap<String, String>(128)
    private val time12hCache = ConcurrentHashMap<String, String>(128)
    private val dateTimeCache = ConcurrentHashMap<String, String>(256)
    private val colorHexCache = ConcurrentHashMap<String, Color>(64)
    private val intAmountCache = ConcurrentHashMap<Double, String>(256)
    private val decAmountCache = ConcurrentHashMap<Double, String>(256)

    private val rupeeIntDisplayCache = ConcurrentHashMap<Double, String>(256)
    private val inrIntDisplayCache = ConcurrentHashMap<Double, String>(256)

    private val MONTH_SHORT_NAMES = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val MONTH_FULL_NAMES = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val WEEKDAY_SHORT_NAMES = arrayOf(
        "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    )
    private val SAKAMOTO_OFFSETS = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)

    @Volatile
    private var cachedDayStartMs: Long = 0L

    @Volatile
    private var cachedDayEndMs: Long = 0L

    @Volatile
    private var cachedTodayDateStr: String = ""

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month1Based: Int): Int = when (month1Based) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    /** Returns 0 = Sunday .. 6 = Saturday using Tomohiko Sakamoto's algorithm (zero allocation). */
    fun dayOfWeekSun0(year: Int, month1Based: Int, day: Int): Int {
        val m = month1Based.coerceIn(1, 12)
        val y = if (m < 3) year - 1 else year
        return (y + y / 4 - y / 100 + y / 400 + SAKAMOTO_OFFSETS[m - 1] + day) % 7
    }

    fun formatMonthShortName(month1Based: Int): String =
        MONTH_SHORT_NAMES[(month1Based - 1).coerceIn(0, 11)]

    fun formatMonthFullName(month1Based: Int): String =
        MONTH_FULL_NAMES[(month1Based - 1).coerceIn(0, 11)]

    fun formatWeekdayShortSun0(dowSun0: Int): String =
        WEEKDAY_SHORT_NAMES[dowSun0.coerceIn(0, 6)]

    /**
     * Packs valid YYYY-MM-DD into a single Int `(year shl 9) or (month shl 5) or day`
     * with zero heap allocations, or returns 0 if invalid.
     */
    fun parseIsoYmdPacked(dateStr: String): Int {
        if (dateStr.length != 10 || dateStr[4] != '-' || dateStr[7] != '-') return 0
        val y = parseFourDigits(dateStr, 0)
        val m = parseTwoDigits(dateStr, 5)
        val d = parseTwoDigits(dateStr, 8)
        if (y < 0 || m !in 1..12 || d < 1 || d > daysInMonth(y, m)) return 0
        return (y shl 9) or (m shl 5) or d
    }

    fun packedYear(packed: Int): Int = packed ushr 9
    fun packedMonth(packed: Int): Int = (packed ushr 5) and 0xF
    fun packedDay(packed: Int): Int = packed and 0x1F

    fun formatIsoYmd(year: Int, month1Based: Int, day: Int): String {
        val chars = CharArray(10)
        chars[0] = ('0'.code + ((year / 1000) % 10)).toChar()
        chars[1] = ('0'.code + ((year / 100) % 10)).toChar()
        chars[2] = ('0'.code + ((year / 10) % 10)).toChar()
        chars[3] = ('0'.code + (year % 10)).toChar()
        chars[4] = '-'
        chars[5] = ('0'.code + (month1Based / 10)).toChar()
        chars[6] = ('0'.code + (month1Based % 10)).toChar()
        chars[7] = '-'
        chars[8] = ('0'.code + (day / 10)).toChar()
        chars[9] = ('0'.code + (day % 10)).toChar()
        return String(chars)
    }

    fun isWeekendIsoDate(dateStr: String): Boolean {
        val packed = parseIsoYmdPacked(dateStr)
        if (packed == 0) return false
        val dow = dayOfWeekSun0(packedYear(packed), packedMonth(packed), packedDay(packed))
        return dow == 0 || dow == 6
    }

    fun minusDaysIso(isoDate: String, days: Int): String {
        val packed = parseIsoYmdPacked(isoDate)
        if (packed == 0 || days <= 0) return isoDate
        var y = packedYear(packed)
        var m = packedMonth(packed)
        var d = packedDay(packed) - days
        while (d < 1) {
            m -= 1
            if (m < 1) {
                m = 12
                y -= 1
            }
            d += daysInMonth(y, m)
        }
        return formatIsoYmd(y, m, d)
    }

    private fun parseFourDigits(s: String, start: Int): Int {
        val d0 = s[start] - '0'
        val d1 = s[start + 1] - '0'
        val d2 = s[start + 2] - '0'
        val d3 = s[start + 3] - '0'
        if (d0 !in 0..9 || d1 !in 0..9 || d2 !in 0..9 || d3 !in 0..9) return -1
        return d0 * 1000 + d1 * 100 + d2 * 10 + d3
    }

    private fun parseTwoDigits(s: String, start: Int): Int {
        val d0 = s[start] - '0'
        val d1 = s[start + 1] - '0'
        if (d0 !in 0..9 || d1 !in 0..9) return -1
        return d0 * 10 + d1
    }

    fun formatIsoYmdToDdMmYyyy(isoDate: String): String {
        val packed = parseIsoYmdPacked(isoDate)
        if (packed == 0) return isoDate
        val y = packedYear(packed)
        val m = packedMonth(packed)
        val d = packedDay(packed)
        val chars = CharArray(10)
        chars[0] = ('0'.code + (d / 10)).toChar()
        chars[1] = ('0'.code + (d % 10)).toChar()
        chars[2] = '/'
        chars[3] = ('0'.code + (m / 10)).toChar()
        chars[4] = ('0'.code + (m % 10)).toChar()
        chars[5] = '/'
        chars[6] = ('0'.code + ((y / 1000) % 10)).toChar()
        chars[7] = ('0'.code + ((y / 100) % 10)).toChar()
        chars[8] = ('0'.code + ((y / 10) % 10)).toChar()
        chars[9] = ('0'.code + (y % 10)).toChar()
        return String(chars)
    }

    fun formatDdMmYyyyToIsoYmd(displayDate: String): String {
        if (displayDate.length != 10 || displayDate[2] != '/' || displayDate[5] != '/') return displayDate
        val d = parseTwoDigits(displayDate, 0)
        val m = parseTwoDigits(displayDate, 3)
        val y = parseFourDigits(displayDate, 6)
        if (y < 0 || m !in 1..12 || d < 1 || d > daysInMonth(y, m)) return displayDate
        return formatIsoYmd(y, m, d)
    }

    fun formatAmount(amount: Double, symbol: String = "৳", showDecimals: Boolean = false): String {
        val useDecimals = showDecimals || amount % 1.0 != 0.0
        if (!useDecimals && (symbol == "৳" || symbol == "₹")) {
            val symbolCache = if (symbol == "৳") rupeeIntDisplayCache else inrIntDisplayCache
            symbolCache[amount]?.let { return it }
            val num = intAmountCache[amount] ?: run {
                val res = integerFormatTl.get()!!.format(amount)
                if (intAmountCache.size >= MAX_CACHE_ENTRIES) intAmountCache.clear()
                intAmountCache[amount] = res
                res
            }
            val combined = "$symbol $num"
            if (symbolCache.size >= MAX_CACHE_ENTRIES) symbolCache.clear()
            symbolCache[amount] = combined
            return combined
        }
        val cache = if (useDecimals) decAmountCache else intAmountCache
        val formatted = cache[amount] ?: run {
            val res = if (useDecimals) {
                decimalFormatTl.get()!!.format(amount)
            } else {
                integerFormatTl.get()!!.format(amount)
            }
            if (cache.size >= MAX_CACHE_ENTRIES) cache.clear()
            cache[amount] = res
            res
        }
        return "$symbol $formatted"
    }

    fun formatInteger(amount: Double): String {
        intAmountCache[amount]?.let { return it }
        val res = integerFormatTl.get()!!.format(amount)
        if (intAmountCache.size >= MAX_CACHE_ENTRIES) intAmountCache.clear()
        intAmountCache[amount] = res
        return res
    }

    fun formatDateTimeMillis(millis: Long): String = dateTimeMillisFormatTl.get()!!.format(Date(millis))

    fun getTodayDate(): String {
        val now = System.currentTimeMillis()
        val cached = cachedTodayDateStr
        if (cached.isNotEmpty() && now in cachedDayStartMs until cachedDayEndMs) {
            return cached
        }
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val iso = formatIsoYmd(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val dayEnd = cal.timeInMillis
        cachedDayStartMs = dayStart
        cachedDayEndMs = dayEnd
        cachedTodayDateStr = iso
        return iso
    }

    fun getCurrentTime(): String = timeFormatTl.get()!!.format(Date())

    fun formatDateDisplay(dateStr: String): String {
        if (dateStr.isEmpty()) return dateStr
        dateDisplayCache[dateStr]?.let { return it }
        val packed = parseIsoYmdPacked(dateStr)
        val formatted = if (packed != 0) {
            formatIsoYmdToDdMmYyyy(dateStr)
        } else {
            try {
                val date = isoDateFormatTl.get()!!.parse(dateStr) ?: return dateStr
                displayDateFormatTl.get()!!.format(date)
            } catch (_: Exception) {
                dateStr
            }
        }
        if (dateDisplayCache.size >= MAX_CACHE_ENTRIES) dateDisplayCache.clear()
        dateDisplayCache[dateStr] = formatted
        return formatted
    }

    fun formatDateShort(dateStr: String): String {
        if (dateStr.isEmpty()) return dateStr
        dateShortCache[dateStr]?.let { return it }
        val packed = parseIsoYmdPacked(dateStr)
        val formatted = if (packed != 0) {
            val d = packedDay(packed)
            val m = packedMonth(packed)
            val dayStr = if (d < 10) "0$d" else d.toString()
            val monthStr = if (m < 10) "0$m" else m.toString()
            "$dayStr/$monthStr"
        } else {
            try {
                val date = isoDateFormatTl.get()!!.parse(dateStr) ?: return dateStr
                displayDateShortFormatTl.get()!!.format(date)
            } catch (_: Exception) {
                dateStr
            }
        }
        if (dateShortCache.size >= MAX_CACHE_ENTRIES) dateShortCache.clear()
        dateShortCache[dateStr] = formatted
        return formatted
    }

    fun formatTime12h(time24: String): String {
        if (time24.isEmpty()) return time24
        time12hCache[time24]?.let { return it }
        val formatted = if (time24.length == 5 && time24[2] == ':') {
            val h24 = parseTwoDigits(time24, 0)
            val min = parseTwoDigits(time24, 3)
            if (h24 in 0..23 && min in 0..59) {
                val amPm = if (h24 < 12) "AM" else "PM"
                val h12 = when {
                    h24 == 0 -> 12
                    h24 > 12 -> h24 - 12
                    else -> h24
                }
                val hStr = if (h12 < 10) "0$h12" else h12.toString()
                val mStr = if (min < 10) "0$min" else min.toString()
                "$hStr:$mStr $amPm"
            } else {
                try {
                    val parsed = timeFormatTl.get()!!.parse(time24) ?: return time24
                    time12hFormatTl.get()!!.format(parsed)
                } catch (_: Exception) {
                    time24
                }
            }
        } else {
            try {
                val parsed = timeFormatTl.get()!!.parse(time24) ?: return time24
                time12hFormatTl.get()!!.format(parsed)
            } catch (_: Exception) {
                time24
            }
        }
        if (time12hCache.size >= MAX_CACHE_ENTRIES) time12hCache.clear()
        time12hCache[time24] = formatted
        return formatted
    }

    fun formatExpenseDateTime(dateStr: String, time24: String): String {
        val key = "$dateStr|$time24"
        dateTimeCache[key]?.let { return it }
        val formatted = "${formatDateDisplay(dateStr)}, ${formatTime12h(time24)}"
        if (dateTimeCache.size >= MAX_CACHE_ENTRIES) dateTimeCache.clear()
        dateTimeCache[key] = formatted
        return formatted
    }

    fun formatMonthYear(date: Date): String = monthYearFormatTl.get()!!.format(date)

    fun formatMonthShort(date: Date): String = monthShortFormatTl.get()!!.format(date)

    fun formatWeekdayShort(date: Date): String = weekdayShortFormatTl.get()!!.format(date)

    fun formatIsoDate(date: Date): String = isoDateFormatTl.get()!!.format(date)

    fun parseIsoDateOrNull(dateStr: String): Date? = try {
        isoDateFormatTl.get()!!.parse(dateStr)
    } catch (_: Exception) {
        null
    }

    fun parseColorHexCached(hex: String, fallback: Color = Color(0xFF475569)): Color {
        if (hex.isBlank()) return fallback
        colorHexCache[hex]?.let { return it }
        val parsed = try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
        if (colorHexCache.size >= 128) colorHexCache.clear()
        colorHexCache[hex] = parsed
        return parsed
    }

    fun normalizePaymentMethodKey(method: String): String {
        val trimmed = method.trim()
        val lower = trimmed.lowercase(Locale.US)
        return when {
            lower == "upi" ||
                lower.startsWith("upi") ||
                lower.contains("upi") ||
                lower.contains("bkash") ||
                lower.contains("nagad") -> "UPI"
            lower == "credit" || lower == "credit card" || lower.contains("credit") -> "Credit Card"
            lower == "card" || lower == "debit" || lower == "debit card" || lower.contains("debit") -> "Debit Card"
            lower == "cash" -> "Cash"
            lower == "bank" || lower == "bank transfer" || lower.contains("bank") -> "Bank Transfer"
            else -> trimmed
        }
    }

    // Approximate mid-market exchange rates relative to 1 USD for offline currency conversion
    private val currencyRatesPerUsd = mapOf(
        "USD" to 1.0,
        "INR" to 85.0,
        "BDT" to 121.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "SAR" to 3.75,
        "AED" to 3.67
    )

    fun convertCurrencyAmount(amount: Double, fromCode: String, toCode: String): Double {
        if (amount <= 0.0) return 0.0
        val src = fromCode.trim().uppercase(Locale.US).ifBlank { "INR" }
        val dst = toCode.trim().uppercase(Locale.US).ifBlank { "INR" }
        if (src == dst) return amount
        val srcRate = currencyRatesPerUsd[src] ?: return amount
        val dstRate = currencyRatesPerUsd[dst] ?: return amount
        val raw = (amount / srcRate) * dstRate
        val rounded = kotlin.math.round(raw * 100.0) / 100.0
        return if (rounded == 0.0) 0.01 else rounded
    }

    fun daysBetweenIsoDates(fromIso: String, toIso: String): Int? {
        val fromDate = parseIsoDateOrNull(fromIso) ?: return null
        val toDate = parseIsoDateOrNull(toIso) ?: return null
        val diffMs = toDate.time - fromDate.time
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    fun escapeCsv(text: String): String = text.replace("\"", "\"\"")

    private val periodDayCache = ConcurrentHashMap<String, Int>(64)
    private val dateBoundsCache = ConcurrentHashMap<String, DateRangeBounds>(64)

    fun getPeriodDayCount(mode: String, earliestDateStr: String? = null): Int {
        val todayKey = getTodayDate()
        val cacheKey = "$todayKey|$mode|${earliestDateStr.orEmpty()}"
        periodDayCache[cacheKey]?.let { return it }

        val cal = Calendar.getInstance()
        val count = when (mode) {
            "today", "yesterday" -> 1
            "this_week" -> {
                val first = cal.firstDayOfWeek
                val current = cal.get(Calendar.DAY_OF_WEEK)
                (((current - first + 7) % 7) + 1).coerceIn(1, 7)
            }
            "this_month" -> cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            "last_month" -> {
                val prev = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                prev.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            }
            "this_quarter" -> {
                val month = cal.get(Calendar.MONTH)
                val qStartMonth = (month / 3) * 3
                val qStart = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.MONTH, qStartMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val diffMs = cal.timeInMillis - qStart.timeInMillis
                (TimeUnit.MILLISECONDS.toDays(diffMs).toInt() + 1).coerceAtLeast(1)
            }
            "this_year" -> cal.get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
            else -> {
                val earliest = earliestDateStr?.let { parseIsoDateOrNull(it) }
                if (earliest != null) {
                    val diffMs = cal.timeInMillis - earliest.time
                    (TimeUnit.MILLISECONDS.toDays(diffMs).toInt() + 1).coerceAtLeast(1)
                } else {
                    1
                }
            }
        }
        if (periodDayCache.size >= MAX_CACHE_ENTRIES) periodDayCache.clear()
        periodDayCache[cacheKey] = count
        return count
    }

    @Immutable
    data class DateRangeBounds(
        val startDate: String,
        val endDate: String,
        val label: String
    )

    fun getDateBounds(mode: String, customStart: String = "", customEnd: String = ""): DateRangeBounds {
        if (mode == "custom") {
            val s = if (customStart.isNotEmpty()) customStart else "2000-01-01"
            val e = if (customEnd.isNotEmpty()) customEnd else "2099-12-31"
            return DateRangeBounds(minOf(s, e), maxOf(s, e), "Custom Range")
        }
        val todayKey = getTodayDate()
        val cacheKey = "$todayKey|$mode"
        dateBoundsCache[cacheKey]?.let { return it }

        val fmt = isoDateFormatTl.get()!!
        val cal = Calendar.getInstance()
        val today = fmt.format(cal.time)

        val bounds = when (mode) {
            "today" -> DateRangeBounds(today, today, "Today")
            "yesterday" -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val y = fmt.format(cal.time)
                DateRangeBounds(y, y, "Yesterday")
            }
            "this_week" -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                val start = fmt.format(cal.time)
                cal.add(Calendar.DAY_OF_WEEK, 6)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Week")
            }
            "this_month" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = fmt.format(cal.time)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Month")
            }
            "last_month" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, -1)
                val start = fmt.format(cal.time)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "Last Month")
            }
            "this_quarter" -> {
                val month = cal.get(Calendar.MONTH) // 0-11
                val qStartMonth = (month / 3) * 3
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.MONTH, qStartMonth)
                val start = fmt.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.MONTH, qStartMonth + 2)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Quarter")
            }
            "this_year" -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                val start = fmt.format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.MONTH, 11)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Year")
            }
            else -> DateRangeBounds("2000-01-01", "2099-12-31", "All Time")
        }
        if (dateBoundsCache.size >= 128) dateBoundsCache.clear()
        dateBoundsCache[cacheKey] = bounds
        return bounds
    }

    fun warmUp() {
        getTodayDate()
        getDateBounds("today")
        getDateBounds("this_week")
        getDateBounds("this_month")
        getDateBounds("last_month")
        getDateBounds("this_quarter")
        getDateBounds("this_year")
        getPeriodDayCount("this_month")
    }
}
