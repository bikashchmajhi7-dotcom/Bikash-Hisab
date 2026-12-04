package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RecurringEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.remote.FirestoreCloudSyncRepository
import com.example.data.remote.GoogleAuthManager
import com.example.data.repository.ExpenseRepository
import com.example.util.AppFormatters
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AuthUiState(
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = ExpenseRepository(database)
    private val userPreferences = UserPreferences(application)
    private val authManager = GoogleAuthManager()
    private val cloudSyncRepository = FirestoreCloudSyncRepository(application)

    val settings: StateFlow<AppSettings> = userPreferences.settings

    val authUser: StateFlow<FirebaseUser?> = authManager.observeAuthState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), authManager.currentUser())

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBudgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecurring: StateFlow<List<RecurringEntity>> = repository.allRecurring
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Navigation & View State
    private val _currentTab = MutableStateFlow("dashboard")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()

    private val _dateRangeMode = MutableStateFlow("this_month")
    val dateRangeMode: StateFlow<String> = _dateRangeMode.asStateFlow()

    private val _customStartDate = MutableStateFlow("")
    val customStartDate: StateFlow<String> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow("")
    val customEndDate: StateFlow<String> = _customEndDate.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow("all")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _selectedPaymentFilter = MutableStateFlow("all")
    val selectedPaymentFilter: StateFlow<String> = _selectedPaymentFilter.asStateFlow()

    private val _groupByDay = MutableStateFlow(false)
    val groupByDay: StateFlow<Boolean> = _groupByDay.asStateFlow()

    // Dialog & Action States
    var editingExpense = MutableStateFlow<ExpenseEntity?>(null)
    var showExpenseDialog = MutableStateFlow(false)

    var editingCategory = MutableStateFlow<CategoryEntity?>(null)
    var showCategoryDialog = MutableStateFlow(false)

    var editingBudget = MutableStateFlow<BudgetEntity?>(null)
    var showBudgetDialog = MutableStateFlow(false)

    var editingRecurring = MutableStateFlow<RecurringEntity?>(null)
    var showRecurringDialog = MutableStateFlow(false)

    var showDeleteConfirm = MutableStateFlow<ExpenseEntity?>(null)
    var showInstallDialog = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
        viewModelScope.launch {
            if (authManager.currentUser() != null) {
                cloudSyncRepository.fetchSyncStatus().onSuccess { lastSync ->
                    _authUiState.value = _authUiState.value.copy(lastSyncedMillis = lastSync)
                }
            }
        }
    }

    fun setTab(tab: String) {
        _currentTab.value = tab
    }

    fun setDateRange(mode: String, start: String = "", end: String = "") {
        _dateRangeMode.value = mode
        _customStartDate.value = start
        _customEndDate.value = end
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setCategoryFilter(catId: String) {
        _selectedCategoryFilter.value = catId
    }

    fun setPaymentFilter(pm: String) {
        _selectedPaymentFilter.value = pm
    }

    fun toggleGroupByDay() {
        _groupByDay.value = !_groupByDay.value
    }

    // Expense CRUD
    fun saveExpense(
        amount: Double,
        categoryId: String,
        subcategoryId: String?,
        description: String,
        expenseDate: String,
        expenseTime: String,
        paymentMethod: String,
        notes: String?,
        existingId: Long? = null
    ) {
        viewModelScope.launch {
            val expense = ExpenseEntity(
                id = existingId ?: 0,
                amount = amount,
                currency = settings.value.currencyCode,
                categoryId = categoryId,
                subcategoryId = subcategoryId,
                description = description.ifBlank { "Daily Expense" },
                expenseDate = expenseDate,
                expenseTime = expenseTime,
                paymentMethod = paymentMethod,
                notes = notes?.ifBlank { null }
            )
            if (existingId != null && existingId > 0) {
                repository.updateExpense(expense)
            } else {
                repository.insertExpense(expense)
            }
        }
    }

    fun duplicateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            val duplicated = expense.copy(
                id = 0,
                expenseDate = AppFormatters.getTodayDate(),
                expenseTime = AppFormatters.getCurrentTime(),
                description = "${expense.description} (Copy)"
            )
            repository.insertExpense(duplicated)
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpenseById(id)
        }
    }

    // Category CRUD
    fun saveCategory(
        id: String,
        name: String,
        nameBn: String,
        colorHex: String,
        icon: String,
        subcategories: String,
        isExisting: Boolean = false
    ) {
        viewModelScope.launch {
            val cat = CategoryEntity(
                id = id,
                name = name,
                nameBn = nameBn.ifBlank { name },
                icon = icon,
                colorHex = colorHex,
                subcategoriesJson = subcategories,
                isDefault = false
            )
            if (isExisting) {
                repository.updateCategory(cat)
            } else {
                repository.insertCategory(cat)
            }
        }
    }

    fun setCategoryArchived(id: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setCategoryArchived(id, archived)
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    // Budget CRUD
    fun saveBudget(
        budgetType: String,
        categoryId: String?,
        amount: Double,
        periodStart: String,
        periodEnd: String,
        warningThreshold: Int,
        existingId: Long? = null
    ) {
        viewModelScope.launch {
            val b = BudgetEntity(
                id = existingId ?: 0,
                budgetType = budgetType,
                categoryId = categoryId,
                amount = amount,
                periodStart = periodStart,
                periodEnd = periodEnd,
                warningThreshold = warningThreshold
            )
            if (existingId != null && existingId > 0) {
                repository.updateBudget(b)
            } else {
                repository.insertBudget(b)
            }
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudgetById(id)
        }
    }

    // Recurring CRUD
    fun saveRecurring(
        title: String,
        amount: Double,
        categoryId: String,
        paymentMethod: String,
        frequency: String,
        dayOfMonth: Int?,
        notes: String?,
        existingId: Long? = null
    ) {
        viewModelScope.launch {
            val r = RecurringEntity(
                id = existingId ?: 0,
                title = title,
                amount = amount,
                categoryId = categoryId,
                paymentMethod = paymentMethod,
                frequency = frequency,
                dayOfMonth = dayOfMonth,
                notes = notes
            )
            if (existingId != null && existingId > 0) {
                repository.updateRecurring(r)
            } else {
                repository.insertRecurring(r)
            }
        }
    }

    fun recordRecurringNow(item: RecurringEntity) {
        viewModelScope.launch {
            repository.recordRecurringNow(
                item,
                AppFormatters.getTodayDate(),
                AppFormatters.getCurrentTime()
            )
        }
    }

    fun deleteRecurring(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringById(id)
        }
    }

    // Settings actions
    fun setCurrency(code: String, symbol: String) {
        userPreferences.updateCurrency(code, symbol)
    }

    fun setLanguage(lang: String) {
        userPreferences.updateLanguage(lang)
    }

    fun setTheme(isDark: Boolean, isSystem: Boolean) {
        userPreferences.updateTheme(isDark, isSystem)
    }

    fun toggleTheme() {
        userPreferences.toggleTheme()
    }

    fun resetDemoData() {
        viewModelScope.launch {
            repository.resetToDemoData()
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.clearAllData()
        }
    }

    // Google Sign-In & Cloud Backup Actions
    fun signInWithGoogle(activityContext: Context) {
        if (_authUiState.value.isSigningIn) return
        viewModelScope.launch {
            _authUiState.value = _authUiState.value.copy(
                isSigningIn = true,
                statusMessage = null,
                isError = false
            )
            val signInResult = authManager.signInWithGoogle(activityContext)
            signInResult.fold(
                onSuccess = { user ->
                    val profileRes = cloudSyncRepository.upsertUserProfile(settings.value.currencyCode)
                    val lastSync = profileRes.getOrNull()
                    val lang = settings.value.language
                    val msg = if (lang == "bn") {
                        "${user.email ?: user.displayName ?: "Gmail"} দিয়ে লগইন সফল হয়েছে"
                    } else {
                        "Signed in as ${user.email ?: user.displayName ?: "Google user"}"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSigningIn = false,
                        lastSyncedMillis = lastSync ?: _authUiState.value.lastSyncedMillis,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    val isCancelled = error.message == "Sign-in cancelled"
                    val lang = settings.value.language
                    val msg = if (isCancelled) {
                        if (lang == "bn") "লগইন বাতিল করা হয়েছে" else "Sign-in cancelled"
                    } else {
                        error.localizedMessage ?: "Sign-in failed"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSigningIn = false,
                        statusMessage = msg,
                        isError = !isCancelled
                    )
                }
            )
        }
    }

    fun backupToCloud() {
        if (_authUiState.value.isSyncing) return
        viewModelScope.launch {
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                statusMessage = null,
                isError = false
            )
            val result = cloudSyncRepository.backupToCloud(
                expenses = allExpenses.value,
                budgets = allBudgets.value,
                currencyCode = settings.value.currencyCode
            )
            result.fold(
                onSuccess = { summary ->
                    val lang = settings.value.language
                    val msg = if (lang == "bn") {
                        "${summary.syncedExpenseCount}টি খরচ ও ${summary.syncedBudgetCount}টি বাজেট ক্লাউডে ব্যাকআপ হয়েছে"
                    } else {
                        "Backed up ${summary.syncedExpenseCount} expenses & ${summary.syncedBudgetCount} budgets"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        lastSyncedMillis = summary.lastSyncedMillis,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        statusMessage = error.localizedMessage ?: "Backup failed",
                        isError = true
                    )
                }
            )
        }
    }

    fun restoreFromCloud() {
        if (_authUiState.value.isSyncing) return
        viewModelScope.launch {
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                statusMessage = null,
                isError = false
            )
            val result = cloudSyncRepository.restoreFromCloud()
            result.fold(
                onSuccess = { payload ->
                    repository.restoreFromCloudBackup(payload.expenses, payload.budgets)
                    val lang = settings.value.language
                    val msg = if (lang == "bn") {
                        "${payload.expenses.size}টি খরচ ও ${payload.budgets.size}টি বাজেট রিস্টোর হয়েছে"
                    } else {
                        "Restored ${payload.expenses.size} expenses & ${payload.budgets.size} budgets"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        statusMessage = error.localizedMessage ?: "Restore failed",
                        isError = true
                    )
                }
            )
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                _authUiState.value = AuthUiState()
                authManager.signOut(context)
            }
        }
    }

    fun clearAuthMessages() {
        _authUiState.value = _authUiState.value.copy(statusMessage = null, isError = false)
    }
}
