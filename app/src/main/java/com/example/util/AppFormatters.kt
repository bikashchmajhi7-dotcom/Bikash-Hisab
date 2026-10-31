package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object AppFormatters {
    private val decimalFormat = DecimalFormat("#,##0.00")
    private val integerFormat = DecimalFormat("#,##0")
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    fun formatAmount(amount: Double, symbol: String = "৳", showDecimals: Boolean = false): String {
        val formatted = if (showDecimals || amount % 1.0 != 0.0) {
            decimalFormat.format(amount)
        } else {
            integerFormat.format(amount)
        }
        return "$symbol $formatted"
    }

    fun getTodayDate(): String = isoDateFormat.format(Date())

    fun getCurrentTime(): String = timeFormat.format(Date())

    fun formatDateDisplay(dateStr: String): String {
        return try {
            val date = isoDateFormat.parse(dateStr) ?: return dateStr
            val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            displayFormat.format(date)
        } catch (_: Exception) {
            dateStr
        }
    }

    data class DateRangeBounds(
        val startDate: String,
        val endDate: String,
        val label: String
    )

    fun getDateBounds(mode: String, customStart: String = "", customEnd: String = ""): DateRangeBounds {
        val cal = Calendar.getInstance()
        val today = isoDateFormat.format(cal.time)

        return when (mode) {
            "today" -> DateRangeBounds(today, today, "Today")
            "yesterday" -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val y = isoDateFormat.format(cal.time)
                DateRangeBounds(y, y, "Yesterday")
            }
            "this_week" -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                val start = isoDateFormat.format(cal.time)
                cal.add(Calendar.DAY_OF_WEEK, 6)
                val end = isoDateFormat.format(cal.time)
                DateRangeBounds(start, end, "This Week")
            }
            "this_month" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = isoDateFormat.format(cal.time)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = isoDateFormat.format(cal.time)
                DateRangeBounds(start, end, "This Month")
            }
            "last_month" -> {
                cal.add(Calendar.MONTH, -1)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = isoDateFormat.format(cal.time)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = isoDateFormat.format(cal.time)
                DateRangeBounds(start, end, "Last Month")
            }
            "this_quarter" -> {
                val month = cal.get(Calendar.MONTH) // 0-11
                val qStartMonth = (month / 3) * 3
                cal.set(Calendar.MONTH, qStartMonth)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = isoDateFormat.format(cal.time)
                cal.set(Calendar.MONTH, qStartMonth + 2)
                val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, lastDay)
                val end = isoDateFormat.format(cal.time)
                DateRangeBounds(start, end, "This Quarter")
            }
            "this_year" -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                val start = isoDateFormat.format(cal.time)
                cal.set(Calendar.MONTH, 11)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                val end = isoDateFormat.format(cal.time)
                DateRangeBounds(start, end, "This Year")
            }
            "custom" -> {
                DateRangeBounds(
                    if (customStart.isNotEmpty()) customStart else "2000-01-01",
                    if (customEnd.isNotEmpty()) customEnd else "2099-12-31",
                    "Custom Range"
                )
            }
            else -> DateRangeBounds("2000-01-01", "2099-12-31", "All Time")
        }
    }
}
