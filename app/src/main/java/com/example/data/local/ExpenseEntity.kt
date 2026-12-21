package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["expenseDate", "expenseTime", "id"], name = "idx_expenses_date_time_id"),
        Index(value = ["categoryId"], name = "idx_expenses_cat_id")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val currency: String = "BDT",
    val categoryId: String,
    val subcategoryId: String? = null,
    val description: String,
    val expenseDate: String, // YYYY-MM-DD
    val expenseTime: String = "12:00", // HH:mm
    val paymentMethod: String = "Cash", // Cash, bKash/UPI, Debit Card, Credit Card, Bank Transfer, Other
    val notes: String? = null,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
