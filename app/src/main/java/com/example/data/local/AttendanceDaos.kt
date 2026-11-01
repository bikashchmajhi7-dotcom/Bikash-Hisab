package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY date DESC")
    fun getAllRecords(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC")
    fun getRecordsBetween(startDate: String, endDate: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE date = :date LIMIT 1")
    suspend fun getRecordByDate(date: String): AttendanceEntity?

    @Query("SELECT * FROM attendance_records WHERE date = :date LIMIT 1")
    fun getRecordByDateFlow(date: String): Flow<AttendanceEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(record: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE date = :date")
    suspend fun deleteByDate(date: String)

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAll()
}

@Dao
interface LeaveDao {
    @Query("SELECT * FROM leave_applications ORDER BY appliedAt DESC")
    fun getAllLeaves(): Flow<List<LeaveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(leave: LeaveEntity): Long

    @Update
    suspend fun update(leave: LeaveEntity)

    @Delete
    suspend fun delete(leave: LeaveEntity)
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY date ASC")
    fun getAllHolidays(): Flow<List<HolidayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(holiday: HolidayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(holidays: List<HolidayEntity>)

    @Delete
    suspend fun delete(holiday: HolidayEntity)
}

@Dao
interface WorkScheduleDao {
    @Query("SELECT * FROM work_schedules WHERE id = 1 LIMIT 1")
    fun getSchedule(): Flow<WorkScheduleEntity?>

    @Query("SELECT * FROM work_schedules WHERE id = 1 LIMIT 1")
    suspend fun getScheduleDirect(): WorkScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(schedule: WorkScheduleEntity)
}

@Dao
interface LeaveBalanceDao {
    @Query("SELECT * FROM leave_balances ORDER BY category ASC")
    fun getAllBalances(): Flow<List<LeaveBalanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(balances: List<LeaveBalanceEntity>)

    @Query("UPDATE leave_balances SET used = used + :days WHERE category = :category")
    suspend fun incrementUsed(category: String, days: Float)
}

@Dao
interface SalarySettingsDao {
    @Query("SELECT * FROM salary_settings WHERE id = 1 LIMIT 1")
    fun getSettings(): Flow<SalarySettingsEntity?>

    @Query("SELECT * FROM salary_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsDirect(): SalarySettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(settings: SalarySettingsEntity)
}
