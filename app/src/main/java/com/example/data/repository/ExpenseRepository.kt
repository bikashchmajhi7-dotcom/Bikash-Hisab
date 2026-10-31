package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryDefaults
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RecurringEntity
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ExpenseRepository(private val database: AppDatabase) {
    private val expenseDao = database.expenseDao()
    private val categoryDao = database.categoryDao()
    private val budgetDao = database.budgetDao()
    private val recurringDao = database.recurringDao()

    val allExpenses: Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.getAllBudgets()
    val allRecurring: Flow<List<RecurringEntity>> = recurringDao.getAllRecurring()

    suspend fun insertExpense(expense: ExpenseEntity): Long = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.updateExpense(expense)

    suspend fun deleteExpenseById(id: Long) = expenseDao.deleteExpenseById(id)

    suspend fun insertCategory(category: CategoryEntity) = categoryDao.insertCategory(category)

    suspend fun updateCategory(category: CategoryEntity) = categoryDao.updateCategory(category)

    suspend fun setCategoryArchived(id: String, archived: Boolean) = categoryDao.setArchived(id, archived)

    suspend fun deleteCategory(id: String, replacementId: String = "cat_other") {
        expenseDao.reassignCategory(id, replacementId)
        categoryDao.deleteCategoryById(id)
    }

    suspend fun insertBudget(budget: BudgetEntity): Long = budgetDao.insertBudget(budget)

    suspend fun updateBudget(budget: BudgetEntity) = budgetDao.updateBudget(budget)

    suspend fun deleteBudgetById(id: Long) = budgetDao.deleteBudgetById(id)

    suspend fun insertRecurring(item: RecurringEntity): Long = recurringDao.insertRecurring(item)

    suspend fun updateRecurring(item: RecurringEntity) = recurringDao.updateRecurring(item)

    suspend fun deleteRecurringById(id: Long) = recurringDao.deleteRecurringById(id)

    suspend fun recordRecurringNow(item: RecurringEntity, todayStr: String, currentTimeStr: String) {
        val newExpense = ExpenseEntity(
            amount = item.amount,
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

    suspend fun ensureDefaultCategories() {
        if (categoryDao.getCount() == 0) {
            categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
            seedInitialDemoData()
        }
    }

    suspend fun resetToDemoData() {
        expenseDao.clearAllExpenses()
        budgetDao.clearAll()
        recurringDao.clearAll()
        categoryDao.clearAll()
        categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
        seedInitialDemoData()
    }

    suspend fun clearAllData() {
        expenseDao.clearAllExpenses()
        budgetDao.clearAll()
        recurringDao.clearAll()
    }

    private suspend fun seedInitialDemoData() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val today = sdf.format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = sdf.format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, -2)
        val threeDaysAgo = sdf.format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, -4)
        val weekAgo = sdf.format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, -10)
        val twoWeeksAgo = sdf.format(cal.time)

        val demoExpenses = listOf(
            ExpenseEntity(amount = 80.0, categoryId = "cat_food", subcategoryId = "Tea & Coffee", description = "Morning Tea & Toast (চা-নাস্তা)", expenseDate = today, expenseTime = "08:30", paymentMethod = "Cash"),
            ExpenseEntity(amount = 90.0, categoryId = "cat_dairy", subcategoryId = "Fresh Milk", description = "Aarong Fresh Milk 1L (দুধ)", expenseDate = today, expenseTime = "07:15", paymentMethod = "bKash / Nagad / UPI"),
            ExpenseEntity(amount = 450.0, categoryId = "cat_groceries", subcategoryId = "Vegetables", description = "Fresh Bazar & Vegetables (কাঁচাবাজার)", expenseDate = today, expenseTime = "09:45", paymentMethod = "Cash"),
            ExpenseEntity(amount = 850.0, categoryId = "cat_fuel", subcategoryId = "Petrol/Fuel", description = "Bike Fuel Top-up (বাইকের তেল)", expenseDate = yesterday, expenseTime = "18:20", paymentMethod = "Debit Card"),
            ExpenseEntity(amount = 350.0, categoryId = "cat_food", subcategoryId = "Lunch", description = "Biryani Lunch with Colleague (বিরিয়ানি লাঞ্চ)", expenseDate = yesterday, expenseTime = "13:30", paymentMethod = "bKash / Nagad / UPI"),
            ExpenseEntity(amount = 299.0, categoryId = "cat_bills", subcategoryId = "Mobile Recharge", description = "Monthly Mobile Recharge (মোবাইল রিচার্জ)", expenseDate = threeDaysAgo, expenseTime = "11:15", paymentMethod = "bKash / Nagad / UPI"),
            ExpenseEntity(amount = 2400.0, categoryId = "cat_groceries", subcategoryId = "Rice & Grains", description = "Monthly Grocery Stock (মাসিক চাল-ডাল)", expenseDate = weekAgo, expenseTime = "16:00", paymentMethod = "Debit Card"),
            ExpenseEntity(amount = 1200.0, categoryId = "cat_healthcare", subcategoryId = "Medicines", description = "Pharmacy Medicine & Vitamins (ওষুধ)", expenseDate = twoWeeksAgo, expenseTime = "15:10", paymentMethod = "Cash"),
            ExpenseEntity(amount = 1000.0, categoryId = "cat_bills", subcategoryId = "Internet & Wi-Fi", description = "Home Wi-Fi Broadband (ইন্টারনেট বিল)", expenseDate = twoWeeksAgo, expenseTime = "10:00", paymentMethod = "bKash / Nagad / UPI")
        )
        expenseDao.insertAll(demoExpenses)

        val calMonth = Calendar.getInstance()
        calMonth.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = sdf.format(calMonth.time)
        val lastDay = calMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        calMonth.set(Calendar.DAY_OF_MONTH, lastDay)
        val monthEnd = sdf.format(calMonth.time)

        val demoBudgets = listOf(
            BudgetEntity(budgetType = "monthly", amount = 35000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 80),
            BudgetEntity(budgetType = "category", categoryId = "cat_groceries", amount = 8000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 85),
            BudgetEntity(budgetType = "category", categoryId = "cat_food", amount = 6000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 75)
        )
        budgetDao.insertAll(demoBudgets)

        val demoRecurring = listOf(
            RecurringEntity(title = "House Rent (বাড়ি ভাড়া)", amount = 15000.0, categoryId = "cat_home", paymentMethod = "Bank Transfer", frequency = "monthly", dayOfMonth = 1),
            RecurringEntity(title = "Broadband Wi-Fi (ওয়াইফাই বিল)", amount = 1000.0, categoryId = "cat_bills", paymentMethod = "bKash / Nagad / UPI", frequency = "monthly", dayOfMonth = 10),
            RecurringEntity(title = "Morning Milk (প্রতিদিনের দুধ)", amount = 90.0, categoryId = "cat_dairy", paymentMethod = "Cash", frequency = "daily")
        )
        recurringDao.insertAll(demoRecurring)
    }
}
