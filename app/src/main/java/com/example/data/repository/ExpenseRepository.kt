package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryDefaults
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.RecurringEntity
import com.example.util.AppFormatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

class ExpenseRepository(private val database: AppDatabase) {
    private val expenseDao = database.expenseDao()
    private val categoryDao = database.categoryDao()
    private val budgetDao = database.budgetDao()
    private val recurringDao = database.recurringDao()
    private val notificationDao = database.notificationDao()

    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses().distinctUntilChanged()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories().distinctUntilChanged()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.getAllBudgets().distinctUntilChanged()
    val allRecurring: Flow<List<RecurringEntity>> = recurringDao.getAllRecurring().distinctUntilChanged()
    val allNotifications: Flow<List<NotificationEntity>> = notificationDao.getAllNotifications().distinctUntilChanged()
    val unreadNotificationCount: Flow<Int> = notificationDao.getUnreadCount().distinctUntilChanged()

    suspend fun insertExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.updateExpense(expense)

    suspend fun deleteExpenseById(id: Long) = expenseDao.deleteExpenseById(id)

    suspend fun insertCategory(category: CategoryEntity) = categoryDao.insertCategory(category)

    suspend fun updateCategory(category: CategoryEntity) = categoryDao.updateCategory(category)

    suspend fun setCategoryArchived(id: String, archived: Boolean) = categoryDao.setArchived(id, archived)

    suspend fun deleteCategory(id: String, replacementId: String = "cat_other") {
        database.withTransaction {
            expenseDao.reassignCategory(id, replacementId)
            categoryDao.deleteCategoryById(id)
        }
    }

    suspend fun insertBudget(budget: BudgetEntity): Long = budgetDao.insertBudget(budget)

    suspend fun updateBudget(budget: BudgetEntity) = budgetDao.updateBudget(budget)

    suspend fun deleteBudgetById(id: Long) = budgetDao.deleteBudgetById(id)

    suspend fun insertRecurring(item: RecurringEntity): Long = recurringDao.insertRecurring(item)

    suspend fun updateRecurring(item: RecurringEntity) = recurringDao.updateRecurring(item)

    suspend fun deleteRecurringById(id: Long) = recurringDao.deleteRecurringById(id)

    suspend fun recordRecurringNow(
        item: RecurringEntity,
        todayStr: String,
        currentTimeStr: String,
        currencyCode: String = "INR"
    ) {
        database.withTransaction {
            val newExpense = ExpenseEntity(
                amount = item.amount,
                currency = currencyCode,
                categoryId = item.categoryId,
                description = item.title,
                expenseDate = todayStr,
                expenseTime = currentTimeStr,
                paymentMethod = item.paymentMethod,
                notes = "Recurring bill: ${item.title}"
            )
            expenseDao.insertExpense(newExpense)
            recurringDao.updateLastRecordedDate(item.id, todayStr)
        }
    }

    suspend fun convertAllCurrencyData(fromCode: String, toCode: String): Boolean {
        val targetCode = toCode.trim().uppercase(Locale.US).ifBlank { return false }
        val fallbackSrc = fromCode.trim().uppercase(Locale.US).ifBlank { "INR" }
        var changed = false
        database.withTransaction {
            val expenses = expenseDao.getAllExpenses().first()
            val updatedExpenses = expenses.mapNotNull { exp ->
                val src = exp.currency.trim().uppercase(Locale.US).ifBlank { fallbackSrc }
                if (src == targetCode) {
                    null
                } else {
                    changed = true
                    exp.copy(
                        amount = AppFormatters.convertCurrencyAmount(exp.amount, src, targetCode),
                        currency = targetCode
                    )
                }
            }
            if (updatedExpenses.isNotEmpty()) {
                expenseDao.insertAll(updatedExpenses)
            }

            if (fallbackSrc != targetCode) {
                val budgets = budgetDao.getAllBudgets().first()
                if (budgets.isNotEmpty()) {
                    changed = true
                    val updatedBudgets = budgets.map { b ->
                        b.copy(
                            amount = AppFormatters.convertCurrencyAmount(b.amount, fallbackSrc, targetCode),
                            upiAmount = AppFormatters.convertCurrencyAmount(b.upiAmount, fallbackSrc, targetCode),
                            cashAmount = AppFormatters.convertCurrencyAmount(b.cashAmount, fallbackSrc, targetCode)
                        )
                    }
                    budgetDao.insertAll(updatedBudgets)
                }

                val recurring = recurringDao.getAllRecurring().first()
                if (recurring.isNotEmpty()) {
                    changed = true
                    val updatedRecurring = recurring.map { r ->
                        r.copy(
                            amount = AppFormatters.convertCurrencyAmount(r.amount, fallbackSrc, targetCode)
                        )
                    }
                    recurringDao.insertAll(updatedRecurring)
                }
            }
        }
        return changed
    }

    suspend fun processDueRecurringBills(
        todayStr: String = AppFormatters.getTodayDate(),
        currentTimeStr: String = AppFormatters.getCurrentTime(),
        currencyCode: String = "INR"
    ): List<RecurringEntity> {
        return recurringProcessMutex.withLock {
            val recorded = mutableListOf<RecurringEntity>()
            database.withTransaction {
                val allItems = recurringDao.getAllRecurring().first()
                for (item in allItems) {
                    if (isRecurringDueToday(item, todayStr)) {
                        val newExpense = ExpenseEntity(
                            amount = item.amount,
                            currency = currencyCode,
                            categoryId = item.categoryId,
                            description = item.title,
                            expenseDate = todayStr,
                            expenseTime = currentTimeStr,
                            paymentMethod = item.paymentMethod,
                            notes = "Auto-logged recurring bill: ${item.title}"
                        )
                        expenseDao.insertExpense(newExpense)
                        recurringDao.updateLastRecordedDate(item.id, todayStr)
                        recorded.add(item.copy(lastRecordedDate = todayStr))
                    }
                }
            }
            recorded
        }
    }

    private fun isRecurringDueToday(item: RecurringEntity, todayStr: String): Boolean {
        val lastDate = item.lastRecordedDate?.trim().orEmpty()
        if (lastDate == todayStr) return false

        val todayPacked = AppFormatters.parseIsoYmdPacked(todayStr)
        if (todayPacked == 0) return false
        val year = AppFormatters.packedYear(todayPacked)
        val month = AppFormatters.packedMonth(todayPacked)
        val day = AppFormatters.packedDay(todayPacked)

        return when (item.frequency.trim().lowercase(Locale.US)) {
            "daily" -> lastDate.isBlank() || lastDate < todayStr
            "weekly" -> {
                if (lastDate.isBlank()) return true
                val diff = AppFormatters.daysBetweenIsoDates(lastDate, todayStr)
                diff != null && diff >= 7
            }
            else -> { // "monthly"
                val currentMonthPrefix = todayStr.substring(0, 7) // YYYY-MM
                if (lastDate.startsWith(currentMonthPrefix)) return false
                val targetDay = (item.dayOfMonth ?: 1).coerceIn(1, AppFormatters.daysInMonth(year, month))
                day >= targetDay
            }
        }
    }

    companion object {
        private val recurringProcessMutex = Mutex()
    }

    suspend fun ensureDefaultCategories() {
        if (categoryDao.getCount() == 0) {
            categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
        }
    }

    suspend fun ensureCategorySeeded(categoryId: String) {
        if (categoryDao.getCategoryById(categoryId) == null) {
            val match = CategoryDefaults.getDefaultCategories().firstOrNull { it.id == categoryId }
            if (match != null) {
                categoryDao.insertCategory(match)
            }
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            expenseDao.clearAllExpenses()
            budgetDao.clearAll()
            recurringDao.clearAll()
            notificationDao.clearAll()
        }
    }

    suspend fun insertNotificationIfNew(
        title: String,
        message: String,
        type: String,
        dedupeKey: String? = null
    ): Boolean {
        if (dedupeKey != null && notificationDao.existsByDedupeKey(dedupeKey)) {
            return false
        }
        notificationDao.insertNotification(
            NotificationEntity(
                title = title,
                message = message,
                type = type,
                dedupeKey = dedupeKey
            )
        )
        return true
    }

    suspend fun markNotificationRead(id: Long) = notificationDao.markRead(id)

    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()

    suspend fun deleteNotificationById(id: Long) = notificationDao.deleteById(id)

    suspend fun clearAllNotifications() = notificationDao.clearAll()

    suspend fun restoreFromCloudBackup(expenses: List<ExpenseEntity>, budgets: List<BudgetEntity>) {
        restoreFullCloudBackup(
            expenses = expenses,
            budgets = budgets,
            categories = null,
            recurring = null,
            notifications = null
        )
    }

    suspend fun restoreFullCloudBackup(
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>?,
        recurring: List<RecurringEntity>?,
        notifications: List<NotificationEntity>?
    ) {
        database.withTransaction {
            if (categories != null) {
                categoryDao.clearAll()
                if (categories.isNotEmpty()) {
                    categoryDao.insertAll(categories)
                } else {
                    categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
                }
            } else if (categoryDao.getCount() == 0) {
                categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
            }
            expenseDao.clearAllExpenses()
            budgetDao.clearAll()
            if (expenses.isNotEmpty()) {
                expenseDao.insertAll(expenses)
            }
            if (budgets.isNotEmpty()) {
                budgetDao.insertAll(budgets)
            }
            if (recurring != null) {
                recurringDao.clearAll()
                if (recurring.isNotEmpty()) {
                    recurringDao.insertAll(recurring)
                }
            }
            if (notifications != null) {
                notificationDao.clearAll()
                if (notifications.isNotEmpty()) {
                    notificationDao.insertAll(notifications)
                }
            }
        }
    }
}
