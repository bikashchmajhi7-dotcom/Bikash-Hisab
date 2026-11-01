package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leave_applications")
data class LeaveEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startDate: String, // yyyy-MM-dd
    val endDate: String,   // yyyy-MM-dd
    val category: String,  // Casual Leave, Sick Leave, Earned Leave, Emergency Leave, Unpaid Leave
    val reason: String,
    val isHalfDay: Boolean = false,
    val isPaid: Boolean = true,
    val status: String = "Approved", // Approved, Pending, Rejected
    val appliedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // yyyy-MM-dd
    val name: String,
    val type: String = "Public Holiday", // Public Holiday, Company Holiday, Optional
    val isRecurring: Boolean = false
)

@Entity(tableName = "work_schedules")
data class WorkScheduleEntity(
    @PrimaryKey
    val id: Int = 1,
    val workDaysCsv: String = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY",
    val weeklyOffsCsv: String = "SATURDAY,SUNDAY",
    val expectedCheckIn: String = "09:00 AM",
    val expectedCheckOut: String = "06:00 PM",
    val standardDailyHours: Float = 8.0f,
    val graceLateMinutes: Int = 15
)

@Entity(tableName = "leave_balances")
data class LeaveBalanceEntity(
    @PrimaryKey
    val category: String,
    val totalAllowed: Float,
    val used: Float = 0f,
    val pending: Float = 0f
)

@Entity(tableName = "salary_settings")
data class SalarySettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val isEnabled: Boolean = true,
    val monthlySalary: Double = 45000.0,
    val dailyWage: Double = 1800.0,
    val calculationMode: String = "MONTHLY", // "MONTHLY" or "DAILY_WAGE"
    val overtimeHourlyRate: Double = 300.0,
    val currencySymbol: String = "₹",
    val unpaidDeductionRate: Double = 1800.0
)
