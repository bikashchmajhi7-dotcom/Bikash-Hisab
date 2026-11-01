package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.LeaveBalanceEntity
import com.example.data.local.LeaveEntity
import com.example.data.local.SalarySettingsEntity
import com.example.data.local.WorkScheduleEntity
import com.example.data.model.AttendanceStatus
import com.example.data.repository.AttendanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthAttendanceStats(
    val year: Int,
    val month: Int, // 0-indexed (0 = Jan, 10 = Nov)
    val totalDaysInMonth: Int,
    val workingDaysCount: Int,
    val presentDaysCount: Float, // Full=1, Half=0.5, WFH=1, BT=1
    val absentDaysCount: Int,
    val halfDaysCount: Int,
    val leavesCount: Float,
    val holidaysCount: Int,
    val weeklyOffsCount: Int,
    val attendancePercentage: Float, // (presentDaysCount / workingDaysCount) * 100
    val totalOvertimeMinutes: Int,
    val totalLateMinutes: Int,
    val lateCount: Int,
    val estimatedEarnings: Double
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val repository = AttendanceRepository(database)

    // Current navigation tab
    private val _currentTab = MutableStateFlow("dashboard")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    // Selected Month & Year for calendar / reports
    private val todayCal = Calendar.getInstance()
    private val _selectedYear = MutableStateFlow(todayCal.get(Calendar.YEAR))
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _selectedMonth = MutableStateFlow(todayCal.get(Calendar.MONTH)) // 0 = Jan
    val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

    // Today's date string
    val todayDateString: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    // UI Dialog States
    private val _showDateDetailSheet = MutableStateFlow(false)
    val showDateDetailSheet: StateFlow<Boolean> = _showDateDetailSheet.asStateFlow()

    private val _selectedDate = MutableStateFlow(todayDateString)
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _showApplyLeaveDialog = MutableStateFlow(false)
    val showApplyLeaveDialog: StateFlow<Boolean> = _showApplyLeaveDialog.asStateFlow()

    private val _showAddHolidayDialog = MutableStateFlow(false)
    val showAddHolidayDialog: StateFlow<Boolean> = _showAddHolidayDialog.asStateFlow()

    private val _showSalaryDialog = MutableStateFlow(false)
    val showSalaryDialog: StateFlow<Boolean> = _showSalaryDialog.asStateFlow()

    private val _showScheduleDialog = MutableStateFlow(false)
    val showScheduleDialog: StateFlow<Boolean> = _showScheduleDialog.asStateFlow()

    // Theme mode: system, dark, light
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Data streams from repository
    val allAttendance: StateFlow<List<AttendanceEntity>> = repository.allAttendance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLeaves: StateFlow<List<LeaveEntity>> = repository.allLeaves
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHolidays: StateFlow<List<HolidayEntity>> = repository.allHolidays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workSchedule: StateFlow<WorkScheduleEntity?> = repository.workSchedule
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val leaveBalances: StateFlow<List<LeaveBalanceEntity>> = repository.leaveBalances
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salarySettings: StateFlow<SalarySettingsEntity?> = repository.salarySettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Today's attendance record
    val todayRecord: StateFlow<AttendanceEntity?> = combine(allAttendance, MutableStateFlow(todayDateString)) { records, today ->
        records.firstOrNull { it.date == today }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Current selected month's attendance records
    val currentMonthRecords: StateFlow<List<AttendanceEntity>> = combine(allAttendance, _selectedYear, _selectedMonth) { records, year, month ->
        val prefix = String.format(Locale.getDefault(), "%04d-%02d", year, month + 1)
        records.filter { it.date.startsWith(prefix) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Month Statistics
    val monthStats: StateFlow<MonthAttendanceStats> = combine(
        currentMonthRecords,
        salarySettings,
        _selectedYear,
        _selectedMonth
    ) { records, salary, year, month ->
        calculateMonthStats(records, salary, year, month)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MonthAttendanceStats(
            year = todayCal.get(Calendar.YEAR),
            month = todayCal.get(Calendar.MONTH),
            totalDaysInMonth = 30,
            workingDaysCount = 22,
            presentDaysCount = 0f,
            absentDaysCount = 0,
            halfDaysCount = 0,
            leavesCount = 0f,
            holidaysCount = 0,
            weeklyOffsCount = 8,
            attendancePercentage = 0f,
            totalOvertimeMinutes = 0,
            totalLateMinutes = 0,
            lateCount = 0,
            estimatedEarnings = 0.0
        )
    )

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
        }
    }

    fun setTab(tab: String) {
        _currentTab.value = tab
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun nextMonth() {
        if (_selectedMonth.value == 11) {
            _selectedMonth.value = 0
            _selectedYear.value += 1
        } else {
            _selectedMonth.value += 1
        }
    }

    fun previousMonth() {
        if (_selectedMonth.value == 0) {
            _selectedMonth.value = 11
            _selectedYear.value -= 1
        } else {
            _selectedMonth.value -= 1
        }
    }

    fun jumpToToday() {
        val now = Calendar.getInstance()
        _selectedYear.value = now.get(Calendar.YEAR)
        _selectedMonth.value = now.get(Calendar.MONTH)
        selectDate(todayDateString)
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        _showDateDetailSheet.value = true
    }

    fun closeDateDetailSheet() {
        _showDateDetailSheet.value = false
    }

    fun quickMarkToday(status: AttendanceStatus) {
        viewModelScope.launch {
            repository.markAttendance(
                date = todayDateString,
                status = status,
                note = "Quick marked as ${status.displayName}"
            )
        }
    }

    fun checkInToday() {
        viewModelScope.launch {
            repository.checkInToday()
        }
    }

    fun checkOutToday() {
        viewModelScope.launch {
            repository.checkOutToday()
        }
    }

    fun saveAttendance(
        date: String,
        status: AttendanceStatus,
        checkIn: String?,
        checkOut: String?,
        lateMin: Int,
        otMin: Int,
        shift: String,
        note: String
    ) {
        viewModelScope.launch {
            repository.markAttendance(
                date = date,
                status = status,
                checkInTime = checkIn,
                checkOutTime = checkOut,
                lateMinutes = lateMin,
                overtimeMinutes = otMin,
                shift = shift,
                note = note
            )
            _showDateDetailSheet.value = false
        }
    }

    fun deleteAttendance(date: String) {
        viewModelScope.launch {
            repository.deleteAttendance(date)
            _showDateDetailSheet.value = false
        }
    }

    fun openApplyLeave() {
        _showApplyLeaveDialog.value = true
    }

    fun closeApplyLeave() {
        _showApplyLeaveDialog.value = false
    }

    fun submitLeave(
        startDate: String,
        endDate: String,
        category: String,
        reason: String,
        isHalfDay: Boolean,
        isPaid: Boolean
    ) {
        viewModelScope.launch {
            repository.applyLeave(startDate, endDate, category, reason, isHalfDay, isPaid)
            _showApplyLeaveDialog.value = false
        }
    }

    fun openAddHoliday() {
        _showAddHolidayDialog.value = true
    }

    fun closeAddHoliday() {
        _showAddHolidayDialog.value = false
    }

    fun submitHoliday(name: String, date: String, type: String) {
        viewModelScope.launch {
            repository.addHoliday(name, date, type)
            _showAddHolidayDialog.value = false
        }
    }

    fun deleteHoliday(holiday: HolidayEntity) {
        viewModelScope.launch {
            repository.deleteHoliday(holiday)
        }
    }

    fun openSalaryDialog() {
        _showSalaryDialog.value = true
    }

    fun closeSalaryDialog() {
        _showSalaryDialog.value = false
    }

    fun updateSalarySettings(settings: SalarySettingsEntity) {
        viewModelScope.launch {
            repository.updateSalarySettings(settings)
            _showSalaryDialog.value = false
        }
    }

    fun openScheduleDialog() {
        _showScheduleDialog.value = true
    }

    fun closeScheduleDialog() {
        _showScheduleDialog.value = false
    }

    fun updateSchedule(schedule: WorkScheduleEntity) {
        viewModelScope.launch {
            repository.updateSchedule(schedule)
            _showScheduleDialog.value = false
        }
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetAllAttendanceData()
        }
    }

    private fun calculateMonthStats(
        records: List<AttendanceEntity>,
        salary: SalarySettingsEntity?,
        year: Int,
        month: Int
    ): MonthAttendanceStats {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        var weeklyOffs = 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Count calendar weekend days
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                weeklyOffs++
            }
        }

        var presentCount = 0f
        var absentCount = 0
        var halfDayCount = 0
        var leavesCount = 0f
        var holidaysCount = 0
        var totalOtMinutes = 0
        var totalLateMinutes = 0
        var lateCount = 0
        var unpaidLeaves = 0f

        val recordedDateMap = records.associateBy { it.date }

        for (day in 1..daysInMonth) {
            val dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day)
            val record = recordedDateMap[dateStr]

            if (record != null) {
                when (record.status) {
                    AttendanceStatus.PRESENT -> presentCount += 1.0f
                    AttendanceStatus.WORK_FROM_HOME -> presentCount += 1.0f
                    AttendanceStatus.BUSINESS_TRIP -> presentCount += 1.0f
                    AttendanceStatus.HALF_DAY -> {
                        presentCount += 0.5f
                        halfDayCount++
                    }
                    AttendanceStatus.ABSENT -> absentCount++
                    AttendanceStatus.PAID_LEAVE,
                    AttendanceStatus.SICK_LEAVE,
                    AttendanceStatus.EMERGENCY_LEAVE,
                    AttendanceStatus.VACATION_LEAVE -> {
                        leavesCount += 1.0f
                        presentCount += 1.0f // Paid leave considered paid eligible day
                    }
                    AttendanceStatus.UNPAID_LEAVE -> {
                        leavesCount += 1.0f
                        unpaidLeaves += 1.0f
                    }
                    AttendanceStatus.HOLIDAY -> holidaysCount++
                    AttendanceStatus.WEEKLY_OFF -> {}
                }

                if (record.lateMinutes > 0) {
                    totalLateMinutes += record.lateMinutes
                    lateCount++
                }
                if (record.overtimeMinutes > 0) {
                    totalOtMinutes += record.overtimeMinutes
                }
            }
        }

        val workingDays = (daysInMonth - weeklyOffs - holidaysCount).coerceAtLeast(1)
        // Strict formula requested: (Eligible Present Days / Total Eligible Working Days) * 100
        val percentage = ((presentCount / workingDays.toFloat()) * 100f).coerceIn(0f, 100f)

        // Estimated Earnings
        val baseSalary = salary?.monthlySalary ?: 48000.0
        val otRate = salary?.overtimeHourlyRate ?: 350.0
        val otHours = totalOtMinutes / 60.0
        val otBonus = otHours * otRate
        val unpaidDeduction = unpaidLeaves * (salary?.unpaidDeductionRate ?: (baseSalary / workingDays))
        val totalEarnings = (baseSalary + otBonus - unpaidDeduction).coerceAtLeast(0.0)

        return MonthAttendanceStats(
            year = year,
            month = month,
            totalDaysInMonth = daysInMonth,
            workingDaysCount = workingDays,
            presentDaysCount = presentCount,
            absentDaysCount = absentCount,
            halfDaysCount = halfDayCount,
            leavesCount = leavesCount,
            holidaysCount = holidaysCount,
            weeklyOffsCount = weeklyOffs,
            attendancePercentage = percentage,
            totalOvertimeMinutes = totalOtMinutes,
            totalLateMinutes = totalLateMinutes,
            lateCount = lateCount,
            estimatedEarnings = totalEarnings
        )
    }
}
