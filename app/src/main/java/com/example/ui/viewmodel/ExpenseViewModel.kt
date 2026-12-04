package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.RecurringEntity
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.remote.AiExpenseParser
import com.example.data.remote.BabyActionType
import com.example.data.remote.BabyAssistantResult
import com.example.data.remote.BabyConversationTurn
import com.example.data.remote.FirestoreCloudSyncRepository
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.ParsedExpenseItem
import com.example.data.repository.ExpenseRepository
import com.example.util.AppFormatters
import com.example.util.BengaliVoiceAnnouncer
import com.example.util.NotificationHelper
import com.example.util.ReceiptImageHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val VM_TAG = "ExpenseViewModel"

data class AuthUiState(
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val isAutoBackingUp: Boolean = false,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

sealed interface AiVoiceUiState {
    data object Idle : AiVoiceUiState
    data class Processing(val transcript: String? = null) : AiVoiceUiState
    data class Success(
        val transcript: String,
        val addedExpenses: List<ExpenseEntity>,
        val spokenConfirmation: String? = null,
        val actionBadge: String? = null,
        val shouldKeepListening: Boolean = true
    ) : AiVoiceUiState
    data class Error(
        val message: String,
        val transcript: String? = null
    ) : AiVoiceUiState
}

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.getDatabase(application)
    private val repository = ExpenseRepository(database)
    private val userPreferences = UserPreferences(application)
    private val authManager = GoogleAuthManager()
    private val cloudSyncRepository = FirestoreCloudSyncRepository(application)
    private val aiExpenseParser = AiExpenseParser()
    private val voiceAnnouncer = BengaliVoiceAnnouncer(application)
    private val syncMutex = Mutex()
    private var autoBackupJob: Job? = null

    val settings: StateFlow<AppSettings> = userPreferences.settings

    val authUser: StateFlow<FirebaseUser?> = authManager.observeAuthState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), authManager.currentUser())

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _aiVoiceUiState = MutableStateFlow<AiVoiceUiState>(AiVoiceUiState.Idle)
    val aiVoiceUiState: StateFlow<AiVoiceUiState> = _aiVoiceUiState.asStateFlow()

    private val _babyHistory = MutableStateFlow<List<BabyConversationTurn>>(emptyList())
    val babyHistory: StateFlow<List<BabyConversationTurn>> = _babyHistory.asStateFlow()

    private val _babyAutoListenTrigger = MutableStateFlow(0)
    val babyAutoListenTrigger: StateFlow<Int> = _babyAutoListenTrigger.asStateFlow()

    val isBabySpeaking: StateFlow<Boolean> = voiceAnnouncer.isSpeaking

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBudgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecurring: StateFlow<List<RecurringEntity>> = repository.allRecurring
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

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
    var showAiVoiceDialog = MutableStateFlow(false)
    var showNotificationsDialog = MutableStateFlow(false)
    var previewPhotoPath = MutableStateFlow<String?>(null)

    init {
        NotificationHelper.ensureNotificationChannels(appContext)
        voiceAnnouncer.warmUp()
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
        photoPath: String? = null,
        existingId: Long? = null
    ) {
        viewModelScope.launch {
            val previousExpense = existingId?.takeIf { it > 0 }?.let { id ->
                allExpenses.value.find { it.id == id }
            }
            val cleanPhotoPath = photoPath?.ifBlank { null }
            val expense = ExpenseEntity(
                id = existingId ?: 0,
                amount = amount,
                currency = previousExpense?.currency ?: settings.value.currencyCode,
                categoryId = categoryId,
                subcategoryId = subcategoryId,
                description = description.ifBlank { "Daily Expense" },
                expenseDate = expenseDate,
                expenseTime = expenseTime,
                paymentMethod = paymentMethod,
                notes = notes?.ifBlank { null },
                photoPath = cleanPhotoPath,
                createdAt = previousExpense?.createdAt ?: System.currentTimeMillis()
            )
            if (existingId != null && existingId > 0) {
                repository.updateExpense(expense)
                val oldPath = previousExpense?.photoPath
                if (oldPath != null && oldPath != cleanPhotoPath &&
                    allExpenses.value.none { it.id != existingId && it.photoPath == oldPath }
                ) {
                    ReceiptImageHelper.deleteReceiptFile(oldPath)
                }
            } else {
                repository.insertExpense(expense)
                if (settings.value.voiceFeedbackEnabled) {
                    val catBn = allCategories.value.find { it.id == categoryId }?.nameBn
                    voiceAnnouncer.speak(
                        message = BengaliVoiceAnnouncer.buildExpenseAddedMessage(
                            description = expense.description,
                            categoryNameBn = catBn,
                            amount = expense.amount,
                            currencyCode = expense.currency
                        ),
                        voiceName = settings.value.aiVoiceName
                    )
                }
            }
            checkBudgetThresholdsAndNotify()
            scheduleAutoBackup()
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
            if (settings.value.voiceFeedbackEnabled) {
                val catBn = allCategories.value.find { it.id == expense.categoryId }?.nameBn
                voiceAnnouncer.speak(
                    message = BengaliVoiceAnnouncer.buildExpenseAddedMessage(
                        description = expense.description,
                        categoryNameBn = catBn,
                        amount = duplicated.amount,
                        currencyCode = duplicated.currency
                    ),
                    voiceName = settings.value.aiVoiceName
                )
            }
            checkBudgetThresholdsAndNotify()
            scheduleAutoBackup()
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            val target = allExpenses.value.find { it.id == id }
            repository.deleteExpenseById(id)
            if (target?.photoPath != null && allExpenses.value.none { it.id != id && it.photoPath == target.photoPath }) {
                ReceiptImageHelper.deleteReceiptFile(target.photoPath)
            }
            scheduleAutoBackup()
        }
    }

    // AI Voice Conversation ("Baby" Assistant) & Receipt Parsing
    fun openAiVoiceDialog(initialCommand: String? = null, greetFirst: Boolean = false) {
        voiceAnnouncer.warmUp()
        _babyHistory.value = emptyList()
        _aiVoiceUiState.value = AiVoiceUiState.Idle
        showAiVoiceDialog.value = true

        val cleanCommand = initialCommand?.trim()
        if (!cleanCommand.isNullOrBlank()) {
            processAiVoiceText(cleanCommand)
        } else if (greetFirst) {
            val greeting = "হ্যাঁ বস, বলো কী করতে হবে? খরচ লিখবো নাকি কোনো হিসাব দেখবো?"
            _babyHistory.value = listOf(BabyConversationTurn(isUser = false, text = greeting))
            _aiVoiceUiState.value = AiVoiceUiState.Success(
                transcript = "বেবী",
                addedExpenses = emptyList(),
                spokenConfirmation = greeting,
                actionBadge = "বেবী প্রস্তুত",
                shouldKeepListening = true
            )
            voiceAnnouncer.speak(
                message = greeting,
                voiceName = settings.value.aiVoiceName,
                onComplete = {
                    if (showAiVoiceDialog.value) {
                        _babyAutoListenTrigger.value += 1
                    }
                }
            )
        }
    }

    fun closeAiVoiceDialog() {
        showAiVoiceDialog.value = false
        voiceAnnouncer.stop()
        _aiVoiceUiState.value = AiVoiceUiState.Idle
    }

    fun speakBengaliConfirmation(message: String) {
        voiceAnnouncer.speak(message, voiceName = settings.value.aiVoiceName)
    }

    fun stopBabyVoice() {
        voiceAnnouncer.stop()
    }

    fun resetAiVoiceState() {
        _aiVoiceUiState.value = AiVoiceUiState.Idle
    }

    fun processAiVoiceAudio(audioBytes: ByteArray) {
        viewModelScope.launch {
            _aiVoiceUiState.value = AiVoiceUiState.Processing()
            try {
                val categories = repository.allCategories.first()
                val snapshot = buildLiveAppSnapshotPrompt()
                val result = aiExpenseParser.converseWithBaby(
                    userText = null,
                    audioBytes = audioBytes,
                    history = _babyHistory.value,
                    appSnapshotPrompt = snapshot,
                    categories = categories,
                    currencyCode = settings.value.currencyCode
                )
                handleBabyResult(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI voice audio parsing timed out", e)
                _aiVoiceUiState.value = AiVoiceUiState.Error(
                    message = if (settings.value.language == "bn") {
                        "AI সময়মতো উত্তর দিতে পারেনি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    } else {
                        "AI request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI voice audio parsing failed", e)
                _aiVoiceUiState.value = AiVoiceUiState.Error(
                    message = e.localizedMessage ?: "Failed to understand audio."
                )
            }
        }
    }

    fun processAiVoiceText(inputText: String) {
        val trimmed = inputText.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _aiVoiceUiState.value = AiVoiceUiState.Processing(transcript = trimmed)
            try {
                val categories = repository.allCategories.first()
                val snapshot = buildLiveAppSnapshotPrompt()
                val result = aiExpenseParser.converseWithBaby(
                    userText = trimmed,
                    audioBytes = null,
                    history = _babyHistory.value,
                    appSnapshotPrompt = snapshot,
                    categories = categories,
                    currencyCode = settings.value.currencyCode
                )
                handleBabyResult(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI text parsing timed out", e)
                _aiVoiceUiState.value = AiVoiceUiState.Error(
                    message = if (settings.value.language == "bn") {
                        "AI সময়মতো উত্তর দিতে পারেনি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                    } else {
                        "AI request timed out. Please try again."
                    },
                    transcript = trimmed
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI text parsing failed", e)
                _aiVoiceUiState.value = AiVoiceUiState.Error(
                    message = e.localizedMessage ?: "Failed to parse message.",
                    transcript = trimmed
                )
            }
        }
    }

    suspend fun scanReceiptPhoto(photoPath: String): Result<ParsedExpenseItem> {
        return try {
            val bitmap = ReceiptImageHelper.loadBitmapForAi(photoPath)
                ?: return Result.failure(IllegalStateException("Could not load photo for scanning."))
            val categories = repository.allCategories.first()
            val result = aiExpenseParser.parseFromReceiptBitmap(
                bitmap = bitmap,
                categories = categories,
                currencyCode = settings.value.currencyCode
            )
            val firstItem = result.items.firstOrNull()
            if (firstItem != null) {
                Result.success(firstItem)
            } else {
                Result.failure(IllegalStateException("No expense total found on receipt."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(VM_TAG, "Receipt scan failed", e)
            Result.failure(e)
        }
    }

    private suspend fun buildLiveAppSnapshotPrompt(): String {
        val expenses = repository.allExpenses.first()
        val budgets = repository.allBudgets.first()
        val categories = repository.allCategories.first().associateBy { it.id }
        val todayStr = AppFormatters.getTodayDate()
        val monthPrefix = todayStr.take(7)

        val todayTotal = expenses.filter { it.expenseDate == todayStr }.sumOf { it.amount }
        val monthTotal = expenses.filter { it.expenseDate.startsWith(monthPrefix) }.sumOf { it.amount }
        val recentLines = expenses.take(8).joinToString("; ") { exp ->
            val cat = categories[exp.categoryId]?.nameBn ?: categories[exp.categoryId]?.name ?: exp.categoryId
            "${exp.description} (${exp.amount} ${exp.currency}, $cat, ${exp.expenseDate})"
        }.ifBlank { "No expenses yet" }

        val budgetLines = budgets.joinToString("; ") { b ->
            val label = if (b.budgetType == "monthly") "Monthly Overall" else (categories[b.categoryId]?.nameBn ?: "Category")
            val spent = expenses.filter { e ->
                e.expenseDate >= b.periodStart && e.expenseDate <= b.periodEnd &&
                    (b.budgetType == "monthly" || e.categoryId == b.categoryId)
            }.sumOf { it.amount }
            "$label: spent $spent / ${b.amount}"
        }.ifBlank { "No budgets configured" }

        return """
            Today: $todayStr
            Currency: ${settings.value.currencyCode} (${settings.value.currencySymbol})
            Current Tab: ${_currentTab.value}
            App Language: ${settings.value.language}
            Dark Mode: ${settings.value.isDarkMode}
            Today Total: $todayTotal
            This Month Total: $monthTotal
            Active Budgets: $budgetLines
            Recent Expenses: $recentLines
        """.trimIndent()
    }

    private suspend fun handleBabyResult(result: BabyAssistantResult) {
        val isBn = settings.value.language == "bn"
        val savedExpenses = mutableListOf<ExpenseEntity>()
        var actionBadge: String? = null
        var overrideReply: String? = null

        when (result.actionType) {
            BabyActionType.ADD_EXPENSES -> {
                if (result.expenses.isNotEmpty()) {
                    val nowTime = AppFormatters.getCurrentTime()
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    for (item in result.expenses) {
                        val cal = Calendar.getInstance()
                        cal.add(Calendar.DAY_OF_YEAR, item.dateOffsetDays)
                        val dateStr = sdf.format(cal.time)
                        val entity = ExpenseEntity(
                            amount = item.amount,
                            currency = settings.value.currencyCode,
                            categoryId = item.categoryId,
                            subcategoryId = item.subcategory,
                            description = item.description,
                            expenseDate = dateStr,
                            expenseTime = nowTime,
                            paymentMethod = item.paymentMethod,
                            notes = item.notes
                        )
                        val newId = repository.insertExpense(entity)
                        savedExpenses.add(entity.copy(id = newId))
                    }
                    val totalAdded = savedExpenses.sumOf { it.amount }
                    val sym = settings.value.currencySymbol
                    if (settings.value.notificationsEnabled) {
                        repository.insertNotificationIfNew(
                            title = if (isBn) "বেবী AI খরচ যোগ করেছে" else "Expense Added by Baby AI",
                            message = "${savedExpenses.size}টি খরচ (${AppFormatters.formatAmount(totalAdded, sym, showDecimals = false)}): ${savedExpenses.joinToString(", ") { it.description }}",
                            type = "ai_expense"
                        )
                    }
                    checkBudgetThresholdsAndNotify()
                    scheduleAutoBackup()
                    actionBadge = "${savedExpenses.size}টি খরচ যোগ হয়েছে"
                }
            }

            BabyActionType.DELETE_LAST_EXPENSE -> {
                val latest = allExpenses.value.firstOrNull()
                if (latest != null) {
                    repository.deleteExpenseById(latest.id)
                    if (latest.photoPath != null && allExpenses.value.none { it.id != latest.id && it.photoPath == latest.photoPath }) {
                        ReceiptImageHelper.deleteReceiptFile(latest.photoPath)
                    }
                    scheduleAutoBackup()
                    val amtStr = BengaliVoiceAnnouncer.formatAmountBengali(latest.amount, latest.currency)
                    overrideReply = "আরে বস, '${latest.description}' ($amtStr) ডিলিট করে দিয়েছি! আর কিছু ঠিক করবো?"
                    actionBadge = "খরচ ডিলিট হয়েছে"
                } else {
                    overrideReply = "বস, এখন ডিলিট করার মতো কোনো খরচ নেই! নতুন কিছু অ্যাড করবো?"
                }
            }

            BabyActionType.ADD_BUDGET -> {
                val bCmd = result.budget
                if (bCmd != null && bCmd.amount > 0) {
                    val cal = Calendar.getInstance()
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    val startStr = sdf.format(cal.time)
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    val endStr = sdf.format(cal.time)
                    repository.insertBudget(
                        BudgetEntity(
                            budgetType = bCmd.budgetType,
                            categoryId = bCmd.categoryId,
                            amount = bCmd.amount,
                            periodStart = startStr,
                            periodEnd = endStr,
                            warningThreshold = bCmd.warningThreshold
                        )
                    )
                    checkBudgetThresholdsAndNotify()
                    scheduleAutoBackup()
                    actionBadge = "বাজেট সেট হয়েছে"
                }
            }

            BabyActionType.ADD_CATEGORY -> {
                val cCmd = result.category
                if (cCmd != null) {
                    val catId = "cat_custom_${System.currentTimeMillis()}"
                    repository.insertCategory(
                        CategoryEntity(
                            id = catId,
                            name = cCmd.name,
                            nameBn = cCmd.nameBn,
                            icon = "Tag",
                            colorHex = "#10B981",
                            subcategoriesJson = "",
                            isDefault = false
                        )
                    )
                    actionBadge = "ক্যাটাগরি তৈরি: ${cCmd.nameBn}"
                }
            }

            BabyActionType.ADD_RECURRING -> {
                val rCmd = result.recurring
                if (rCmd != null && rCmd.amount > 0) {
                    repository.insertRecurring(
                        RecurringEntity(
                            title = rCmd.title,
                            amount = rCmd.amount,
                            categoryId = rCmd.categoryId,
                            paymentMethod = rCmd.paymentMethod,
                            frequency = rCmd.frequency,
                            dayOfMonth = rCmd.dayOfMonth,
                            notes = "Added via Baby AI"
                        )
                    )
                    actionBadge = "নিয়মিত খরচ যোগ হয়েছে"
                }
            }

            BabyActionType.NAVIGATE_TAB -> {
                val dest = result.targetTab?.lowercase()
                val validTabs = setOf("dashboard", "transactions", "budgets", "reports", "categories", "recurring", "settings")
                if (dest != null && dest in validTabs) {
                    setTab(dest)
                    actionBadge = "পেজ: $dest"
                }
            }

            BabyActionType.SET_THEME -> {
                when (result.themeMode?.lowercase()) {
                    "light" -> setTheme(isDark = false, isSystem = false)
                    "system" -> setTheme(isDark = settings.value.isDarkMode, isSystem = true)
                    else -> setTheme(isDark = true, isSystem = false)
                }
                actionBadge = "থিম আপডেট হয়েছে"
            }

            BabyActionType.SET_LANGUAGE -> {
                val code = result.languageCode?.lowercase()
                if (code in setOf("bn", "en", "hi")) {
                    setLanguage(code!!)
                    actionBadge = "ভাষা পরিবর্তন হয়েছে"
                }
            }

            BabyActionType.BACKUP_CLOUD -> {
                if (authManager.currentUser() != null) {
                    backupToCloud()
                    actionBadge = "ক্লাউড ব্যাকআপ চালু"
                } else {
                    setTab("settings")
                    overrideReply = "বস, জিমেইল ব্যাকআপ নিতে আগে সেটিংস থেকে গুগল সাইন-ইন করে নাও! আমি সেটিংস খুলে দিয়েছি।"
                }
            }

            BabyActionType.CONVERSATION_ONLY -> Unit
        }

        val combinedReply = (overrideReply ?: buildString {
            append(result.replyText.trim())
            val q = result.followUpQuestion?.trim()
            if (!q.isNullOrBlank() && !result.replyText.contains(q, ignoreCase = true)) {
                append(" ")
                append(q)
            }
        }).trim()

        val updatedHistory = _babyHistory.value.toMutableList().apply {
            if (result.transcript.isNotBlank()) {
                add(BabyConversationTurn(isUser = true, text = result.transcript))
            }
            add(BabyConversationTurn(isUser = false, text = combinedReply))
        }.takeLast(12)
        _babyHistory.value = updatedHistory

        _aiVoiceUiState.value = AiVoiceUiState.Success(
            transcript = result.transcript,
            addedExpenses = savedExpenses,
            spokenConfirmation = combinedReply,
            actionBadge = actionBadge,
            shouldKeepListening = result.shouldKeepListening
        )

        if (settings.value.voiceFeedbackEnabled) {
            voiceAnnouncer.speak(
                message = combinedReply,
                voiceName = settings.value.aiVoiceName,
                onComplete = {
                    if (result.shouldKeepListening && showAiVoiceDialog.value) {
                        _babyAutoListenTrigger.value += 1
                    }
                }
            )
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
                if (settings.value.voiceFeedbackEnabled) {
                    voiceAnnouncer.speak(
                        message = BengaliVoiceAnnouncer.buildCategoryAddedMessage(cat.nameBn),
                        voiceName = settings.value.aiVoiceName
                    )
                }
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
                if (settings.value.voiceFeedbackEnabled) {
                    val catBn = categoryId?.let { cid -> allCategories.value.find { it.id == cid }?.nameBn }
                    voiceAnnouncer.speak(
                        message = BengaliVoiceAnnouncer.buildBudgetAddedMessage(
                            budgetType = budgetType,
                            categoryNameBn = catBn,
                            amount = amount,
                            currencyCode = settings.value.currencyCode
                        ),
                        voiceName = settings.value.aiVoiceName
                    )
                }
            }
            checkBudgetThresholdsAndNotify()
            scheduleAutoBackup()
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudgetById(id)
            scheduleAutoBackup()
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
                if (settings.value.voiceFeedbackEnabled) {
                    voiceAnnouncer.speak(
                        message = BengaliVoiceAnnouncer.buildRecurringAddedMessage(
                            title = title,
                            amount = amount,
                            currencyCode = settings.value.currencyCode
                        ),
                        voiceName = settings.value.aiVoiceName
                    )
                }
            }
        }
    }

    fun recordRecurringNow(item: RecurringEntity) {
        viewModelScope.launch {
            repository.recordRecurringNow(
                item = item,
                todayStr = AppFormatters.getTodayDate(),
                currentTimeStr = AppFormatters.getCurrentTime(),
                currencyCode = settings.value.currencyCode
            )
            if (settings.value.voiceFeedbackEnabled) {
                val catBn = allCategories.value.find { it.id == item.categoryId }?.nameBn
                voiceAnnouncer.speak(
                    message = BengaliVoiceAnnouncer.buildExpenseAddedMessage(
                        description = item.title,
                        categoryNameBn = catBn,
                        amount = item.amount,
                        currencyCode = settings.value.currencyCode
                    ),
                    voiceName = settings.value.aiVoiceName
                )
            }
            checkBudgetThresholdsAndNotify()
            scheduleAutoBackup()
        }
    }

    fun deleteRecurring(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurringById(id)
        }
    }

    // Notifications & Alerts
    private suspend fun checkBudgetThresholdsAndNotify() {
        val currentSettings = settings.value
        if (!currentSettings.notificationsEnabled || !currentSettings.budgetAlertsEnabled) return

        val budgets = repository.allBudgets.first()
        if (budgets.isEmpty()) return
        val expenses = repository.allExpenses.first()
        val categories = repository.allCategories.first().associateBy { it.id }
        val sym = currentSettings.currencySymbol
        val isBn = currentSettings.language == "bn"

        for (budget in budgets) {
            if (budget.amount <= 0.0) continue
            val spent = expenses.filter { exp ->
                val inPeriod = exp.expenseDate >= budget.periodStart && exp.expenseDate <= budget.periodEnd
                val matchesCat = budget.budgetType == "monthly" || exp.categoryId == budget.categoryId
                inPeriod && matchesCat
            }.sumOf { it.amount }

            val pct = ((spent / budget.amount) * 100).toInt()
            val label = if (budget.budgetType == "monthly") {
                if (isBn) "মাসিক বাজেট" else "Monthly Budget"
            } else {
                categories[budget.categoryId]?.name ?: if (isBn) "ক্যাটাগরি বাজেট" else "Category Budget"
            }

            if (pct > 100) {
                val dedupeKey = "budget_${budget.id}_exceeded_${budget.periodStart}"
                val title = if (isBn) "বাজেট সীমা অতিক্রম করেছে!" else "Budget Limit Exceeded"
                val msg = if (isBn) {
                    "$label-এ ${AppFormatters.formatAmount(spent, sym, false)} খরচ হয়েছে ($pct% — সীমা ${AppFormatters.formatAmount(budget.amount, sym, false)})।"
                } else {
                    "$label reached $pct% (${AppFormatters.formatAmount(spent, sym, false)} / ${AppFormatters.formatAmount(budget.amount, sym, false)})."
                }
                val inserted = repository.insertNotificationIfNew(title, msg, "budget_exceeded", dedupeKey)
                if (inserted) {
                    NotificationHelper.showSystemNotification(
                        context = appContext,
                        channelId = NotificationHelper.CHANNEL_BUDGET_ALERTS,
                        notificationId = budget.id.toInt() + 1000,
                        title = title,
                        message = msg
                    )
                }
            } else if (pct >= budget.warningThreshold) {
                val dedupeKey = "budget_${budget.id}_warn_${budget.warningThreshold}_${budget.periodStart}"
                val title = if (isBn) "বাজেট সতর্কতা ($pct%)" else "Budget Alert ($pct% Used)"
                val msg = if (isBn) {
                    "$label বাজেটের $pct% ব্যবহার হয়ে গেছে (${AppFormatters.formatAmount(spent, sym, false)})।"
                } else {
                    "$label has reached $pct% of your ${AppFormatters.formatAmount(budget.amount, sym, false)} limit."
                }
                val inserted = repository.insertNotificationIfNew(title, msg, "budget_warning", dedupeKey)
                if (inserted) {
                    NotificationHelper.showSystemNotification(
                        context = appContext,
                        channelId = NotificationHelper.CHANNEL_BUDGET_ALERTS,
                        notificationId = budget.id.toInt() + 2000,
                        title = title,
                        message = msg
                    )
                }
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val isBn = settings.value.language == "bn"
            val title = if (isBn) "Bikash Hisab নোটিফিকেশন চালু আছে" else "Notifications Active"
            val message = if (isBn) {
                "বাজেট সতর্কতা ও দৈনিক খরচের রিমাইন্ডার সঠিকভাবে কাজ করছে।"
            } else {
                "Budget alerts and daily expense reminders are working properly."
            }
            repository.insertNotificationIfNew(title, message, "system")
            NotificationHelper.showSystemNotification(
                context = appContext,
                channelId = NotificationHelper.CHANNEL_BUDGET_ALERTS,
                notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                title = title,
                message = message
            )
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch { repository.deleteNotificationById(id) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch { repository.clearAllNotifications() }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        userPreferences.updateNotificationsEnabled(enabled)
        if (!enabled) {
            NotificationHelper.cancelDailyReminder(appContext)
        } else if (settings.value.dailyReminderEnabled) {
            NotificationHelper.scheduleDailyReminder(
                appContext,
                settings.value.reminderHour,
                settings.value.reminderMinute
            )
        }
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        userPreferences.updateBudgetAlertsEnabled(enabled)
    }

    fun setDailyReminder(enabled: Boolean, hour: Int = settings.value.reminderHour, minute: Int = settings.value.reminderMinute) {
        userPreferences.updateDailyReminder(enabled, hour, minute)
        if (enabled && settings.value.notificationsEnabled) {
            NotificationHelper.scheduleDailyReminder(appContext, hour, minute)
        } else {
            NotificationHelper.cancelDailyReminder(appContext)
        }
    }

    // Settings actions
    fun setCurrency(code: String, symbol: String) {
        userPreferences.updateCurrency(code, symbol)
        scheduleAutoBackup()
    }

    fun setLanguage(lang: String) {
        userPreferences.updateLanguage(lang)
    }

    fun setVoiceFeedbackEnabled(enabled: Boolean) {
        userPreferences.updateVoiceFeedbackEnabled(enabled)
        if (!enabled) {
            voiceAnnouncer.stop()
        } else {
            voiceAnnouncer.warmUp()
        }
    }

    fun setAiVoiceName(voiceName: String) {
        userPreferences.updateAiVoiceName(voiceName)
        if (settings.value.voiceFeedbackEnabled) {
            voiceAnnouncer.speak(
                message = "আরে বস, আমি বেবী! এখন থেকে এই ভয়েসে তোমার সাথে কথা বলবো।",
                voiceName = voiceName
            )
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        userPreferences.updateWakeWordEnabled(enabled)
    }

    fun testVoiceFeedback() {
        voiceAnnouncer.speak(
            message = "আরে বস, আমি বেবী! আজকে কী খরচ অ্যাড করবো নাকি কোনো হিসাব বলবো?",
            voiceName = settings.value.aiVoiceName
        )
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
            scheduleAutoBackup()
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            scheduleAutoBackup()
        }
    }

    // Google Sign-In & Cloud Backup Actions
    private fun scheduleAutoBackup() {
        val currentUser = try {
            authManager.currentUser()
        } catch (_: Exception) {
            null
        } ?: return

        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(650L)
            val stillSignedIn = try {
                authManager.currentUser() != null
            } catch (_: Exception) {
                false
            }
            if (!stillSignedIn || currentUser.uid.isBlank()) return@launch

            _authUiState.value = _authUiState.value.copy(isAutoBackingUp = true)
            try {
                val result = syncMutex.withLock {
                    val latestExpenses = repository.allExpenses.first()
                    val latestBudgets = repository.allBudgets.first()
                    cloudSyncRepository.backupToCloud(
                        expenses = latestExpenses,
                        budgets = latestBudgets,
                        currencyCode = settings.value.currencyCode
                    )
                }
                result.onSuccess { summary ->
                    _authUiState.value = _authUiState.value.copy(
                        isAutoBackingUp = false,
                        lastSyncedMillis = summary.lastSyncedMillis
                    )
                }.onFailure { err ->
                    Log.w(VM_TAG, "Automatic Gmail backup deferred/failed: ${err.message}")
                    _authUiState.value = _authUiState.value.copy(isAutoBackingUp = false)
                }
            } catch (e: CancellationException) {
                _authUiState.value = _authUiState.value.copy(isAutoBackingUp = false)
                throw e
            } catch (e: Exception) {
                Log.w(VM_TAG, "Automatic Gmail backup error: ${e.message}")
                _authUiState.value = _authUiState.value.copy(isAutoBackingUp = false)
            }
        }
    }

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
                    profileRes.onFailure { err ->
                        Log.w(VM_TAG, "Cloud profile sync skipped after sign-in: ${err.message}")
                    }
                    val lastSync = profileRes.getOrNull()
                    val lang = settings.value.language
                    val msg = if (lang == "bn") {
                        "${user.email ?: user.displayName ?: "Gmail"} দিয়ে লগইন সফল হয়েছে (অটো ব্যাকআপ চালু)"
                    } else {
                        "Signed in as ${user.email ?: user.displayName ?: "Google user"} (Auto-backup ON)"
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
        autoBackupJob?.cancel()
        viewModelScope.launch {
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                isAutoBackingUp = false,
                statusMessage = null,
                isError = false
            )
            val result = syncMutex.withLock {
                val latestExpenses = repository.allExpenses.first()
                val latestBudgets = repository.allBudgets.first()
                cloudSyncRepository.backupToCloud(
                    expenses = latestExpenses,
                    budgets = latestBudgets,
                    currencyCode = settings.value.currencyCode
                )
            }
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
        autoBackupJob?.cancel()
        viewModelScope.launch {
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                isAutoBackingUp = false,
                statusMessage = null,
                isError = false
            )
            val result = syncMutex.withLock {
                cloudSyncRepository.restoreFromCloud()
            }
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
        autoBackupJob?.cancel()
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

    override fun onCleared() {
        voiceAnnouncer.shutdown()
        super.onCleared()
    }
}
