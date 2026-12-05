package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.RecurringEntity
import com.example.data.preferences.AiChatTurn
import com.example.data.preferences.AiMemoryStore
import com.example.data.preferences.AppSettings
import com.example.data.preferences.UserPreferences
import com.example.data.remote.AiFriendResponse
import com.example.data.remote.AiFriendService
import com.example.data.remote.FirestoreCloudSyncRepository
import com.example.data.remote.GeminiLiveContextSnapshot
import com.example.data.remote.GeminiLiveSessionManager
import com.example.data.remote.GeminiLiveUiState
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.fetchAppCheckToken
import com.example.data.remote.isAppCheckErrorMessage
import com.example.data.remote.recoverAppCheckOnInvalidToken
import com.example.data.repository.ExpenseRepository
import com.example.util.AiVoiceCatalog
import com.example.util.AppFormatters
import com.example.util.BengaliVoiceEngine
import com.example.util.NotificationHelper
import com.example.util.ReceiptImageHelper
import com.google.firebase.ai.type.FunctionCallPart
import com.google.firebase.ai.type.FunctionResponsePart
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

private const val VM_TAG = "ExpenseViewModel"

data class AuthUiState(
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val isAutoBackingUp: Boolean = false,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

data class AiFriendUiState(
    val isThinking: Boolean = false,
    val isListening: Boolean = false,
    val liveUserTranscript: String = "",
    val currentEmotion: String = "warm",
    val errorMessage: String? = null,
    val conversationHistory: List<AiChatTurn> = emptyList(),
    val learnedFacts: List<String> = emptyList(),
    val autoListenNonce: Int = 0
)

data class AiConnectionUiState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val isManualMode: Boolean = false,
    val sourceLabel: String = "",
    val errorMessage: String? = null
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.getDatabase(application)
    private val repository = ExpenseRepository(database)
    private val userPreferences = UserPreferences(application)
    private val aiMemoryStore = AiMemoryStore(application)
    private val aiFriendService = AiFriendService()
    private val voiceEngine = BengaliVoiceEngine(application)
    private val geminiLiveManager = GeminiLiveSessionManager(application)
    private val authManager = GoogleAuthManager()
    private val cloudSyncRepository = FirestoreCloudSyncRepository(application)
    private val syncMutex = Mutex()
    private var autoBackupJob: Job? = null
    private var aiChatJob: Job? = null
    private var aiConnectJob: Job? = null
    private var lastAutoConnectAttemptMs: Long = 0L
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var pendingLiveActionBadge: String? = null

    val settings: StateFlow<AppSettings> = userPreferences.settings

    val authUser: StateFlow<FirebaseUser?> = authManager.observeAuthState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), authManager.currentUser())

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _aiConnectionState = MutableStateFlow(
        AiConnectionUiState(isManualMode = userPreferences.settings.value.manualAiApiKey.isNotBlank())
    )
    val aiConnectionState: StateFlow<AiConnectionUiState> = _aiConnectionState.asStateFlow()

    private val _aiFriendUiState = MutableStateFlow(
        aiMemoryStore.load().let { snapshot ->
            AiFriendUiState(
                currentEmotion = snapshot.recentMood,
                conversationHistory = snapshot.history,
                learnedFacts = snapshot.learnedFacts
            )
        }
    )
    val aiFriendUiState: StateFlow<AiFriendUiState> = _aiFriendUiState.asStateFlow()

    val isAiSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val isAiSynthesizing: StateFlow<Boolean> = voiceEngine.isSynthesizing
    val aiSpeechLevel: StateFlow<Float> = voiceEngine.speechLevel
    val aiVoiceError: StateFlow<String?> = voiceEngine.lastVoiceError
    val activeVoiceEngineLabel: StateFlow<String> = voiceEngine.activeVoiceEngineLabel
    val geminiLiveState: StateFlow<GeminiLiveUiState> = geminiLiveManager.uiState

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
    var showNotificationsDialog = MutableStateFlow(false)
    var previewPhotoPath = MutableStateFlow<String?>(null)
    var showAiFriendDialog = MutableStateFlow(false)
    var isAiFriendMinimized = MutableStateFlow(false)

    init {
        NotificationHelper.ensureNotificationChannels(appContext)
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
        viewModelScope.launch {
            var lastUid: String? = null
            authManager.observeAuthState().collect { user ->
                val uid = user?.uid
                if (uid != null && uid != lastUid) {
                    lastUid = uid
                    ensureAiConnectedIfNeeded(forceRefreshAppCheck = true)
                } else if (uid == null) {
                    lastUid = null
                }
            }
        }
        registerNetworkAutoReconnect()
        connectAiAutomatically()
    }

    private fun registerNetworkAutoReconnect() {
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    viewModelScope.launch {
                        delay(500L)
                        if (!_aiConnectionState.value.isConnected && !_aiConnectionState.value.isConnecting) {
                            connectAiAutomatically(forceRefreshAppCheck = true)
                        }
                    }
                }
            }
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        } catch (e: Exception) {
            Log.w(VM_TAG, "Network auto-reconnect observer unavailable: ${e.message}")
        }
    }

    fun ensureAiConnectedIfNeeded(forceRefreshAppCheck: Boolean = false) {
        val state = _aiConnectionState.value
        if (state.isConnected || state.isConnecting) return
        val now = System.currentTimeMillis()
        if (now - lastAutoConnectAttemptMs < 3_000L) return
        connectAiAutomatically(forceRefreshAppCheck = forceRefreshAppCheck)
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

    fun setTheme(isDark: Boolean, isSystem: Boolean) {
        userPreferences.updateTheme(isDark, isSystem)
    }

    fun toggleTheme() {
        userPreferences.toggleTheme()
    }

    fun setAppHeaderTitle(newTitle: String) {
        userPreferences.updateAppHeaderTitle(newTitle)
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
            clearAiMemory()
            scheduleAutoBackup()
        }
    }

    // AI API Connection (Automatic Google AI via Firebase AI Logic + Manual API Key Fallback)
    fun connectAiAutomatically(
        forceRefreshAppCheck: Boolean = false,
        preferAutoGoogleAi: Boolean = false
    ) {
        lastAutoConnectAttemptMs = System.currentTimeMillis()
        aiConnectJob?.cancel()
        aiConnectJob = viewModelScope.launch {
            if (preferAutoGoogleAi && settings.value.manualAiApiKey.isNotBlank()) {
                userPreferences.updateManualAiApiKey("")
            }
            val savedManualKey = if (preferAutoGoogleAi) "" else settings.value.manualAiApiKey.trim()
            _aiConnectionState.value = _aiConnectionState.value.copy(
                isConnecting = true,
                errorMessage = null
            )

            // 1. If a manual key was previously saved, try it first; if it fails, auto-fallback to Google AI.
            if (savedManualKey.isNotEmpty()) {
                val manualResult = aiFriendService.verifyConnection(savedManualKey)
                if (manualResult.isSuccess) {
                    _aiConnectionState.value = AiConnectionUiState(
                        isConnected = true,
                        isConnecting = false,
                        isManualMode = true,
                        sourceLabel = manualResult.getOrDefault("Manual API"),
                        errorMessage = null
                    )
                    return@launch
                }
            }

            // 2. Automatic Google AI connection (AI Studio / Firebase AI Logic) with smooth warm-up retries.
            val retryDelaysMs = listOf(0L, 1_800L, 3_500L)
            var lastError: Throwable? = null

            for ((attemptIndex, backoffMs) in retryDelaysMs.withIndex()) {
                if (backoffMs > 0L) {
                    delay(backoffMs)
                }
                val shouldForceRefresh = forceRefreshAppCheck || attemptIndex > 0
                val tokenResult = fetchAppCheckToken(forceRefresh = shouldForceRefresh)
                if (tokenResult.isFailure) {
                    lastError = tokenResult.exceptionOrNull()
                    if (attemptIndex == 0) {
                        recoverAppCheckOnInvalidToken(appContext)
                        continue
                    }
                }

                val verifyResult = aiFriendService.verifyConnection("")
                if (verifyResult.isSuccess) {
                    if (savedManualKey.isNotEmpty()) {
                        userPreferences.updateManualAiApiKey("")
                    }
                    _aiConnectionState.value = AiConnectionUiState(
                        isConnected = true,
                        isConnecting = false,
                        isManualMode = false,
                        sourceLabel = verifyResult.getOrDefault("Google AI (Auto)"),
                        errorMessage = null
                    )
                    return@launch
                }

                lastError = verifyResult.exceptionOrNull()
                if (isAppCheckErrorMessage(lastError?.message)) {
                    recoverAppCheckOnInvalidToken(appContext)
                }
            }

            val rawMsg = lastError?.localizedMessage ?: "Connection failed"
            val isAppCheckErr = isAppCheckErrorMessage(rawMsg)
            val friendlyMsg = if (isAppCheckErr) {
                "$rawMsg — নিচে আপনার Gemini API Key দিয়ে ম্যানুয়ালি কানেক্ট করতে পারেন।"
            } else {
                rawMsg
            }
            _aiConnectionState.value = AiConnectionUiState(
                isConnected = false,
                isConnecting = false,
                isManualMode = false,
                sourceLabel = "",
                errorMessage = friendlyMsg
            )
        }
    }

    fun connectManualAiApiKey(rawKey: String) {
        val cleanKey = rawKey.trim()
        if (cleanKey.isBlank()) {
            _aiConnectionState.value = _aiConnectionState.value.copy(
                errorMessage = "অনুগ্রহ করে সঠিক Gemini API Key দিন"
            )
            return
        }
        aiConnectJob?.cancel()
        aiConnectJob = viewModelScope.launch {
            _aiConnectionState.value = _aiConnectionState.value.copy(
                isConnecting = true,
                errorMessage = null
            )
            val result = aiFriendService.verifyConnection(cleanKey)
            result.fold(
                onSuccess = { label ->
                    userPreferences.updateManualAiApiKey(cleanKey)
                    _aiConnectionState.value = AiConnectionUiState(
                        isConnected = true,
                        isConnecting = false,
                        isManualMode = true,
                        sourceLabel = label,
                        errorMessage = null
                    )
                },
                onFailure = { err ->
                    _aiConnectionState.value = _aiConnectionState.value.copy(
                        isConnected = false,
                        isConnecting = false,
                        errorMessage = "API Key ভেরিফাই হয়নি: ${err.localizedMessage ?: "সঠিক Key দিন"}"
                    )
                }
            )
        }
    }

    fun clearManualAiApiKey() {
        userPreferences.updateManualAiApiKey("")
        connectAiAutomatically()
    }

    // AI Friend, Persistent Memory, Gemini Live API & Multi-Voice Actions
    fun openAiFriendDialog() {
        val wasAlreadyOpenMinimized = showAiFriendDialog.value && isAiFriendMinimized.value
        showAiFriendDialog.value = true
        isAiFriendMinimized.value = !wasAlreadyOpenMinimized
        voiceEngine.clearError()
        geminiLiveManager.clearError()
        val current = _aiFriendUiState.value
        _aiFriendUiState.value = current.copy(
            errorMessage = null,
            liveUserTranscript = ""
        )
        if (!_aiConnectionState.value.isConnected && !_aiConnectionState.value.isConnecting) {
            connectAiAutomatically()
        }
    }

    fun minimizeAiFriendDialog() {
        if (showAiFriendDialog.value) {
            isAiFriendMinimized.value = true
        }
    }

    fun expandAiFriendDialog() {
        if (showAiFriendDialog.value) {
            isAiFriendMinimized.value = false
        }
    }

    fun closeAiFriendDialog() {
        showAiFriendDialog.value = false
        isAiFriendMinimized.value = false
        geminiLiveManager.stop()
        voiceEngine.stop()
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isListening = false,
            liveUserTranscript = ""
        )
    }

    fun startGeminiLiveCall() {
        voiceEngine.stop()
        aiChatJob?.cancel()
        geminiLiveManager.clearError()
        pendingLiveActionBadge = null
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isThinking = false,
            isListening = false,
            liveUserTranscript = "",
            errorMessage = null
        )

        viewModelScope.launch {
            val currentSettings = settings.value
            val expenses = repository.allExpenses.first()
            val categories = repository.allCategories.first()
            val budgets = repository.allBudgets.first()
            val snapshot = GeminiLiveContextSnapshot(
                voiceId = currentSettings.aiVoiceName,
                todayDate = AppFormatters.getTodayDate(),
                currencySymbol = currentSettings.currencySymbol,
                currencyCode = currentSettings.currencyCode,
                categories = categories,
                expenses = expenses,
                budgets = budgets,
                history = _aiFriendUiState.value.conversationHistory,
                learnedFacts = _aiFriendUiState.value.learnedFacts
            )

            geminiLiveManager.startLiveSession(
                snapshot = snapshot,
                onToolCall = { call -> executeGeminiLiveToolCall(call) },
                onUserTurnCompleted = { userText ->
                    appendLiveChatTurn(isUser = true, text = userText)
                },
                onAiTurnCompleted = { aiText ->
                    val badge = pendingLiveActionBadge
                    pendingLiveActionBadge = null
                    appendLiveChatTurn(isUser = false, text = aiText, actionBadge = badge)
                },
                onConnected = {
                    if (!_aiConnectionState.value.isConnected) {
                        _aiConnectionState.value = _aiConnectionState.value.copy(
                            isConnected = true,
                            isConnecting = false,
                            isManualMode = false,
                            sourceLabel = "Gemini Live API",
                            errorMessage = null
                        )
                    }
                }
            )
        }
    }

    fun stopGeminiLiveCall() {
        geminiLiveManager.stop()
    }

    fun toggleGeminiLiveCall() {
        if (geminiLiveState.value.isActive) {
            stopGeminiLiveCall()
        } else {
            startGeminiLiveCall()
        }
    }

    private fun appendLiveChatTurn(
        isUser: Boolean,
        text: String,
        actionBadge: String? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val existing = _aiFriendUiState.value.conversationHistory
        val last = existing.lastOrNull()
        if (last != null && last.isUser == isUser && last.text == clean) return

        val turn = AiChatTurn(
            isUser = isUser,
            text = clean,
            emotion = "warm",
            actionBadge = actionBadge
        )
        val updated = (existing + turn).takeLast(48)
        aiMemoryStore.saveHistory(updated, _aiFriendUiState.value.currentEmotion)
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            conversationHistory = updated
        )
    }

    private fun executeGeminiLiveToolCall(call: FunctionCallPart): FunctionResponsePart {
        return runBlocking(Dispatchers.IO) {
            val currentSettings = settings.value
            val sym = currentSettings.currencySymbol
            val categories = repository.allCategories.first()
            val validCatIds = categories.map { it.id }.toSet()

            when (call.name) {
                "add_expense" -> {
                    val amount = call.args["amount"]?.jsonPrimitive?.doubleOrNull
                        ?: call.args["amount"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                        ?: 0.0
                    if (amount <= 0.0) {
                        return@runBlocking FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "error")
                                put("message", "Amount must be greater than zero")
                            },
                            id = call.id
                        )
                    }
                    val desc = call.args["description"]?.jsonPrimitive?.contentOrNull?.trim()
                        .orEmpty()
                        .ifBlank { "Daily Expense" }
                    val rawCat = call.args["categoryId"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val safeCatId = if (rawCat in validCatIds) rawCat else "other"
                    val paymentMethod = call.args["paymentMethod"]?.jsonPrimitive?.contentOrNull?.trim()
                        .orEmpty()
                        .ifBlank { "Cash" }
                    val rawDate = call.args["expenseDate"]?.jsonPrimitive?.contentOrNull?.trim()
                    val safeDate = rawDate?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
                        ?: AppFormatters.getTodayDate()

                    repository.insertExpense(
                        ExpenseEntity(
                            amount = amount,
                            currency = currentSettings.currencyCode,
                            categoryId = safeCatId,
                            subcategoryId = null,
                            description = desc,
                            expenseDate = safeDate,
                            expenseTime = AppFormatters.getCurrentTime(),
                            paymentMethod = paymentMethod,
                            notes = "Gemini Live Voice"
                        )
                    )
                    checkBudgetThresholdsAndNotify()
                    scheduleAutoBackup()
                    pendingLiveActionBadge = "সেভ হয়েছে: $desc ($sym${amount.toInt()})"
                    FunctionResponsePart(
                        name = call.name,
                        response = buildJsonObject {
                            put("status", "success")
                            put("description", desc)
                            put("amount", amount)
                            put("categoryId", safeCatId)
                            put("currency", sym)
                        },
                        id = call.id
                    )
                }

                "add_budget" -> {
                    val amount = call.args["amount"]?.jsonPrimitive?.doubleOrNull
                        ?: call.args["amount"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                        ?: 0.0
                    if (amount <= 0.0) {
                        return@runBlocking FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "error")
                                put("message", "Budget amount must be positive")
                            },
                            id = call.id
                        )
                    }
                    val rawType = call.args["budgetType"]?.jsonPrimitive?.contentOrNull?.lowercase() ?: "monthly"
                    val rawCat = call.args["categoryId"]?.jsonPrimitive?.contentOrNull?.takeIf { it in validCatIds }
                    val finalType = if (rawType == "category" && rawCat != null) "category" else "monthly"
                    val bounds = AppFormatters.getDateBounds("this_month")
                    repository.insertBudget(
                        BudgetEntity(
                            budgetType = finalType,
                            categoryId = if (finalType == "category") rawCat else null,
                            amount = amount,
                            periodStart = bounds.startDate,
                            periodEnd = bounds.endDate,
                            warningThreshold = 80
                        )
                    )
                    checkBudgetThresholdsAndNotify()
                    scheduleAutoBackup()
                    pendingLiveActionBadge = "বাজেট সেট হয়েছে: $sym${amount.toInt()}"
                    FunctionResponsePart(
                        name = call.name,
                        response = buildJsonObject {
                            put("status", "success")
                            put("budgetType", finalType)
                            put("amount", amount)
                        },
                        id = call.id
                    )
                }

                "delete_last_expense" -> {
                    val latest = repository.allExpenses.first().firstOrNull()
                    if (latest == null) {
                        FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "empty")
                                put("message", "No expense found to delete")
                            },
                            id = call.id
                        )
                    } else {
                        repository.deleteExpenseById(latest.id)
                        scheduleAutoBackup()
                        pendingLiveActionBadge = "মুছে ফেলা হয়েছে: ${latest.description} ($sym${latest.amount.toInt()})"
                        FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "success")
                                put("deletedDescription", latest.description)
                                put("deletedAmount", latest.amount)
                            },
                            id = call.id
                        )
                    }
                }

                "navigate_tab" -> {
                    val tab = call.args["tab"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
                    val allowed = setOf("dashboard", "transactions", "reports", "budgets", "categories", "recurring", "settings")
                    if (tab in allowed) {
                        setTab(tab)
                        pendingLiveActionBadge = "খোলা হয়েছে: $tab"
                        FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "success")
                                put("tab", tab)
                            },
                            id = call.id
                        )
                    } else {
                        FunctionResponsePart(
                            name = call.name,
                            response = buildJsonObject {
                                put("status", "error")
                                put("message", "Unknown tab: $tab")
                            },
                            id = call.id
                        )
                    }
                }

                else -> FunctionResponsePart(
                    name = call.name,
                    response = buildJsonObject {
                        put("status", "error")
                        put("message", "Unsupported function: ${call.name}")
                    },
                    id = call.id
                )
            }
        }
    }

    fun setAiListening(listening: Boolean) {
        _aiFriendUiState.value = _aiFriendUiState.value.copy(isListening = listening)
    }

    fun updateLiveUserTranscript(partial: String) {
        _aiFriendUiState.value = _aiFriendUiState.value.copy(liveUserTranscript = partial)
    }

    fun stopAiVoice() {
        voiceEngine.stop()
    }

    fun clearAiError() {
        voiceEngine.clearError()
        geminiLiveManager.clearError()
        _aiFriendUiState.value = _aiFriendUiState.value.copy(errorMessage = null)
    }

    fun setVoiceFeedbackEnabled(enabled: Boolean) {
        userPreferences.updateVoiceFeedbackEnabled(enabled)
        if (!enabled) voiceEngine.stop()
    }

    fun setAiVoiceName(voiceId: String) {
        val previousVoice = settings.value.aiVoiceName
        userPreferences.updateAiVoiceName(voiceId)
        if (geminiLiveState.value.isActive && !previousVoice.equals(voiceId, ignoreCase = true)) {
            startGeminiLiveCall()
        }
    }

    fun previewAiVoice(voiceId: String) {
        if (geminiLiveState.value.isActive) return
        val voice = AiVoiceCatalog.findById(voiceId)
        voiceEngine.speak(
            text = voice.sampleLineBn,
            voiceId = voice.id,
            styleHint = voice.vocalDirectionEn,
            manualApiKey = settings.value.manualAiApiKey
        )
    }

    fun replayAiMessage(text: String, emotion: String = "warm") {
        if (geminiLiveState.value.isActive) return
        val voiceId = settings.value.aiVoiceName
        voiceEngine.speak(
            text = text,
            voiceId = voiceId,
            styleHint = emotionToStyleHint(emotion),
            manualApiKey = settings.value.manualAiApiKey
        )
    }

    fun removeLearnedFact(fact: String) {
        val updated = aiMemoryStore.removeFact(_aiFriendUiState.value.learnedFacts, fact)
        _aiFriendUiState.value = _aiFriendUiState.value.copy(learnedFacts = updated)
    }

    fun clearAiMemory() {
        aiMemoryStore.clearAll()
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            conversationHistory = emptyList(),
            learnedFacts = emptyList(),
            currentEmotion = "warm"
        )
    }

    fun sendAiFriendMessage(rawMessage: String) {
        val userText = rawMessage.trim()
        if (userText.isEmpty()) return

        if (geminiLiveState.value.isConnected) {
            appendLiveChatTurn(isUser = true, text = userText)
            if (geminiLiveManager.sendTextIntoLiveSession(userText)) {
                return
            }
        }

        voiceEngine.stop()
        aiChatJob?.cancel()

        val userTurn = AiChatTurn(isUser = true, text = userText)
        val updatedHistory = (_aiFriendUiState.value.conversationHistory + userTurn).takeLast(48)
        aiMemoryStore.saveHistory(updatedHistory)

        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isThinking = true,
            isListening = false,
            liveUserTranscript = "",
            errorMessage = null,
            conversationHistory = updatedHistory
        )

        aiChatJob = viewModelScope.launch {
            val currentSettings = settings.value
            val activeVoice = AiVoiceCatalog.findById(currentSettings.aiVoiceName)
            val expenses = repository.allExpenses.first()
            val categories = repository.allCategories.first()
            val budgets = repository.allBudgets.first()
            val currentFacts = _aiFriendUiState.value.learnedFacts

            var result = aiFriendService.chat(
                userMessage = userText,
                voicePersonaGender = activeVoice.gender.key,
                voicePersonaName = activeVoice.displayNameBn,
                todayDate = AppFormatters.getTodayDate(),
                currencySymbol = currentSettings.currencySymbol,
                currencyCode = currentSettings.currencyCode,
                categories = categories,
                expenses = expenses,
                budgets = budgets,
                history = updatedHistory.dropLast(1),
                learnedFacts = currentFacts,
                manualApiKey = currentSettings.manualAiApiKey
            )

            if (result.isFailure &&
                currentSettings.manualAiApiKey.isBlank() &&
                isAppCheckErrorMessage(result.exceptionOrNull()?.message)
            ) {
                recoverAppCheckOnInvalidToken(appContext)
                fetchAppCheckToken(forceRefresh = true)
                result = aiFriendService.chat(
                    userMessage = userText,
                    voicePersonaGender = activeVoice.gender.key,
                    voicePersonaName = activeVoice.displayNameBn,
                    todayDate = AppFormatters.getTodayDate(),
                    currencySymbol = currentSettings.currencySymbol,
                    currencyCode = currentSettings.currencyCode,
                    categories = categories,
                    expenses = expenses,
                    budgets = budgets,
                    history = updatedHistory.dropLast(1),
                    learnedFacts = currentFacts,
                    manualApiKey = ""
                )
            }

            result.fold(
                onSuccess = { response ->
                    if (!_aiConnectionState.value.isConnected) {
                        _aiConnectionState.value = _aiConnectionState.value.copy(
                            isConnected = true,
                            isConnecting = false,
                            isManualMode = currentSettings.manualAiApiKey.isNotBlank(),
                            sourceLabel = if (currentSettings.manualAiApiKey.isNotBlank()) "Manual API" else "Firebase AI Logic",
                            errorMessage = null
                        )
                    }
                    val mergedFacts = aiMemoryStore.mergeLearnedFacts(currentFacts, response.learnedFacts)
                    val actionBadge = executeAiAction(response, categories, expenses, currentSettings.currencySymbol)

                    val aiTurn = AiChatTurn(
                        isUser = false,
                        text = response.replyText,
                        emotion = response.detectedEmotion,
                        actionBadge = actionBadge
                    )
                    val finalHistory = (_aiFriendUiState.value.conversationHistory + aiTurn).takeLast(48)
                    aiMemoryStore.saveHistory(finalHistory, response.detectedEmotion)

                    _aiFriendUiState.value = _aiFriendUiState.value.copy(
                        isThinking = false,
                        currentEmotion = response.detectedEmotion,
                        conversationHistory = finalHistory,
                        learnedFacts = mergedFacts,
                        errorMessage = null
                    )

                    if (settings.value.voiceFeedbackEnabled) {
                        voiceEngine.speak(
                            text = response.replyText,
                            voiceId = activeVoice.id,
                            styleHint = response.voiceStyleHint,
                            manualApiKey = currentSettings.manualAiApiKey,
                            onComplete = {
                                if (showAiFriendDialog.value && response.shouldKeepListening) {
                                    _aiFriendUiState.value = _aiFriendUiState.value.copy(
                                        autoListenNonce = _aiFriendUiState.value.autoListenNonce + 1
                                    )
                                }
                            }
                        )
                    } else if (showAiFriendDialog.value && response.shouldKeepListening) {
                        _aiFriendUiState.value = _aiFriendUiState.value.copy(
                            autoListenNonce = _aiFriendUiState.value.autoListenNonce + 1
                        )
                    }
                },
                onFailure = { err ->
                    Log.e(VM_TAG, "AI Friend error", err)
                    _aiConnectionState.value = _aiConnectionState.value.copy(
                        isConnected = false,
                        isConnecting = false,
                        errorMessage = err.localizedMessage
                    )
                    _aiFriendUiState.value = _aiFriendUiState.value.copy(
                        isThinking = false,
                        errorMessage = "বস, কানেক্ট করা যায়নি: ${err.localizedMessage ?: "নেটওয়ার্ক চেক করুন বা সেটিংস থেকে Connect চাপুন"}"
                    )
                }
            )
        }
    }

    private suspend fun executeAiAction(
        response: AiFriendResponse,
        categories: List<CategoryEntity>,
        expenses: List<ExpenseEntity>,
        currencySymbol: String
    ): String? {
        return when (response.actionType) {
            "ADD_EXPENSES" -> {
                if (response.expenses.isEmpty()) return null
                val today = AppFormatters.getTodayDate()
                val nowTime = AppFormatters.getCurrentTime()
                val validCategoryIds = categories.map { it.id }.toSet()
                var totalAdded = 0.0
                for (item in response.expenses) {
                    val safeCatId = if (item.categoryId in validCategoryIds) item.categoryId else "other"
                    val expDate = item.expenseDate?.takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: today
                    repository.insertExpense(
                        ExpenseEntity(
                            amount = item.amount,
                            currency = settings.value.currencyCode,
                            categoryId = safeCatId,
                            subcategoryId = null,
                            description = item.description,
                            expenseDate = expDate,
                            expenseTime = nowTime,
                            paymentMethod = item.paymentMethod.ifBlank { "Cash" },
                            notes = item.notes
                        )
                    )
                    totalAdded += item.amount
                }
                checkBudgetThresholdsAndNotify()
                scheduleAutoBackup()
                "সেভ হয়েছে: ${response.expenses.size}টি খরচ ($currencySymbol${totalAdded.toInt()})"
            }

            "DELETE_LAST_EXPENSE" -> {
                val latest = expenses.firstOrNull() ?: return null
                repository.deleteExpenseById(latest.id)
                scheduleAutoBackup()
                "মুছে ফেলা হয়েছে: ${latest.description} ($currencySymbol${latest.amount.toInt()})"
            }

            "ADD_BUDGET" -> {
                val b = response.budget ?: return null
                val bounds = AppFormatters.getDateBounds("this_month")
                repository.insertBudget(
                    BudgetEntity(
                        budgetType = if (b.budgetType == "category" && !b.categoryId.isNullOrBlank()) "category" else "monthly",
                        categoryId = if (b.budgetType == "category") b.categoryId else null,
                        amount = b.amount,
                        periodStart = bounds.startDate,
                        periodEnd = bounds.endDate,
                        warningThreshold = 80
                    )
                )
                checkBudgetThresholdsAndNotify()
                scheduleAutoBackup()
                "বাজেট সেট হয়েছে: $currencySymbol${b.amount.toInt()}"
            }

            "ADD_CATEGORY" -> {
                val c = response.category ?: return null
                val slug = "custom_${System.currentTimeMillis()}"
                repository.insertCategory(
                    CategoryEntity(
                        id = slug,
                        name = c.name,
                        nameBn = c.nameBn,
                        icon = "Category",
                        colorHex = c.colorHex,
                        subcategoriesJson = "[]",
                        isDefault = false
                    )
                )
                "নতুন ক্যাটাগরি: ${c.nameBn}"
            }

            "ADD_RECURRING" -> {
                val r = response.recurring ?: return null
                repository.insertRecurring(
                    RecurringEntity(
                        title = r.title,
                        amount = r.amount,
                        categoryId = r.categoryId,
                        paymentMethod = "Bank Transfer",
                        frequency = "monthly",
                        dayOfMonth = r.dayOfMonth,
                        notes = null
                    )
                )
                "নিয়মিত বিল যোগ হয়েছে: ${r.title}"
            }

            "NAVIGATE_TAB" -> {
                val tab = response.targetTab?.lowercase() ?: return null
                val allowed = setOf("dashboard", "transactions", "reports", "budgets", "categories", "recurring", "settings")
                if (tab in allowed) {
                    setTab(tab)
                    "খোলা হয়েছে: $tab"
                } else null
            }

            "SET_THEME" -> {
                when (response.themeMode?.lowercase()) {
                    "dark" -> {
                        setTheme(isDark = true, isSystem = false)
                        "ডার্ক মোড চালু হয়েছে"
                    }
                    "light" -> {
                        setTheme(isDark = false, isSystem = false)
                        "লাইট মোড চালু হয়েছে"
                    }
                    else -> null
                }
            }

            "SET_LANGUAGE" -> {
                val lang = response.languageCode?.lowercase()
                if (lang in setOf("bn", "en", "hi")) {
                    setLanguage(lang!!)
                    "ভাষা বদলানো হয়েছে"
                } else null
            }

            "BACKUP_CLOUD" -> {
                if (authManager.currentUser() != null) {
                    backupToCloud()
                    "ক্লাউড ব্যাকআপ শুরু হয়েছে"
                } else {
                    "ক্লাউড ব্যাকআপের জন্য সেটিংস থেকে জিমেইল লগইন করুন"
                }
            }

            else -> null
        }
    }

    private fun emotionToStyleHint(emotion: String): String = when (emotion) {
        "happy" -> "warm joyful Bengali companion smiling naturally while speaking to boss"
        "excited" -> "energetic excited Bengali companion speaking cheerfully to boss"
        "caring" -> "soft empathetic gentle caring Bengali companion reassuring boss"
        "supportive" -> "reassuring calm supportive Bengali companion talking to boss"
        "playful" -> "lighthearted humorous playful Bengali companion chatting with boss"
        "calm" -> "relaxed peaceful soothing Bengali companion talking to boss"
        else -> "warm natural affectionate Bengali companion speaking to boss"
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            try {
                val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
        geminiLiveManager.shutdown()
        voiceEngine.shutdown()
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
                    connectAiAutomatically()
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
}
