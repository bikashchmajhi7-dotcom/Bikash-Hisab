package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.AttendanceStatus

class AttendanceTypeConverters {
    @TypeConverter
    fun fromAttendanceStatus(value: AttendanceStatus?): String {
        return value?.name ?: AttendanceStatus.PRESENT.name
    }

    @TypeConverter
    fun toAttendanceStatus(value: String?): AttendanceStatus {
        return AttendanceStatus.fromName(value)
    }
}

@Database(
    entities = [
        AttendanceEntity::class,
        LeaveEntity::class,
        HolidayEntity::class,
        WorkScheduleEntity::class,
        LeaveBalanceEntity::class,
        SalarySettingsEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(AttendanceTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
    abstract fun leaveDao(): LeaveDao
    abstract fun holidayDao(): HolidayDao
    abstract fun workScheduleDao(): WorkScheduleDao
    abstract fun leaveBalanceDao(): LeaveBalanceDao
    abstract fun salarySettingsDao(): SalarySettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "attendance_planner_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
