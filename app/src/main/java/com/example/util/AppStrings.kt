package com.example.util

object AppStrings {
    fun t(key: String, lang: String = "en"): String {
        return when (lang) {
            "bn" -> getEnglish(key) // User requested all texts to be English
            "hi" -> getEnglish(key)
            else -> getEnglish(key)
        }
    }

    private fun getEnglish(key: String): String = when (key) {
        "app_title" -> "Bikash Hisab"
        "app_tagline" -> "Smart Expense & Budget Tracker"
        "dashboard" -> "Dashboard"
        "transactions" -> "Transactions"
        "analytics" -> "Analytics"
        "reports" -> "Reports"
        "budgets" -> "Budgets"
        "categories" -> "Categories"
        "recurring" -> "Recurring Bills"
        "settings" -> "Settings"
        "add_expense" -> "Add Expense"
        "edit_expense" -> "Edit Expense"
        "delete_expense" -> "Delete Expense"
        "save" -> "Save"
        "cancel" -> "Cancel"
        "delete" -> "Delete"
        "confirm_delete" -> "Are you sure you want to delete this record?"
        "amount" -> "Amount"
        "category" -> "Category"
        "subcategory" -> "Subcategory"
        "date" -> "Date"
        "time" -> "Time"
        "description" -> "Description"
        "payment_method" -> "Payment Method"
        "notes" -> "Notes (Optional)"
        "today_spent" -> "Today's Spent"
        "this_week_spent" -> "This Week"
        "this_month_spent" -> "This Month"
        "this_quarter_spent" -> "This Quarter"
        "this_year_spent" -> "This Year"
        "all_time_spent" -> "All-Time Total"
        "highest_category" -> "Top Category"
        "daily_average" -> "Daily Average"
        "recent_expenses" -> "Recent Expenses"
        "view_all" -> "View All"
        "daily_trend" -> "Daily Spending Trend"
        "top_categories" -> "Top Categories"
        "search_hint" -> "Search by description, note or category..."
        "filter" -> "Filter"
        "reset_filters" -> "Reset"
        "group_by_day" -> "Group by Day"
        "export_csv" -> "Export CSV"
        "export_report" -> "Share Report"
        "monthly_budget" -> "Monthly Budget"
        "budget_used" -> "Used"
        "budget_remaining" -> "Remaining"
        "daily_safe_allowance" -> "Safe daily spend limit"
        "add_budget" -> "Set New Budget"
        "add_category" -> "New Category"
        "edit_category" -> "Edit Category"
        "add_recurring" -> "New Recurring Bill"
        "record_now" -> "Record Now"
        "record_again" -> "Log Again"
        "currency_setting" -> "Currency Standard"
        "language_setting" -> "App Language"
        "theme_setting" -> "Theme Appearance"
        "reset_demo" -> "Reload Sample Data"
        "wipe_data" -> "Clear All Records"
        "install_guide" -> "Mobile Installation & APK"
        "install_guide_desc" -> "Download APK or install smoothly on your phone"
        "no_expenses" -> "No expenses recorded yet"
        "quick_add" -> "Quick Add"
        "safe_offline" -> "100% Offline & Private"
        else -> key
    }
}
