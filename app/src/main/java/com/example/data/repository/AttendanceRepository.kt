package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.HolidayEntity
import com.example.data.local.LeaveBalanceEntity
import com.example.data.local.LeaveEntity
import com.example.data.local.SalarySettingsEntity
import com.example.data.local.WorkScheduleEntity
import com.example.data.model.AttendanceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AttendanceRepository(private val database: AppDatabase) {
    private val attendanceDao = database.attendanceDao()
    private val leaveDao = database.leaveDao()
    private val holidayDao = database.holidayDao()
    private val workScheduleDao = database.workScheduleDao()
    private val leaveBalanceDao = database.leaveBalanceDao()
    private val salarySettingsDao = database.salarySettingsDao()

    val allAttendance: Flow<List<AttendanceEntity>> = attendanceDao.getAllRecords()
    val allLeaves: Flow<List<LeaveEntity>> = leaveDao.getAllLeaves()
    val allHolidays: Flow<List<HolidayEntity>> = holidayDao.getAllHolidays()
    val workSchedule: Flow<WorkScheduleEntity?> = workScheduleDao.getSchedule()
    val leaveBalances: Flow<List<LeaveBalanceEntity>> = leaveBalanceDao.getAllBalances()
    val salarySettings: Flow<SalarySettingsEntity?> = salarySettingsDao.getSettings()

    fun getRecordsBetween(startDate: String, endDate: String): Flow<List<AttendanceEntity>> {
        return attendanceDao.getRecordsBetween(startDate, endDate)
    }

    suspend fun getRecordForDate(date: String): AttendanceEntity? {
        return attendanceDao.getRecordByDate(date)
    }

    fun getRecordForDateFlow(date: String): Flow<AttendanceEntity?> {
        return attendanceDao.getRecordByDateFlow(date)
    }

    suspend fun markAttendance(
        date: String,
        status: AttendanceStatus,
        checkInTime: String? = null,
        checkOutTime: String? = null,
        lateMinutes: Int = 0,
        overtimeMinutes: Int = 0,
        shift: String = "Regular",
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        val existing = attendanceDao.getRecordByDate(date)
        val entity = AttendanceEntity(
            id = existing?.id ?: 0,
            date = date,
            status = status,
            checkInTime = checkInTime ?: existing?.checkInTime,
            checkOutTime = checkOutTime ?: existing?.checkOutTime,
            lateMinutes = lateMinutes,
            overtimeMinutes = overtimeMinutes,
            shift = shift,
            note = note,
            updatedAt = System.currentTimeMillis()
        )
        attendanceDao.insertOrUpdate(entity)
    }

    suspend fun checkInToday() = withContext(Dispatchers.IO) {
        val today = getTodayFormatted()
        val timeNow = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val existing = attendanceDao.getRecordByDate(today)

        val schedule = workScheduleDao.getScheduleDirect() ?: WorkScheduleEntity()
        val lateMin = calculateLateMinutes(timeNow, schedule.expectedCheckIn, schedule.graceLateMinutes)

        val entity = AttendanceEntity(
            id = existing?.id ?: 0,
            date = today,
            status = AttendanceStatus.PRESENT,
            checkInTime = timeNow,
            checkOutTime = existing?.checkOutTime,
            lateMinutes = if (lateMin > 0) lateMin else 0,
            overtimeMinutes = existing?.overtimeMinutes ?: 0,
            shift = existing?.shift ?: "Regular",
            note = existing?.note ?: "",
            updatedAt = System.currentTimeMillis()
        )
        attendanceDao.insertOrUpdate(entity)
    }

    suspend fun checkOutToday() = withContext(Dispatchers.IO) {
        val today = getTodayFormatted()
        val timeNow = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val existing = attendanceDao.getRecordByDate(today)

        val schedule = workScheduleDao.getScheduleDirect() ?: WorkScheduleEntity()
        val otMinutes = calculateOvertimeMinutes(timeNow, schedule.expectedCheckOut)

        val entity = AttendanceEntity(
            id = existing?.id ?: 0,
            date = today,
            status = existing?.status ?: AttendanceStatus.PRESENT,
            checkInTime = existing?.checkInTime ?: "09:00 AM",
            checkOutTime = timeNow,
            lateMinutes = existing?.lateMinutes ?: 0,
            overtimeMinutes = if (otMinutes > 0) otMinutes else (existing?.overtimeMinutes ?: 0),
            shift = existing?.shift ?: "Regular",
            note = existing?.note ?: "",
            updatedAt = System.currentTimeMillis()
        )
        attendanceDao.insertOrUpdate(entity)
    }

    suspend fun applyLeave(
        startDate: String,
        endDate: String,
        category: String,
        reason: String,
        isHalfDay: Boolean,
        isPaid: Boolean
    ) = withContext(Dispatchers.IO) {
        val leave = LeaveEntity(
            startDate = startDate,
            endDate = endDate,
            category = category,
            reason = reason,
            isHalfDay = isHalfDay,
            isPaid = isPaid,
            status = "Approved",
            appliedAt = System.currentTimeMillis()
        )
        leaveDao.insert(leave)

        // Determine status
        val status = when {
            isHalfDay -> AttendanceStatus.HALF_DAY
            !isPaid -> AttendanceStatus.UNPAID_LEAVE
            category.contains("Sick", ignoreCase = true) -> AttendanceStatus.SICK_LEAVE
            category.contains("Casual", ignoreCase = true) -> AttendanceStatus.PAID_LEAVE
            category.contains("Emergency", ignoreCase = true) -> AttendanceStatus.EMERGENCY_LEAVE
            category.contains("Vacation", ignoreCase = true) -> AttendanceStatus.VACATION_LEAVE
            else -> AttendanceStatus.PAID_LEAVE
        }

        // Auto mark dates in attendance table
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val startCal = Calendar.getInstance().apply { time = sdf.parse(startDate) ?: Date() }
        val endCal = Calendar.getInstance().apply { time = sdf.parse(endDate) ?: Date() }

        var countDays = 0f
        while (!startCal.after(endCal)) {
            val dStr = sdf.format(startCal.time)
            val dayOfWeek = startCal.get(Calendar.DAY_OF_WEEK)
            val isWeekend = dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY

            if (!isWeekend) {
                markAttendance(
                    date = dStr,
                    status = status,
                    note = reason
                )
                countDays += if (isHalfDay) 0.5f else 1.0f
            }
            startCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        // Deduct from balance
        leaveBalanceDao.incrementUsed(category, countDays)
    }

    suspend fun addHoliday(name: String, date: String, type: String = "Company Holiday") = withContext(Dispatchers.IO) {
        holidayDao.insert(HolidayEntity(name = name, date = date, type = type))
        markAttendance(
            date = date,
            status = AttendanceStatus.HOLIDAY,
            note = name
        )
    }

    suspend fun deleteHoliday(holiday: HolidayEntity) = withContext(Dispatchers.IO) {
        holidayDao.delete(holiday)
        val record = attendanceDao.getRecordByDate(holiday.date)
        if (record?.status == AttendanceStatus.HOLIDAY) {
            attendanceDao.deleteByDate(holiday.date)
        }
    }

    suspend fun updateSchedule(schedule: WorkScheduleEntity) = withContext(Dispatchers.IO) {
        workScheduleDao.insertOrUpdate(schedule)
    }

    suspend fun updateSalarySettings(settings: SalarySettingsEntity) = withContext(Dispatchers.IO) {
        salarySettingsDao.insertOrUpdate(settings)
    }

    suspend fun deleteAttendance(date: String) = withContext(Dispatchers.IO) {
        attendanceDao.deleteByDate(date)
    }

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        val existingSchedule = workScheduleDao.getScheduleDirect()
        if (existingSchedule == null) {
            workScheduleDao.insertOrUpdate(
                WorkScheduleEntity(
                    id = 1,
                    workDaysCsv = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY",
                    weeklyOffsCsv = "SATURDAY,SUNDAY",
                    expectedCheckIn = "09:00 AM",
                    expectedCheckOut = "06:00 PM",
                    standardDailyHours = 8.0f,
                    graceLateMinutes = 15
                )
            )
        }

        val balances = leaveBalanceDao.getAllBalances().firstOrNull()
        if (balances.isNullOrEmpty()) {
            leaveBalanceDao.insertOrUpdate(
                listOf(
                    LeaveBalanceEntity(category = "Casual Leave", totalAllowed = 12f, used = 2f, pending = 0f),
                    LeaveBalanceEntity(category = "Sick Leave", totalAllowed = 10f, used = 1f, pending = 0f),
                    LeaveBalanceEntity(category = "Earned Leave", totalAllowed = 15f, used = 0f, pending = 0f),
                    LeaveBalanceEntity(category = "Emergency Leave", totalAllowed = 5f, used = 1f, pending = 0f),
                    LeaveBalanceEntity(category = "Unpaid Leave", totalAllowed = 30f, used = 0f, pending = 0f)
                )
            )
        }

        val salary = salarySettingsDao.getSettingsDirect()
        if (salary == null) {
            salarySettingsDao.insertOrUpdate(
                SalarySettingsEntity(
                    id = 1,
                    isEnabled = true,
                    monthlySalary = 48000.0,
                    dailyWage = 1920.0,
                    calculationMode = "MONTHLY",
                    overtimeHourlyRate = 350.0,
                    currencySymbol = "₹",
                    unpaidDeductionRate = 1920.0
                )
            )
        }

        val holidays = holidayDao.getAllHolidays().firstOrNull()
        if (holidays.isNullOrEmpty()) {
            val curYear = Calendar.getInstance().get(Calendar.YEAR)
            val defaultHolidays = listOf(
                HolidayEntity(name = "New Year's Day", date = "$curYear-01-01", type = "Public Holiday"),
                HolidayEntity(name = "Republic Day", date = "$curYear-01-26", type = "National Holiday"),
                HolidayEntity(name = "Holi / Spring Festival", date = "$curYear-03-25", type = "Public Holiday"),
                HolidayEntity(name = "Eid al-Fitr", date = "$curYear-04-11", type = "Public Holiday"),
                HolidayEntity(name = "Labor Day", date = "$curYear-05-01", type = "Public Holiday"),
                HolidayEntity(name = "Independence Day", date = "$curYear-08-15", type = "National Holiday"),
                HolidayEntity(name = "Gandhi Jayanti", date = "$curYear-10-02", type = "National Holiday"),
                HolidayEntity(name = "Diwali Festival", date = "$curYear-11-01", type = "Public Holiday"),
                HolidayEntity(name = "Christmas Day", date = "$curYear-12-25", type = "Public Holiday")
            )
            holidayDao.insertAll(defaultHolidays)
        }

        val allRecords = attendanceDao.getAllRecords().firstOrNull()
        if (allRecords.isNullOrEmpty()) {
            seedSampleAttendanceHistory()
        }
    }

    private suspend fun seedSampleAttendanceHistory() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance()
        val curYear = cal.get(Calendar.YEAR)
        val curMonth = cal.get(Calendar.MONTH)
        val curDay = cal.get(Calendar.DAY_OF_MONTH)

        // Seed current month days up to today + previous month
        val records = mutableListOf<AttendanceEntity>()

        // Seed 45 days backward
        val runner = Calendar.getInstance()
        runner.add(Calendar.DAY_OF_MONTH, -40)

        val todayCal = Calendar.getInstance()

        while (!runner.after(todayCal)) {
            val dateStr = sdf.format(runner.time)
            val dow = runner.get(Calendar.DAY_OF_WEEK)
            val dayNum = runner.get(Calendar.DAY_OF_MONTH)

            val record = when {
                dow == Calendar.SATURDAY || dow == Calendar.SUNDAY -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.WEEKLY_OFF,
                        note = "Weekend Off"
                    )
                }
                dayNum == 1 && runner.get(Calendar.MONTH) == Calendar.NOVEMBER -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.HOLIDAY,
                        note = "Diwali Festival"
                    )
                }
                dayNum % 13 == 0 -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.SICK_LEAVE,
                        note = "Fever and rest"
                    )
                }
                dayNum % 17 == 0 -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.WORK_FROM_HOME,
                        checkInTime = "09:00 AM",
                        checkOutTime = "06:15 PM",
                        note = "Remote sprint coding"
                    )
                }
                dayNum % 9 == 0 -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.HALF_DAY,
                        checkInTime = "09:00 AM",
                        checkOutTime = "01:30 PM",
                        note = "Doctor appointment afternoon"
                    )
                }
                dayNum % 7 == 0 -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.PRESENT,
                        checkInTime = "09:25 AM",
                        checkOutTime = "07:30 PM",
                        lateMinutes = 25,
                        overtimeMinutes = 90,
                        note = "Release overtime"
                    )
                }
                else -> {
                    AttendanceEntity(
                        date = dateStr,
                        status = AttendanceStatus.PRESENT,
                        checkInTime = "08:55 AM",
                        checkOutTime = "06:10 PM",
                        lateMinutes = 0,
                        overtimeMinutes = 0,
                        note = "Regular work day"
                    )
                }
            }
            records.add(record)
            runner.add(Calendar.DAY_OF_MONTH, 1)
        }

        attendanceDao.insertAll(records)
    }

    suspend fun resetAllAttendanceData() = withContext(Dispatchers.IO) {
        attendanceDao.deleteAll()
        seedSampleAttendanceHistory()
    }

    private fun getTodayFormatted(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun calculateLateMinutes(actualCheckIn: String, expectedCheckIn: String, gracePeriod: Int): Int {
        return try {
            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val actual = sdf.parse(actualCheckIn) ?: return 0
            val expected = sdf.parse(expectedCheckIn) ?: return 0
            val diffMs = actual.time - expected.time
            val diffMins = (diffMs / (1000 * 60)).toInt()
            if (diffMins > gracePeriod) diffMins else 0
        } catch (_: Exception) {
            0
        }
    }

    private fun calculateOvertimeMinutes(actualCheckOut: String, expectedCheckOut: String): Int {
        return try {
            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val actual = sdf.parse(actualCheckOut) ?: return 0
            val expected = sdf.parse(expectedCheckOut) ?: return 0
            val diffMs = actual.time - expected.time
            val diffMins = (diffMs / (1000 * 60)).toInt()
            if (diffMins > 30) diffMins else 0
        } catch (_: Exception) {
            0
        }
    }
}
