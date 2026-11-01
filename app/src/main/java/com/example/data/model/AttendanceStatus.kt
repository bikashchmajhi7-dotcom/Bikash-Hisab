package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class AttendanceStatus(
    val displayName: String,
    val shortCode: String,
    val colorHex: Long,
    val isWorkDay: Boolean,
    val isEligiblePresent: Float // 1.0 for full, 0.5 for half, 0.0 for absent
) {
    PRESENT("Present", "P", 0xFF10B981, true, 1.0f),
    ABSENT("Absent", "A", 0xFFEF4444, true, 0.0f),
    HALF_DAY("Half Day", "HD", 0xFFF59E0B, true, 0.5f),
    PAID_LEAVE("Paid Leave", "PL", 0xFF3B82F6, true, 1.0f),
    UNPAID_LEAVE("Unpaid Leave", "UL", 0xFFEA580C, true, 0.0f),
    SICK_LEAVE("Sick Leave", "SL", 0xFFEC4899, true, 1.0f),
    EMERGENCY_LEAVE("Emergency Leave", "EL", 0xFFA855F7, true, 1.0f),
    VACATION_LEAVE("Vacation Leave", "VL", 0xFF14B8A6, true, 1.0f),
    HOLIDAY("Holiday", "H", 0xFF8B5CF6, false, 0.0f),
    WEEKLY_OFF("Weekly Off", "WO", 0xFF64748B, false, 0.0f),
    WORK_FROM_HOME("Work From Home", "WFH", 0xFF06B6D4, true, 1.0f),
    BUSINESS_TRIP("Business Trip", "BT", 0xFF0284C7, true, 1.0f);

    val composeColor: Color
        get() = Color(colorHex)

    companion object {
        fun fromName(name: String?): AttendanceStatus {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PRESENT
        }
    }
}
