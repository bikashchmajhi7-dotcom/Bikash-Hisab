package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["budgetType", "categoryId"], name = "idx_budgets_type_cat")
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val budgetType: String, // "monthly" or "category"
    val categoryId: String? = null,
    val amount: Double,
    val periodStart: String, // YYYY-MM-DD
    val periodEnd: String,   // YYYY-MM-DD
    val warningThreshold: Int = 85,
    val upiAmount: Double = 0.0,
    val cashAmount: Double = 0.0
)
