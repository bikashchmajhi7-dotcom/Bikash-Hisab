package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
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
