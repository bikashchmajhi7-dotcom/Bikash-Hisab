package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY id DESC")
    fun getAllRecurring(): Flow<List<RecurringEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(item: RecurringEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RecurringEntity>)

    @Update
    suspend fun updateRecurring(item: RecurringEntity)

    @Query("UPDATE recurring_expenses SET lastRecordedDate = :date WHERE id = :id")
    suspend fun updateLastRecordedDate(id: Long, date: String)

    @Query("DELETE FROM recurring_expenses WHERE id = :id")
    suspend fun deleteRecurringById(id: Long)

    @Query("DELETE FROM recurring_expenses")
    suspend fun clearAll()
}
