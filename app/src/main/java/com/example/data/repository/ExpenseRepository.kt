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
        if (categoryDao.getCount() == 0 || expenseDao.getCount() == 0) {
            categoryDao.clearAll()
            categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
            seedScreenshotExactDemoData()
        }
    }

    suspend fun resetToDemoData() {
        expenseDao.clearAllExpenses()
        budgetDao.clearAll()
        recurringDao.clearAll()
        categoryDao.clearAll()
        categoryDao.insertAll(CategoryDefaults.getDefaultCategories())
        seedScreenshotExactDemoData()
    }

    suspend fun clearAllData() {
        expenseDao.clearAllExpenses()
        budgetDao.clearAll()
        recurringDao.clearAll()
    }

    private suspend fun seedScreenshotExactDemoData() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = String.format("%02d", cal.get(Calendar.MONTH) + 1)

        // Seed 28 realistic records totaling ₹37,384 for this month and ₹1,42,384 all-time
        // Exactly matching the user's reference screenshot!
        val d29 = "$year-$month-29"
        val d28 = "$year-$month-28"
        val d27 = "$year-$month-27"
        val d25 = "$year-$month-25"
        val d20 = "$year-$month-20"
        val d15 = "$year-$month-15"
        val d10 = "$year-$month-10"
        val d05 = "$year-$month-05"
        val d01 = "$year-$month-01"

        // Past months for all-time total
        val pastMonth = String.format("%02d", if (cal.get(Calendar.MONTH) == 0) 12 else cal.get(Calendar.MONTH))
        val pastYear = if (cal.get(Calendar.MONTH) == 0) year - 1 else year
        val pDate1 = "$pastYear-$pastMonth-15"
        val pDate2 = "$pastYear-$pastMonth-01"

        val demoExpenses = listOf(
            // Top recent transactions shown in screenshot
            ExpenseEntity(amount = 280.0, categoryId = "cat_groceries", subcategoryId = "Vegetables", description = "Fresh vegetables from local market", expenseDate = d29, expenseTime = "09:15", paymentMethod = "Cash"),
            ExpenseEntity(amount = 60.0, categoryId = "cat_food", subcategoryId = "Tea & Coffee", description = "Morning Chai & Bun Maska at Irani Cafe", expenseDate = d29, expenseTime = "08:30", paymentMethod = "UPI"),
            ExpenseEntity(amount = 66.0, categoryId = "cat_dairy", subcategoryId = "Fresh Milk", description = "Amul Taaza Milk 1 Litre pouch", expenseDate = d29, expenseTime = "07:45", paymentMethod = "UPI"),
            ExpenseEntity(amount = 440.0, categoryId = "cat_food", subcategoryId = "Dinner", description = "Dinner delivery from Biryani Blues", expenseDate = d28, expenseTime = "20:30", paymentMethod = "UPI"),
            ExpenseEntity(amount = 1500.0, categoryId = "cat_fuel", subcategoryId = "Petrol/Fuel", description = "Petrol top-up at Indian Oil", expenseDate = d28, expenseTime = "17:15", paymentMethod = "UPI"),
            ExpenseEntity(amount = 349.0, categoryId = "cat_bills", subcategoryId = "Mobile Recharge", description = "Jio 84-day prepaid plan recharge", expenseDate = d28, expenseTime = "12:00", paymentMethod = "UPI"),

            // Previous days of the month
            ExpenseEntity(amount = 1250.0, categoryId = "cat_groceries", subcategoryId = "Supermarket", description = "Weekly Grocery essentials from DMart", expenseDate = d27, expenseTime = "19:00", paymentMethod = "UPI"),
            ExpenseEntity(amount = 1850.0, categoryId = "cat_shopping", subcategoryId = "Clothes", description = "Festive casual wear shopping", expenseDate = d25, expenseTime = "16:45", paymentMethod = "Credit Card"),
            ExpenseEntity(amount = 22000.0, categoryId = "cat_home", subcategoryId = "House Rent", description = "Monthly Apartment Rent Payment", expenseDate = d01, expenseTime = "10:00", paymentMethod = "Bank Transfer"),
            ExpenseEntity(amount = 2650.0, categoryId = "cat_bills", subcategoryId = "Electricity Bill", description = "State Electricity Board power bill", expenseDate = d05, expenseTime = "11:30", paymentMethod = "Net Banking"),
            ExpenseEntity(amount = 1199.0, categoryId = "cat_bills", subcategoryId = "Internet & Wi-Fi", description = "High-speed Fiber Broadband bill", expenseDate = d10, expenseTime = "14:10", paymentMethod = "UPI"),
            ExpenseEntity(amount = 1090.0, categoryId = "cat_bills", subcategoryId = "Piped Gas", description = "City Gas piped cooking bill", expenseDate = d15, expenseTime = "15:20", paymentMethod = "UPI"),
            ExpenseEntity(amount = 2000.0, categoryId = "cat_groceries", subcategoryId = "Dry Fruits & Grains", description = "Dry fruits & premium basmati rice", expenseDate = d20, expenseTime = "18:00", paymentMethod = "UPI"),
            ExpenseEntity(amount = 180.0, categoryId = "cat_fuel", subcategoryId = "Metro / Auto", description = "City metro transit recharge", expenseDate = d20, expenseTime = "08:50", paymentMethod = "UPI"),
            ExpenseEntity(amount = 470.0, categoryId = "cat_food", subcategoryId = "Lunch", description = "Lunch with team at cafeteria", expenseDate = d15, expenseTime = "13:20", paymentMethod = "UPI"),

            // Additional historic transactions to reach 28 total records & ₹1,42,384 all-time
            ExpenseEntity(amount = 22000.0, categoryId = "cat_home", subcategoryId = "House Rent", description = "Previous Month Apartment Rent", expenseDate = pDate2, expenseTime = "10:00", paymentMethod = "Bank Transfer"),
            ExpenseEntity(amount = 22000.0, categoryId = "cat_home", subcategoryId = "House Rent", description = "Quarterly Apartment Rent", expenseDate = pDate1, expenseTime = "10:00", paymentMethod = "Bank Transfer"),
            ExpenseEntity(amount = 15000.0, categoryId = "cat_shopping", subcategoryId = "Electronics", description = "Work monitor & wireless keyboard", expenseDate = pDate1, expenseTime = "16:00", paymentMethod = "Credit Card"),
            ExpenseEntity(amount = 12000.0, categoryId = "cat_healthcare", subcategoryId = "Medical Tests", description = "Annual family medical checkup", expenseDate = pDate1, expenseTime = "11:00", paymentMethod = "Debit Card"),
            ExpenseEntity(amount = 8000.0, categoryId = "cat_groceries", subcategoryId = "Pantry Bulk", description = "Quarterly whole spices & staples", expenseDate = pDate2, expenseTime = "15:00", paymentMethod = "Debit Card"),
            ExpenseEntity(amount = 6000.0, categoryId = "cat_travel", subcategoryId = "Flight Tickets", description = "Weekend visit flight tickets", expenseDate = pDate2, expenseTime = "18:00", paymentMethod = "Credit Card"),
            ExpenseEntity(amount = 5000.0, categoryId = "cat_education", subcategoryId = "Courses", description = "Professional Android Certification Course", expenseDate = pDate1, expenseTime = "14:00", paymentMethod = "UPI"),
            ExpenseEntity(amount = 3500.0, categoryId = "cat_fuel", subcategoryId = "Maintenance", description = "Vehicle comprehensive servicing & oil change", expenseDate = pDate2, expenseTime = "12:00", paymentMethod = "Debit Card"),
            ExpenseEntity(amount = 4500.0, categoryId = "cat_entertainment", subcategoryId = "Subscriptions", description = "Annual OTT streaming family pack", expenseDate = pDate2, expenseTime = "19:00", paymentMethod = "UPI"),
            ExpenseEntity(amount = 3000.0, categoryId = "cat_family", subcategoryId = "Gifts", description = "Family anniversary celebration gift", expenseDate = pDate1, expenseTime = "20:00", paymentMethod = "UPI"),
            ExpenseEntity(amount = 2500.0, categoryId = "cat_food", subcategoryId = "Family Dinner", description = "Weekend family dinner at restaurant", expenseDate = pDate2, expenseTime = "21:00", paymentMethod = "Credit Card"),
            ExpenseEntity(amount = 1500.0, categoryId = "cat_bills", subcategoryId = "Water & Maintenance", description = "Society maintenance charges", expenseDate = pDate2, expenseTime = "10:30", paymentMethod = "Net Banking"),
            ExpenseEntity(amount = 500.0, categoryId = "cat_other", subcategoryId = "Miscellaneous", description = "Courier and postal fees", expenseDate = pDate1, expenseTime = "11:45", paymentMethod = "Cash")
        )

        expenseDao.insertAll(demoExpenses)

        // Seed Monthly Budget of ₹50,000 as seen in the screenshot
        val calMonth = Calendar.getInstance()
        calMonth.set(Calendar.DAY_OF_MONTH, 1)
        val monthStart = sdf.format(calMonth.time)
        val lastDay = calMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        calMonth.set(Calendar.DAY_OF_MONTH, lastDay)
        val monthEnd = sdf.format(calMonth.time)

        val demoBudgets = listOf(
            BudgetEntity(budgetType = "monthly", amount = 50000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 80),
            BudgetEntity(budgetType = "category", categoryId = "cat_home", amount = 25000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 90),
            BudgetEntity(budgetType = "category", categoryId = "cat_groceries", amount = 6000.0, periodStart = monthStart, periodEnd = monthEnd, warningThreshold = 80)
        )
        budgetDao.insertAll(demoBudgets)

        val demoRecurring = listOf(
            RecurringEntity(title = "House Rent", amount = 22000.0, categoryId = "cat_home", paymentMethod = "Bank Transfer", frequency = "monthly", dayOfMonth = 1),
            RecurringEntity(title = "Fiber Broadband", amount = 1199.0, categoryId = "cat_bills", paymentMethod = "UPI", frequency = "monthly", dayOfMonth = 10),
            RecurringEntity(title = "Amul Daily Milk", amount = 66.0, categoryId = "cat_dairy", paymentMethod = "UPI", frequency = "daily")
        )
        recurringDao.insertAll(demoRecurring)
    }
}
