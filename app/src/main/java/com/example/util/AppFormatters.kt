package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object AppFormatters {
    private val decimalFormatTl = ThreadLocal.withInitial { DecimalFormat("#,##0.00") }
    private val integerFormatTl = ThreadLocal.withInitial { DecimalFormat("#,##0") }
    private val isoDateFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val timeFormatTl = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", Locale.US) }

    fun formatAmount(amount: Double, symbol: String = "৳", showDecimals: Boolean = false): String {
        val formatted = if (showDecimals || amount % 1.0 != 0.0) {
            decimalFormatTl.get()!!.format(amount)
        } else {
            integerFormatTl.get()!!.format(amount)
        }
        return "$symbol $formatted"
    }

    fun getTodayDate(): String = isoDateFormatTl.get()!!.format(Date())

    fun getCurrentTime(): String = timeFormatTl.get()!!.format(Date())

    fun formatDateDisplay(dateStr: String): String {
        return try {
            val date = isoDateFormatTl.get()!!.parse(dateStr) ?: return dateStr
            val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            displayFormat.format(date)
        } catch (_: Exception) {
            dateStr
        }
    }

    fun normalizePaymentMethodKey(method: String): String {
        val trimmed = method.trim()
        return when {
            trimmed.equals("UPI", ignoreCase = true) ||
                trimmed.startsWith("UPI", ignoreCase = true) ||
                trimmed.contains("UPI", ignoreCase = true) ||
                trimmed.contains("bKash", ignoreCase = true) ||
                trimmed.contains("Nagad", ignoreCase = true) -> "UPI"
            else -> trimmed
        }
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

    fun getPeriodDayCount(mode: String, earliestDateStr: String? = null): Int {
        val cal = Calendar.getInstance()
        return when (mode) {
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
                    set(Calendar.MONTH, qStartMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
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
                val earliest = earliestDateStr?.let {
                    try {
                        isoDateFormatTl.get()!!.parse(it)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (earliest != null) {
                    val diffMs = cal.timeInMillis - earliest.time
                    (TimeUnit.MILLISECONDS.toDays(diffMs).toInt() + 1).coerceAtLeast(1)
                } else {
                    1
                }
            }
        }
    }

    data class DateRangeBounds(
        val startDate: String,
        val endDate: String,
        val label: String
    )

    fun getDateBounds(mode: String, customStart: String = "", customEnd: String = ""): DateRangeBounds {
        val fmt = isoDateFormatTl.get()!!
        val cal = Calendar.getInstance()
        val today = fmt.format(cal.time)

        return when (mode) {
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
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = fmt.format(cal.time)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "Last Month")
            }
            "this_quarter" -> {
                val month = cal.get(Calendar.MONTH) // 0-11
                val qStartMonth = (month / 3) * 3
                cal.set(Calendar.MONTH, qStartMonth)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = fmt.format(cal.time)
                cal.set(Calendar.MONTH, qStartMonth + 2)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Quarter")
            }
            "this_year" -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                val start = fmt.format(cal.time)
                cal.set(Calendar.MONTH, 11)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                val end = fmt.format(cal.time)
                DateRangeBounds(start, end, "This Year")
            }
            "custom" -> {
                val s = if (customStart.isNotEmpty()) customStart else "2000-01-01"
                val e = if (customEnd.isNotEmpty()) customEnd else "2099-12-31"
                DateRangeBounds(minOf(s, e), maxOf(s, e), "Custom Range")
            }
            else -> DateRangeBounds("2000-01-01", "2099-12-31", "All Time")
        }
    }
}
