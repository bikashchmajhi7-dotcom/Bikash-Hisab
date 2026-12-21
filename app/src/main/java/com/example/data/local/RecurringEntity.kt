package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "recurring_expenses")
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val categoryId: String,
    val paymentMethod: String = "Cash",
    val frequency: String = "monthly", // daily, weekly, monthly
    val dayOfMonth: Int? = 1,
    val notes: String? = null,
    val lastRecordedDate: String? = null
)
