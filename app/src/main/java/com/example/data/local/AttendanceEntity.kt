package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.AttendanceStatus

@Entity(
    tableName = "attendance_records",
    indices = [Index(value = ["date"], unique = true)]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // Format: yyyy-MM-dd
    val status: AttendanceStatus,
    val checkInTime: String? = null, // e.g. "09:00 AM"
    val checkOutTime: String? = null, // e.g. "06:00 PM"
    val lateMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val shift: String = "Regular", // "Regular", "Morning", "Evening", "Night"
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
