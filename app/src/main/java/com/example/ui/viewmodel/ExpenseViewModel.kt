package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.NotificationEntity
import com.example.data.local.OfflineAiEngine
import com.example.data.local.RecurringEntity
import com.example.data.local.SelfAttendanceAiContext
import com.example.ui.components.LocalBackupUiState
import com.example.data.preferences.AiChatTurn
import com.example.data.preferences.AiMemoryStore
import com.example.data.preferences.AppSettings
import com.example.data.preferences.DeletedItemType
import com.example.data.preferences.LeaveBalanceQuotas
import com.example.data.preferences.NotesStore
import com.example.data.preferences.PendingAutoBackupFlags
import com.example.data.preferences.RecentlyDeletedItem
import com.example.data.preferences.RecentlyDeletedStore
import com.example.data.preferences.SalaryAdjustment
import com.example.data.preferences.SalaryRules
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceSettings
import com.example.data.preferences.SelfAttendanceStatus
import com.example.data.preferences.SelfAttendanceStore
import com.example.data.preferences.SelfAttendanceSubjectSummary
import com.example.data.preferences.UserNote
import com.example.data.preferences.UserPreferences
import com.example.data.remote.AiFriendResponse
import com.example.data.remote.AiSelfAttendanceCommand
import com.example.data.remote.AppStateBackupSnapshot
import com.example.data.remote.CloudBackupSyncLock
import com.example.data.remote.DriveAuthorizationRequiredException
import com.example.data.remote.DriveBackupNotFoundException
import com.example.data.remote.DriveQuotaExceededException
import com.example.data.remote.GeminiLiveStatus
import com.example.data.remote.GeminiLiveUiState
import com.example.data.remote.GmailAccountUser
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleDriveBackupRepository
import com.example.data.remote.PendingCloudBackupScheduler
import com.example.data.repository.ExpenseRepository
import com.example.util.AiVoiceCatalog
import com.example.util.AppFormatters
import com.example.util.BengaliVoiceEngine
import com.example.util.NoteMediaHelper
import com.example.util.NotificationHelper
import com.example.util.OfflineSpeechManager
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale
import java.util.UUID

private const val VM_TAG = "ExpenseViewModel"
private val VM_ISO_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")
private val VM_ISO_YM_REGEX = Regex("\\d{4}-\\d{2}")

@Immutable
data class AuthUiState(
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val isAutoBackingUp: Boolean = false,
    val hasPendingOfflineBackup: Boolean = false,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

@Immutable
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

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.getDatabase(application)
    private val repository = ExpenseRepository(database)
    private val userPreferences = UserPreferences(application)
    private val aiMemoryStore = AiMemoryStore(application)
    private val selfAttendanceStore = SelfAttendanceStore(application)
    private val notesStore = NotesStore(application)
    private val recentlyDeletedStore = RecentlyDeletedStore(application)

    // Lazy-initialized heavy engines to keep cold startup ultra-fast (zero TTS/speech boot on launch)
    private val voiceEngineLazy = lazy(LazyThreadSafetyMode.SYNCHRONIZED) { BengaliVoiceEngine(application) }
    private val voiceEngine: BengaliVoiceEngine get() = voiceEngineLazy.value

    private val offlineSpeechManagerLazy = lazy(LazyThreadSafetyMode.SYNCHRONIZED) { OfflineSpeechManager(application) }
    private val offlineSpeechManager: OfflineSpeechManager get() = offlineSpeechManagerLazy.value

    private val authManager = GoogleAuthManager(application)
    private val cloudSyncRepositoryLazy = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        GoogleDriveBackupRepository(application, authManager)
    }
    private val cloudSyncRepository: GoogleDriveBackupRepository get() = cloudSyncRepositoryLazy.value

    @Volatile
    private var voiceCollectorsWired: Boolean = false
    private var lastMicStartRequestMs: Long = 0L
    private var autoBackupJob: Job? = null
    private var networkReconnectJob: Job? = null
    private val initialPendingFlags = userPreferences.getPendingAutoBackupFlags()
    private var aiChatJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var isAppInForeground: Boolean = false

    val settings: StateFlow<AppSettings> = userPreferences.settings

    val authUser: StateFlow<GmailAccountUser?> = authManager.observeAuthState()

    fun attachDriveAuthLauncher(launcher: (IntentSender) -> Unit) {
        authManager.registerConsentLauncher(launcher)
    }

    fun detachDriveAuthLauncher() {
        authManager.registerConsentLauncher(null)
    }

    fun onDriveAuthorizationActivityResult(resultCode: Int, data: Intent?) {
        authManager.onAuthorizationIntentResult(resultCode, data)
    }

    private val _authUiState = MutableStateFlow(
        AuthUiState(
            hasPendingOfflineBackup = initialPendingFlags.hasAny,
            lastSyncedMillis = userPreferences.getLastSyncedMillis()
        )
    )
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val localBackupManagerLazy = lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        LocalBackupManager(application)
    }
    private val localBackupManager: LocalBackupManager get() = localBackupManagerLazy.value

    private val _localBackupUiState = MutableStateFlow(
        LocalBackupUiState(lastLocalBackupMillis = userPreferences.getLastLocalBackupMillis())
    )
    val localBackupUiState: StateFlow<LocalBackupUiState> = _localBackupUiState.asStateFlow()

    // Hydrated asynchronously on Dispatchers.IO in init so SharedPreferences JSON parsing never blocks cold start
    private val _aiFriendUiState = MutableStateFlow(AiFriendUiState())
    val aiFriendUiState: StateFlow<AiFriendUiState> = _aiFriendUiState.asStateFlow()

    private val _offlineLiveState = MutableStateFlow(
        GeminiLiveUiState(
            status = GeminiLiveStatus.IDLE,
            activeVoiceId = userPreferences.settings.value.aiVoiceName,
            activeVoiceNameBn = AiVoiceCatalog.findById(userPreferences.settings.value.aiVoiceName).displayNameBn,
            modelLabel = "Offline AI"
        )
    )

    private val _isAiSpeaking = MutableStateFlow(false)
    val isAiSpeaking: StateFlow<Boolean> = _isAiSpeaking.asStateFlow()

    private val _isAiSynthesizing = MutableStateFlow(false)
    val isAiSynthesizing: StateFlow<Boolean> = _isAiSynthesizing.asStateFlow()

    private val _aiSpeechLevel = MutableStateFlow(0f)
    val aiSpeechLevel: StateFlow<Float> = _aiSpeechLevel.asStateFlow()

    private val _aiVoiceError = MutableStateFlow<String?>(null)
    val aiVoiceError: StateFlow<String?> = _aiVoiceError.asStateFlow()

    private val _activeVoiceEngineLabel = MutableStateFlow("Offline Voice")
    val activeVoiceEngineLabel: StateFlow<String> = _activeVoiceEngineLabel.asStateFlow()

    val geminiLiveState: StateFlow<GeminiLiveUiState> = _offlineLiveState.asStateFlow()

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allBudgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allRecurring: StateFlow<List<RecurringEntity>> = repository.allRecurring
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allNotifications: StateFlow<List<NotificationEntity>> = repository.allNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // Navigation & View State
    private val _currentTab = MutableStateFlow("dashboard")
    val currentTab: StateFlow<String> = _currentTab.asStateFlow()
    private val _tabBackStack = ArrayDeque<String>()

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
    var showNotificationsDialog = MutableStateFlow(false)
    var previewPhotoPath = MutableStateFlow<String?>(null)
    var showAiFriendDialog = MutableStateFlow(false)
    var isAiFriendMinimized = MutableStateFlow(false)
    var showRecentlyDeletedDialog = MutableStateFlow(false)
    var showAnalyticsWindow = MutableStateFlow(false)
    var showBudgetsWindow = MutableStateFlow(false)

    private val _selfAttendanceDays = MutableStateFlow<Map<String, SelfAttendanceDay>>(emptyMap())
    val selfAttendanceDays: StateFlow<Map<String, SelfAttendanceDay>> = _selfAttendanceDays.asStateFlow()

    private val _selfAttendanceSettings = MutableStateFlow(SelfAttendanceSettings())
    val selfAttendanceSettings: StateFlow<SelfAttendanceSettings> = _selfAttendanceSettings.asStateFlow()

    private val _selfAttendanceSubjects = MutableStateFlow<List<SelfAttendanceSubjectSummary>>(emptyList())
    val selfAttendanceSubjects: StateFlow<List<SelfAttendanceSubjectSummary>> = _selfAttendanceSubjects.asStateFlow()

    private val _selfAttendanceRevision = MutableStateFlow(0)
    val selfAttendanceRevision: StateFlow<Int> = _selfAttendanceRevision.asStateFlow()

    private val _userNotes = MutableStateFlow<List<UserNote>>(emptyList())
    val userNotes: StateFlow<List<UserNote>> = _userNotes.asStateFlow()

    private val _recentlyDeletedItems = MutableStateFlow<List<RecentlyDeletedItem>>(emptyList())
    val recentlyDeletedItems: StateFlow<List<RecentlyDeletedItem>> = _recentlyDeletedItems.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            coroutineScope {
                val fmtJob = async { AppFormatters.warmUp() }
                val dbJob = async {
                    repository.ensureDefaultCategories()
                    val migrationPrefs = appContext.getSharedPreferences("bikash_category_migrations", android.content.Context.MODE_PRIVATE)
                    if (!migrationPrefs.getBoolean("dokan_v1_seeded", false)) {
                        repository.ensureCategorySeeded("cat_dokan")
                        migrationPrefs.edit().putBoolean("dokan_v1_seeded", true).apply()
                    }
                }
                val attJob = async {
                    selfAttendanceStore.warmUp()
                    Triple(
                        selfAttendanceStore.loadDays(),
                        selfAttendanceStore.loadSettings(),
                        selfAttendanceStore.loadSubjects()
                    )
                }
                val notesJob = async { notesStore.warmUp() }
                val trashJob = async { recentlyDeletedStore.loadWithExpiredCleanup() }
                val aiJob = async { aiMemoryStore.load() }
                val notifJob = async {
                    NotificationHelper.ensureNotificationChannels(appContext)
                }
                val cloudStatusJob = async {
                    if (authManager.currentUser() != null && isNetworkOnline()) {
                        cloudSyncRepository.fetchSyncStatus().getOrNull()
                    } else null
                }

                val (loadedDays, loadedAttSettings, loadedSubjects) = attJob.await()
                _selfAttendanceDays.value = loadedDays
                _selfAttendanceSettings.value = loadedAttSettings
                _selfAttendanceSubjects.value = loadedSubjects
                _userNotes.value = notesJob.await()
                val trashResult = trashJob.await()
                _recentlyDeletedItems.value = trashResult.activeItems
                val aiSnapshot = aiJob.await()
                _aiFriendUiState.value = _aiFriendUiState.value.copy(
                    currentEmotion = aiSnapshot.recentMood,
                    conversationHistory = aiSnapshot.history,
                    learnedFacts = aiSnapshot.learnedFacts
                )
                fmtJob.await()
                dbJob.await()
                ensureIndianBaseCurrency()
                val startupBudgets = repository.allBudgets.first()
                val startupBudget = startupBudgets.find { it.budgetType == "monthly" } ?: startupBudgets.firstOrNull()
                if (startupBudget != null &&
                    startupBudget.periodStart.isNotBlank() &&
                    startupBudget.periodEnd.isNotBlank()
                ) {
                    val monthBounds = AppFormatters.getDateBounds("this_month")
                    if (startupBudget.periodStart != monthBounds.startDate || startupBudget.periodEnd != monthBounds.endDate) {
                        _dateRangeMode.value = "custom"
                        _customStartDate.value = minOf(startupBudget.periodStart, startupBudget.periodEnd)
                        _customEndDate.value = maxOf(startupBudget.periodStart, startupBudget.periodEnd)
                    }
                }
                notifJob.await()
                processDueRecurringBillsAndNotify()
                if (trashResult.expiredItems.isNotEmpty()) {
                    cleanupUnreferencedMediaForTrashItems(trashResult.expiredItems)
                }
                cloudStatusJob.await()?.let { lastSync ->
                    userPreferences.updateLastSyncedMillis(lastSync)
                    _authUiState.value = _authUiState.value.copy(lastSyncedMillis = lastSync)
                }
                if (hasAnyPendingBackup() && authManager.currentUser() != null && isNetworkOnline()) {
                    triggerAutoBackupDebounced(delayMs = 500L)
                }
            }
        }
    }

    private fun ensureVoiceEnginesWired() {
        if (voiceCollectorsWired) return
        synchronized(this) {
            if (voiceCollectorsWired) return
            voiceCollectorsWired = true
            val vEngine = voiceEngine
            val speechMgr = offlineSpeechManager
            viewModelScope.launch {
                vEngine.isSpeaking.collect { speaking ->
                    _isAiSpeaking.value = speaking
                    _offlineLiveState.value = _offlineLiveState.value.copy(
                        isAiSpeakingLive = speaking,
                        isEchoFilterActive = speaking
                    )
                }
            }
            viewModelScope.launch {
                vEngine.isSynthesizing.collect { synth ->
                    _isAiSynthesizing.value = synth
                }
            }
            viewModelScope.launch {
                vEngine.speechLevel.collect { level ->
                    _aiSpeechLevel.value = level
                    _offlineLiveState.value = _offlineLiveState.value.copy(
                        aiOutputLevel = level
                    )
                }
            }
            viewModelScope.launch {
                vEngine.lastVoiceError.collect { err ->
                    _aiVoiceError.value = err
                }
            }
            viewModelScope.launch {
                vEngine.activeVoiceEngineLabel.collect { label ->
                    _activeVoiceEngineLabel.value = label
                }
            }
            viewModelScope.launch {
                speechMgr.isListening.collect { listening ->
                    _aiFriendUiState.value = _aiFriendUiState.value.copy(isListening = listening)
                }
            }
            viewModelScope.launch {
                speechMgr.micLevel.collect { level ->
                    val clamped = level.coerceIn(0f, 1f)
                    _offlineLiveState.value = _offlineLiveState.value.copy(
                        liveMicLevel = clamped,
                        isUserSpeakingVad = clamped > 0.08f
                    )
                }
            }
            viewModelScope.launch {
                speechMgr.partialTranscript.collect { partial ->
                    _aiFriendUiState.value = _aiFriendUiState.value.copy(liveUserTranscript = partial)
                }
            }
            viewModelScope.launch {
                speechMgr.noticeMessage.collect { notice ->
                    if (!notice.isNullOrBlank()) {
                        _aiFriendUiState.value = _aiFriendUiState.value.copy(errorMessage = notice)
                        if (!speechMgr.isListening.value && !voiceEngine.isSpeaking.value) {
                            _offlineLiveState.value = _offlineLiveState.value.copy(
                                status = GeminiLiveStatus.IDLE,
                                liveMicLevel = 0f,
                                isUserSpeakingVad = false
                            )
                        }
                    }
                }
            }
        }
    }

    private fun isNetworkOnline(): Boolean {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val hasValidated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            } else {
                true
            }
            hasInternet && hasValidated
        } catch (_: Exception) {
            false
        }
    }

    private fun handleNetworkPossiblyRestored(delayMs: Long) {
        if (!isAppInForeground) return
        networkReconnectJob?.cancel()
        networkReconnectJob = viewModelScope.launch(Dispatchers.IO) {
            delay(delayMs)
            if (!isAppInForeground || !isNetworkOnline()) return@launch

            val signedInUser = try {
                authManager.currentUser()
            } catch (_: Exception) {
                null
            }
            if (signedInUser != null && !signedInUser.uid.isBlank()) {
                if (hasAnyPendingBackup()) {
                    flushPendingAutoBackupsInternal()
                } else if (_authUiState.value.lastSyncedMillis == null) {
                    cloudSyncRepository.fetchSyncStatus().getOrNull()?.let { lastSync ->
                        userPreferences.updateLastSyncedMillis(lastSync)
                        _authUiState.value = _authUiState.value.copy(lastSyncedMillis = lastSync)
                    }
                }
            }
        }
    }

    private fun registerNetworkAutoReconnect() {
        if (networkCallback != null || !isAppInForeground) return
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    handleNetworkPossiblyRestored(delayMs = 900L)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    val hasValidated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    } else {
                        true
                    }
                    if (hasInternet && hasValidated) {
                        handleNetworkPossiblyRestored(delayMs = 550L)
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(callback)
            } else {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
            }
            networkCallback = callback
        } catch (e: Exception) {
            Log.w(VM_TAG, "Network auto-reconnect observer unavailable: ${e.message}")
        }
    }

    private fun unregisterNetworkAutoReconnect() {
        val cb = networkCallback ?: return
        networkCallback = null
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        registerNetworkAutoReconnect()
        val flags = userPreferences.getPendingAutoBackupFlags()
        val lastSync = userPreferences.getLastSyncedMillis()
        _authUiState.value = _authUiState.value.copy(
            hasPendingOfflineBackup = flags.hasAny,
            lastSyncedMillis = lastSync ?: _authUiState.value.lastSyncedMillis
        )
        if (!flags.hasAny) {
            PendingCloudBackupScheduler.cancelScheduled(appContext)
        } else if (authManager.currentUser() != null && isNetworkOnline()) {
            triggerAutoBackupDebounced(delayMs = 500L)
        }
        viewModelScope.launch(Dispatchers.IO) {
            processDueRecurringBillsAndNotify()
        }
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
        unregisterNetworkAutoReconnect()
        networkReconnectJob?.cancel()
        networkReconnectJob = null
        aiChatJob?.cancel()
        aiChatJob = null
        if (!_authUiState.value.isSyncing && !_authUiState.value.isSigningIn) {
            autoBackupJob?.cancel()
            autoBackupJob = null
            if (_authUiState.value.isAutoBackingUp) {
                _authUiState.value = _authUiState.value.copy(
                    isAutoBackingUp = false,
                    hasPendingOfflineBackup = hasAnyPendingBackup()
                )
            }
        }
        val signedInUser = try {
            authManager.currentUser()
        } catch (_: Exception) {
            null
        }
        if (hasAnyPendingBackup() && signedInUser != null && !signedInUser.uid.isBlank()) {
            PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
        } else {
            PendingCloudBackupScheduler.cancelScheduled(appContext)
        }
        stopGeminiLiveCall()
        if (voiceEngineLazy.isInitialized()) {
            voiceEngine.releaseForBackground()
        }
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isThinking = false,
            isListening = false,
            liveUserTranscript = ""
        )
    }

    fun setTab(tab: String) {
        if (tab == "analytics") {
            showAnalyticsWindow.value = true
            return
        }
        if (tab == "budgets") {
            showBudgetsWindow.value = true
            return
        }
        val current = _currentTab.value
        if (tab == current) return
        val primaryTabs = setOf("dashboard", "transactions", "reports", "settings")
        if (tab == "dashboard") {
            _tabBackStack.clear()
        } else if (tab in primaryTabs) {
            _tabBackStack.clear()
            _tabBackStack.addLast("dashboard")
        } else if (_tabBackStack.lastOrNull() != current) {
            _tabBackStack.addLast(current)
        }
        _currentTab.value = tab
    }

    fun navigateBack(): Boolean {
        val current = _currentTab.value
        if (current == "dashboard") return false
        val previous = if (_tabBackStack.isNotEmpty()) {
            _tabBackStack.removeLast()
        } else {
            "dashboard"
        }
        _currentTab.value = previous
        return true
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
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
            val target = allExpenses.value.find { it.id == id }
                ?: repository.allExpenses.first().find { it.id == id }
            repository.deleteExpenseById(id)
            if (target != null) {
                archiveExpenseDeleted(target)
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
        viewModelScope.launch(Dispatchers.IO) {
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
            scheduleAutoBackup()
        }
    }

    fun setCategoryArchived(id: String, archived: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setCategoryArchived(id, archived)
            scheduleAutoBackup()
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = allCategories.value.find { it.id == id }
                ?: repository.allCategories.first().find { it.id == id }
            repository.deleteCategory(id)
            if (target != null) {
                archiveCategoryDeleted(target)
            }
            scheduleAutoBackup()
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
        existingId: Long? = null,
        upiAmount: Double = 0.0,
        cashAmount: Double = 0.0
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val b = BudgetEntity(
                id = existingId ?: 0,
                budgetType = budgetType,
                categoryId = categoryId,
                amount = amount,
                periodStart = periodStart,
                periodEnd = periodEnd,
                warningThreshold = warningThreshold,
                upiAmount = upiAmount.coerceAtLeast(0.0),
                cashAmount = cashAmount.coerceAtLeast(0.0)
            )
            if (existingId != null && existingId > 0) {
                repository.updateBudget(b)
            } else {
                repository.insertBudget(b)
            }
            val currentBudgets = repository.allBudgets.first()
            val hasOverallBudget = currentBudgets.any { it.budgetType == "monthly" }
            if (budgetType == "monthly" || !hasOverallBudget) {
                val monthBounds = AppFormatters.getDateBounds("this_month")
                val isCustomPeriod = periodStart.isNotBlank() && periodEnd.isNotBlank() &&
                    (periodStart != monthBounds.startDate || periodEnd != monthBounds.endDate)
                if (isCustomPeriod) {
                    setDateRange("custom", minOf(periodStart, periodEnd), maxOf(periodStart, periodEnd))
                } else if (_dateRangeMode.value == "custom") {
                    setDateRange("this_month")
                }
            }
            checkBudgetThresholdsAndNotify()
            scheduleAutoBackup()
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = allBudgets.value.find { it.id == id }
                ?: repository.allBudgets.first().find { it.id == id }
            repository.deleteBudgetById(id)
            if (target != null) {
                archiveBudgetDeleted(target)
            }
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
        viewModelScope.launch(Dispatchers.IO) {
            val existing = if (existingId != null && existingId > 0) {
                allRecurring.value.find { it.id == existingId }
                    ?: repository.allRecurring.first().find { it.id == existingId }
            } else null

            val r = RecurringEntity(
                id = existingId ?: 0,
                title = title,
                amount = amount,
                categoryId = categoryId,
                paymentMethod = paymentMethod,
                frequency = frequency,
                dayOfMonth = dayOfMonth,
                lastRecordedDate = existing?.lastRecordedDate,
                notes = notes
            )
            if (existingId != null && existingId > 0) {
                repository.updateRecurring(r)
            } else {
                repository.insertRecurring(r)
            }
            processDueRecurringBillsAndNotify()
            scheduleAutoBackup()
        }
    }

    private suspend fun processDueRecurringBillsAndNotify() {
        try {
            val today = AppFormatters.getTodayDate()
            val time = AppFormatters.getCurrentTime()
            val currentSettings = settings.value
            val recorded = repository.processDueRecurringBills(
                todayStr = today,
                currentTimeStr = time,
                currencyCode = currentSettings.currencyCode
            )
            if (recorded.isNotEmpty()) {
                if (currentSettings.notificationsEnabled) {
                    val isBn = currentSettings.language == "bn"
                    val sym = currentSettings.currencySymbol
                    for (item in recorded) {
                        val amtStr = AppFormatters.formatAmount(item.amount, sym, false)
                        val title = if (isBn) "অটো বিল যোগ হয়েছে: ${item.title}" else "Auto-Logged Bill: ${item.title}"
                        val msg = if (isBn) {
                            "${item.title} ($amtStr) আজকের রিকারিং বিল হিসেবে স্বয়ংক্রিয়ভাবে যোগ করা হয়েছে।"
                        } else {
                            "${item.title} ($amtStr) was automatically logged as today's recurring bill."
                        }
                        val dedupeKey = "recurring_auto_${item.id}_$today"
                        val inserted = repository.insertNotificationIfNew(title, msg, "recurring_auto", dedupeKey)
                        if (inserted) {
                            NotificationHelper.showSystemNotification(
                                context = appContext,
                                channelId = NotificationHelper.CHANNEL_DAILY_REMINDERS,
                                notificationId = item.id.toInt() + 5000,
                                title = title,
                                message = msg
                            )
                        }
                    }
                }
                checkBudgetThresholdsAndNotify()
                scheduleAutoBackup()
            }
        } catch (e: Exception) {
            Log.w(VM_TAG, "processDueRecurringBills failed: ${e.message}")
        }
    }

    fun recordRecurringNow(item: RecurringEntity) {
        viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
            val target = allRecurring.value.find { it.id == id }
                ?: repository.allRecurring.first().find { it.id == id }
            repository.deleteRecurringById(id)
            if (target != null) {
                archiveRecurringDeleted(target)
            }
            scheduleAutoBackup()
        }
    }

    // Notifications & Alerts
    private suspend fun checkBudgetThresholdsAndNotify() = withContext(Dispatchers.Default) {
        val currentSettings = settings.value
        if (!currentSettings.notificationsEnabled || !currentSettings.budgetAlertsEnabled) return@withContext

        val budgets = repository.allBudgets.first()
        if (budgets.isEmpty()) return@withContext
        val expenses = repository.allExpenses.first()
        val categories = repository.allCategories.first().associateBy { it.id }
        val sym = currentSettings.currencySymbol
        val isBn = currentSettings.language == "bn"

        for (budget in budgets) {
            if (budget.amount <= 0.0) continue
            var spent = 0.0
            for (exp in expenses) {
                if (exp.expenseDate >= budget.periodStart && exp.expenseDate <= budget.periodEnd &&
                    (budget.budgetType == "monthly" || exp.categoryId == budget.categoryId)
                ) {
                    spent += exp.amount
                }
            }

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
        viewModelScope.launch(Dispatchers.IO) {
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
            scheduleAutoBackup()
        }
    }

    fun markNotificationRead(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markNotificationRead(id)
            scheduleAutoBackup()
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.markAllNotificationsRead()
            scheduleAutoBackup()
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteNotificationById(id)
            scheduleAutoBackup()
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllNotifications()
            scheduleAutoBackup()
        }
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
        scheduleAutoBackup()
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        userPreferences.updateBudgetAlertsEnabled(enabled)
        scheduleAutoBackup()
    }

    fun setDailyReminder(enabled: Boolean, hour: Int = settings.value.reminderHour, minute: Int = settings.value.reminderMinute) {
        userPreferences.updateDailyReminder(enabled, hour, minute)
        if (enabled && settings.value.notificationsEnabled) {
            NotificationHelper.scheduleDailyReminder(appContext, hour, minute)
        } else {
            NotificationHelper.cancelDailyReminder(appContext)
        }
        scheduleAutoBackup()
    }

    // Settings actions
    private suspend fun ensureIndianBaseCurrency() {
        val currentCode = userPreferences.settings.value.currencyCode
        val currentSymbol = userPreferences.settings.value.currencySymbol
        if (!currentCode.equals("INR", ignoreCase = true) || currentSymbol != "₹") {
            userPreferences.updateCurrency("INR", "₹")
            if (!currentCode.equals("INR", ignoreCase = true)) {
                repository.convertAllCurrencyData(currentCode, "INR")
            }
        }
    }

    fun setLanguage(lang: String) {
        userPreferences.updateLanguage(lang)
        scheduleAutoBackup()
    }

    fun setTheme(isDark: Boolean, isSystem: Boolean) {
        userPreferences.updateTheme(isDark, isSystem)
        scheduleAutoBackup()
    }

    fun setSystemTheme() {
        userPreferences.updateTheme(isDark = settings.value.isDarkMode, isSystem = true)
        scheduleAutoBackup()
    }

    fun toggleTheme() {
        userPreferences.toggleTheme()
        scheduleAutoBackup()
    }

    fun setAppHeaderTitle(newTitle: String) {
        userPreferences.updateAppHeaderTitle(newTitle)
        scheduleAutoBackup()
    }

    fun setDataWipePassword(password: String): Boolean {
        val ok = userPreferences.setWipePassword(password)
        if (ok) scheduleAutoBackup()
        return ok
    }

    fun changeDataWipePassword(currentPassword: String, newPassword: String): Boolean {
        val ok = userPreferences.changeWipePassword(currentPassword, newPassword)
        if (ok) scheduleAutoBackup()
        return ok
    }

    fun wipeAllDataWithPassword(password: String): Boolean {
        if (!userPreferences.verifyWipePassword(password)) return false
        wipeAllData()
        return true
    }

    fun wipeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            val photoPaths = repository.allExpenses.first().mapNotNull { it.photoPath }.distinct()
            repository.clearAllData()
            photoPaths.forEach { ReceiptImageHelper.deleteReceiptFile(it) }
            clearAiMemory()
            scheduleAutoBackup()
        }
    }

    // Offline AI Friend, Persistent Memory & Multi-Voice Actions
    fun openAiFriendDialog() {
        ensureVoiceEnginesWired()
        val wasAlreadyOpenMinimized = showAiFriendDialog.value && isAiFriendMinimized.value
        showAiFriendDialog.value = true
        isAiFriendMinimized.value = !wasAlreadyOpenMinimized
        voiceEngine.clearError()
        val current = _aiFriendUiState.value
        _aiFriendUiState.value = current.copy(
            errorMessage = null,
            liveUserTranscript = ""
        )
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
        stopGeminiLiveCall()
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isListening = false,
            liveUserTranscript = ""
        )
    }

    fun startOfflineMicNow(delayMs: Long = 0L) {
        val nowMs = android.os.SystemClock.elapsedRealtime()
        if (lastMicStartRequestMs > 0L && nowMs - lastMicStartRequestMs < 400L) return
        lastMicStartRequestMs = nowMs
        ensureVoiceEnginesWired()
        val wasSpeaking = voiceEngine.isSpeaking.value
        voiceEngine.stop()
        voiceEngine.clearError()
        offlineSpeechManager.clearNotice()
        val activeVoice = AiVoiceCatalog.findById(settings.value.aiVoiceName)
        _offlineLiveState.value = _offlineLiveState.value.copy(
            status = GeminiLiveStatus.CONNECTED,
            isAiSpeakingLive = false,
            isEchoFilterActive = false,
            activeVoiceId = activeVoice.id,
            activeVoiceNameBn = activeVoice.displayNameBn,
            errorMessage = null,
            modelLabel = "Offline AI"
        )
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            errorMessage = null,
            liveUserTranscript = ""
        )
        val effectiveDelay = if (wasSpeaking) maxOf(delayMs, 450L) else delayMs
        offlineSpeechManager.startListening(
            languageMode = settings.value.aiLanguageMode,
            delayMs = effectiveDelay
        ) { candidates ->
            sendAiFriendVoiceCandidates(candidates)
        }
    }

    fun startGeminiLiveCall(speakGreeting: Boolean = true) {
        ensureVoiceEnginesWired()
        offlineSpeechManager.stopListening()
        voiceEngine.stop()
        aiChatJob?.cancel()
        voiceEngine.clearError()
        offlineSpeechManager.clearNotice()
        val activeVoice = AiVoiceCatalog.findById(settings.value.aiVoiceName)
        _offlineLiveState.value = GeminiLiveUiState(
            status = GeminiLiveStatus.CONNECTED,
            isAiSpeakingLive = false,
            isEchoFilterActive = false,
            liveMicLevel = 0f,
            aiOutputLevel = 0f,
            activeVoiceId = activeVoice.id,
            activeVoiceNameBn = activeVoice.displayNameBn,
            errorMessage = null,
            modelLabel = "Offline AI"
        )
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isThinking = false,
            isListening = false,
            liveUserTranscript = "",
            errorMessage = null
        )

        if (speakGreeting && settings.value.voiceFeedbackEnabled) {
            voiceEngine.speak(
                text = OfflineAiEngine.STARTUP_GREETING_BN,
                voiceId = activeVoice.id,
                onComplete = {
                    if (showAiFriendDialog.value && _offlineLiveState.value.isConnected) {
                        startOfflineMicNow(delayMs = 450L)
                    }
                }
            )
        } else {
            startOfflineMicNow(delayMs = 120L)
        }
    }

    fun stopGeminiLiveCall() {
        if (offlineSpeechManagerLazy.isInitialized()) offlineSpeechManager.stopListening()
        if (voiceEngineLazy.isInitialized()) voiceEngine.stop()
        val activeVoice = AiVoiceCatalog.findById(settings.value.aiVoiceName)
        _offlineLiveState.value = GeminiLiveUiState(
            status = GeminiLiveStatus.IDLE,
            activeVoiceId = activeVoice.id,
            activeVoiceNameBn = activeVoice.displayNameBn,
            modelLabel = "Offline AI"
        )
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isListening = false,
            liveUserTranscript = ""
        )
    }

    fun updateOfflineMicLevel(level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        _offlineLiveState.value = _offlineLiveState.value.copy(
            liveMicLevel = clamped,
            isUserSpeakingVad = clamped > 0.08f
        )
    }

    fun toggleGeminiLiveCall() {
        if (offlineSpeechManager.isListening.value || voiceEngine.isSpeaking.value) {
            stopGeminiLiveCall()
        } else {
            startOfflineMicNow()
        }
    }

    fun setAiListening(listening: Boolean) {
        _aiFriendUiState.value = _aiFriendUiState.value.copy(isListening = listening)
    }

    fun updateLiveUserTranscript(partial: String) {
        _aiFriendUiState.value = _aiFriendUiState.value.copy(liveUserTranscript = partial)
    }

    fun stopAiVoice() {
        if (voiceEngineLazy.isInitialized()) voiceEngine.stop()
    }

    fun clearAiError() {
        if (voiceEngineLazy.isInitialized()) voiceEngine.clearError()
        if (offlineSpeechManagerLazy.isInitialized()) offlineSpeechManager.clearNotice()
        _offlineLiveState.value = _offlineLiveState.value.copy(errorMessage = null)
        _aiFriendUiState.value = _aiFriendUiState.value.copy(errorMessage = null)
    }

    fun setVoiceFeedbackEnabled(enabled: Boolean) {
        userPreferences.updateVoiceFeedbackEnabled(enabled)
        if (!enabled && voiceEngineLazy.isInitialized()) voiceEngine.stop()
        scheduleAutoBackup()
    }

    fun setAiVoiceName(voiceId: String) {
        userPreferences.updateAiVoiceName(voiceId)
        val activeVoice = AiVoiceCatalog.findById(voiceId)
        _offlineLiveState.value = _offlineLiveState.value.copy(
            activeVoiceId = activeVoice.id,
            activeVoiceNameBn = activeVoice.displayNameBn
        )
        scheduleAutoBackup()
    }

    fun setAiLanguageMode(mode: String) {
        val valid = if (mode in setOf("bn_hi", "bn", "hi")) mode else "bn_hi"
        userPreferences.updateAiLanguageMode(valid)
        scheduleAutoBackup()
    }

    fun previewAiVoice(voiceId: String) {
        ensureVoiceEnginesWired()
        offlineSpeechManager.stopListening()
        val voice = AiVoiceCatalog.findById(voiceId)
        voiceEngine.speak(
            text = voice.sampleLineBn,
            voiceId = voice.id
        )
    }

    fun replayAiMessage(text: String) {
        ensureVoiceEnginesWired()
        offlineSpeechManager.stopListening()
        val voiceId = settings.value.aiVoiceName
        voiceEngine.speak(
            text = text,
            voiceId = voiceId
        )
    }

    fun removeLearnedFact(fact: String) {
        val updated = aiMemoryStore.removeFact(_aiFriendUiState.value.learnedFacts, fact)
        _aiFriendUiState.value = _aiFriendUiState.value.copy(learnedFacts = updated)
        scheduleAutoBackup()
    }

    fun clearAiMemory() {
        aiMemoryStore.clearAll()
        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            conversationHistory = emptyList(),
            learnedFacts = emptyList(),
            currentEmotion = "warm"
        )
        scheduleAutoBackup()
    }

    fun sendAiFriendMessage(rawMessage: String) {
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty()) return
        sendAiFriendVoiceCandidates(listOf(trimmed))
    }

    fun sendAiFriendVoiceCandidates(rawCandidates: List<String>) {
        val candidates = rawCandidates.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (candidates.isEmpty()) return

        offlineSpeechManager.stopListening()
        voiceEngine.stop()
        aiChatJob?.cancel()

        val provisionalText = candidates.first()
        val priorHistory = _aiFriendUiState.value.conversationHistory
        val provisionalUserTurn = AiChatTurn(isUser = true, text = provisionalText)
        val provisionalHistory = (priorHistory + provisionalUserTurn).takeLast(48)

        _aiFriendUiState.value = _aiFriendUiState.value.copy(
            isThinking = true,
            isListening = false,
            liveUserTranscript = "",
            errorMessage = null,
            conversationHistory = provisionalHistory
        )

        aiChatJob = viewModelScope.launch {
            val currentSettings = settings.value
            val activeVoice = AiVoiceCatalog.findById(currentSettings.aiVoiceName)
            val expenses = repository.allExpenses.first()
            val categories = repository.allCategories.first()
            val budgets = repository.allBudgets.first()
            val currentFacts = _aiFriendUiState.value.learnedFacts

            val selfAttendanceCtx = SelfAttendanceAiContext(
                days = _selfAttendanceDays.value,
                settings = _selfAttendanceSettings.value,
                quotas = selfAttendanceStore.loadLeaveQuotas(),
                salaryRules = selfAttendanceStore.loadSalaryRules(),
                adjustments = selfAttendanceStore.loadSalaryAdjustments(),
                hideInsights = selfAttendanceStore.loadHideInsights(),
                isScreenOpen = currentTab.value == "self_attendance"
            )

            val (matchedTranscript, response) = withContext(Dispatchers.Default) {
                OfflineAiEngine.processCandidates(
                    candidates = candidates,
                    voicePersonaName = activeVoice.displayNameBn,
                    todayDate = AppFormatters.getTodayDate(),
                    currencySymbol = currentSettings.currencySymbol,
                    categories = categories,
                    expenses = expenses,
                    budgets = budgets,
                    history = priorHistory,
                    learnedFacts = currentFacts,
                    aiLanguageMode = currentSettings.aiLanguageMode,
                    selfAttendanceContext = selfAttendanceCtx
                )
            }

            val finalUserText = matchedTranscript.ifBlank { provisionalText }
            val mergedFacts = aiMemoryStore.mergeLearnedFacts(currentFacts, response.learnedFacts)
            val actionBadge = executeAiAction(response, categories, expenses, currentSettings.currencySymbol)

            val confirmedUserTurn = AiChatTurn(isUser = true, text = finalUserText)
            val aiTurn = AiChatTurn(
                isUser = false,
                text = response.replyText,
                emotion = response.detectedEmotion,
                actionBadge = actionBadge
            )
            val finalHistory = (priorHistory + confirmedUserTurn + aiTurn).takeLast(48)
            aiMemoryStore.saveHistory(finalHistory, response.detectedEmotion)
            scheduleAutoBackup()

            _aiFriendUiState.value = _aiFriendUiState.value.copy(
                isThinking = false,
                currentEmotion = response.detectedEmotion,
                conversationHistory = finalHistory,
                learnedFacts = mergedFacts,
                errorMessage = null
            )

            if (!response.shouldKeepListening) {
                _offlineLiveState.value = _offlineLiveState.value.copy(status = GeminiLiveStatus.IDLE)
            }

            if (settings.value.voiceFeedbackEnabled) {
                voiceEngine.speak(
                    text = response.replyText,
                    voiceId = activeVoice.id,
                    onComplete = {
                        if (showAiFriendDialog.value &&
                            _offlineLiveState.value.isConnected &&
                            response.shouldKeepListening
                        ) {
                            startOfflineMicNow(delayMs = 450L)
                        }
                    }
                )
            } else if (showAiFriendDialog.value &&
                _offlineLiveState.value.isConnected &&
                response.shouldKeepListening
            ) {
                startOfflineMicNow(delayMs = 200L)
            }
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
                var totalAdded = 0.0
                for (item in response.expenses) {
                    val safeCatId = resolveCategoryId(item.categoryId, item.description, categories)
                    val expDate = resolveExpenseDateInput(item.expenseDate, today)
                    val paymentMethod = normalizePaymentMethodInput(item.paymentMethod)
                    repository.insertExpense(
                        ExpenseEntity(
                            amount = item.amount,
                            currency = settings.value.currencyCode,
                            categoryId = safeCatId,
                            subcategoryId = null,
                            description = item.description,
                            expenseDate = expDate,
                            expenseTime = nowTime,
                            paymentMethod = paymentMethod,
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
                archiveExpenseDeleted(latest)
                scheduleAutoBackup()
                "মুছে ফেলা হয়েছে: ${latest.description} ($currencySymbol${latest.amount.toInt()})"
            }

            "ADD_BUDGET" -> {
                val b = response.budget ?: return null
                val bounds = AppFormatters.getDateBounds("this_month")
                val resolvedCatId = if (b.budgetType == "category" && !b.categoryId.isNullOrBlank()) {
                    resolveCategoryId(b.categoryId, b.categoryId, categories)
                } else null
                repository.insertBudget(
                    BudgetEntity(
                        budgetType = if (b.budgetType == "category" && resolvedCatId != null) "category" else "monthly",
                        categoryId = if (b.budgetType == "category") resolvedCatId else null,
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
                scheduleAutoBackup()
                "নতুন ক্যাটাগরি: ${c.nameBn}"
            }

            "ADD_RECURRING" -> {
                val r = response.recurring ?: return null
                val safeCatId = resolveCategoryId(r.categoryId, r.title, categories)
                repository.insertRecurring(
                    RecurringEntity(
                        title = r.title,
                        amount = r.amount,
                        categoryId = safeCatId,
                        paymentMethod = "Bank Transfer",
                        frequency = "monthly",
                        dayOfMonth = r.dayOfMonth,
                        notes = null
                    )
                )
                scheduleAutoBackup()
                "নিয়মিত বিল যোগ হয়েছে: ${r.title}"
            }

            "SELF_ATTENDANCE" -> {
                val cmd = response.selfAttendance ?: return null
                applySelfAttendanceCommand(cmd, AppFormatters.getTodayDate(), currencySymbol)
            }

            "NAVIGATE_TAB" -> {
                val tab = response.targetTab?.lowercase() ?: return null
                val allowed = setOf("dashboard", "transactions", "reports", "budgets", "categories", "recurring", "settings", "self_attendance")
                if (tab in allowed) {
                    setTab(tab)
                    if (tab == "self_attendance") "খোলা হয়েছে: Self Attendance" else "খোলা হয়েছে: $tab"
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
                    "system" -> {
                        setSystemTheme()
                        "সিস্টেম থিম চালু হয়েছে"
                    }
                    else -> null
                }
            }

            "SET_LANGUAGE" -> {
                val lang = response.languageCode?.lowercase()
                if (lang != null && lang in setOf("bn", "hi")) {
                    setLanguage(lang)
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

    private fun applySelfAttendanceCommand(
        cmd: AiSelfAttendanceCommand,
        todayDate: String,
        currencySymbol: String
    ): String? {
        return when (cmd.operation.uppercase(Locale.US)) {
            "MARK_DAYS" -> {
                val targetDates = cmd.dates.filter { it.matches(VM_ISO_DATE_REGEX) }
                    .ifEmpty { listOf(todayDate) }
                val updatedMap = _selfAttendanceDays.value.toMutableMap()
                val parsedStatus = SelfAttendanceStatus.fromCode(cmd.statusCode)
                for (iso in targetDates) {
                    val existing = updatedMap[iso]
                    val finalStatus = parsedStatus ?: existing?.status ?: SelfAttendanceStatus.PRESENT
                    updatedMap[iso] = SelfAttendanceDay(
                        date = iso,
                        status = finalStatus,
                        otHours = (cmd.otHours ?: existing?.otHours ?: 0.0).coerceAtLeast(0.0),
                        shift = (cmd.shift ?: existing?.shift ?: "").trim(),
                        workMode = (cmd.workMode ?: existing?.workMode ?: "").trim(),
                        inTime = (cmd.inTime ?: existing?.inTime ?: "").trim(),
                        outTime = (cmd.outTime ?: existing?.outTime ?: "").trim(),
                        note = (cmd.note ?: existing?.note ?: "").trim(),
                        leaveType = (cmd.leaveType ?: existing?.leaveType ?: "").trim()
                    )
                }
                _selfAttendanceDays.value = updatedMap
                selfAttendanceStore.saveDays(updatedMap)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                val first = updatedMap[targetDates.first()]
                if (targetDates.size > 1) {
                    "অ্যাটেনডেন্স আপডেট: ${targetDates.size} দিন (${first?.status?.label ?: "Updated"})"
                } else {
                    "অ্যাটেনডেন্স: ${targetDates.first()} • ${first?.status?.label ?: "Updated"}"
                }
            }

            "CLEAR_DAY" -> {
                val targetDates = cmd.dates.filter { it.matches(VM_ISO_DATE_REGEX) }
                    .ifEmpty { listOf(todayDate) }
                val updatedMap = _selfAttendanceDays.value.toMutableMap()
                targetDates.forEach { updatedMap.remove(it) }
                _selfAttendanceDays.value = updatedMap
                selfAttendanceStore.saveDays(updatedMap)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                "অ্যাটেনডেন্স ক্লিয়ার: ${targetDates.joinToString(", ")}"
            }

            "CLEAR_MONTH" -> {
                val prefix = cmd.yearMonthPrefix?.takeIf { it.matches(VM_ISO_YM_REGEX) }
                    ?: todayDate.take(7)
                clearSelfAttendanceMonth(prefix)
                _selfAttendanceRevision.value += 1
                "মাসের অ্যাটেনডেন্স ক্লিয়ার: $prefix"
            }

            "CLEAR_ALL" -> {
                clearAllSelfAttendance()
                _selfAttendanceRevision.value += 1
                "সব অ্যাটেনডেন্স ক্লিয়ার হয়েছে"
            }

            "UPDATE_TITLE" -> {
                val t = cmd.title?.trim()?.takeIf { it.isNotBlank() } ?: return null
                updateSelfAttendanceTitle(t)
                _selfAttendanceRevision.value += 1
                "অ্যাটেনডেন্স নাম: $t"
            }

            "UPDATE_TARGET" -> {
                val pct = cmd.targetPercent?.coerceIn(1, 100) ?: return null
                updateSelfAttendanceTarget(pct)
                _selfAttendanceRevision.value += 1
                "অ্যাটেনডেন্স টার্গেট: $pct%"
            }

            "SET_HIDE_INSIGHTS" -> {
                val hide = cmd.hideInsights ?: return null
                selfAttendanceStore.saveHideInsights(hide)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                if (hide) "ইনসাইটস লুকানো হয়েছে" else "ইনসাইটস দেখানো চালু হয়েছে"
            }

            "UPDATE_LEAVE_QUOTAS" -> {
                val cur = selfAttendanceStore.loadLeaveQuotas()
                val next = LeaveBalanceQuotas(
                    privileged = (cmd.quotaPrivileged ?: cur.privileged).coerceAtLeast(0),
                    casual = (cmd.quotaCasual ?: cur.casual).coerceAtLeast(0),
                    sick = (cmd.quotaSick ?: cur.sick).coerceAtLeast(0),
                    other = (cmd.quotaOther ?: cur.other).coerceAtLeast(0)
                )
                selfAttendanceStore.saveLeaveQuotas(next)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                "লিভ ব্যালেন্স আপডেট (PL:${next.privileged}, CL:${next.casual}, SL:${next.sick}, OL:${next.other})"
            }

            "UPDATE_SALARY_RULES" -> {
                val cur = selfAttendanceStore.loadSalaryRules()
                val next = SalaryRules(
                    payType = cmd.salaryPayType?.uppercase(Locale.US)?.takeIf { it == "MONTHLY" || it == "DAILY" } ?: cur.payType,
                    basePay = (cmd.salaryBasePay ?: cur.basePay).coerceAtLeast(0.0),
                    otHourlyRate = (cmd.salaryOtRate ?: cur.otHourlyRate).coerceAtLeast(0.0),
                    paidLeave = cmd.salaryPaidLeave ?: cur.paidLeave,
                    paidWeeklyOff = cmd.salaryPaidWeeklyOff ?: cur.paidWeeklyOff,
                    paidHoliday = cmd.salaryPaidHoliday ?: cur.paidHoliday,
                    halfDayPercent = (cmd.salaryHalfDayPercent ?: cur.halfDayPercent).coerceIn(0, 100),
                    lateRuleCount = (cmd.salaryLateRuleCount ?: cur.lateRuleCount).coerceAtLeast(0),
                    salaryCycleStartDay = (cmd.salaryCycleStartDay ?: cur.salaryCycleStartDay).coerceIn(1, 28)
                )
                selfAttendanceStore.saveSalaryRules(next)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                "স্যালারি নিয়ম আপডেট ($currencySymbol${next.basePay.toInt()}, OT $currencySymbol${next.otHourlyRate.toInt()}/hr)"
            }

            "ADD_SALARY_ADJUSTMENT" -> {
                val amt = cmd.adjustmentAmount?.takeIf { it > 0.0 } ?: return null
                val type = cmd.adjustmentType?.uppercase(Locale.US)
                    ?.takeIf { it in setOf("ADVANCE", "DEDUCTION", "BONUS") } ?: "ADVANCE"
                val date = cmd.adjustmentDate?.takeIf { it.matches(VM_ISO_DATE_REGEX) } ?: todayDate
                val entry = SalaryAdjustment(
                    id = UUID.randomUUID().toString(),
                    type = type,
                    amount = amt,
                    date = date,
                    note = cmd.adjustmentNote.orEmpty().trim()
                )
                val updated = listOf(entry) + selfAttendanceStore.loadSalaryAdjustments()
                selfAttendanceStore.saveSalaryAdjustments(updated)
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                val label = when (type) {
                    "BONUS" -> "বোনাস"
                    "DEDUCTION" -> "ডিডাকশন"
                    else -> "অ্যাডভান্স"
                }
                "$label যোগ হয়েছে: $currencySymbol${amt.toInt()}"
            }

            "DELETE_LAST_SALARY_ADJUSTMENT" -> {
                val cur = selfAttendanceStore.loadSalaryAdjustments()
                if (cur.isEmpty()) return null
                val removed = cur.first()
                selfAttendanceStore.saveSalaryAdjustments(cur.drop(1))
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
                "মুছে ফেলা হয়েছে: ${removed.type} ($currencySymbol${removed.amount.toInt()})"
            }

            else -> null
        }
    }

    private fun resolveCategoryId(
        rawCategoryOrName: String?,
        description: String,
        categories: List<CategoryEntity>
    ): String {
        if (categories.isEmpty()) return "cat_other"
        val validIds = categories.map { it.id }.toSet()
        val raw = rawCategoryOrName?.trim().orEmpty()
        if (raw.isNotEmpty()) {
            categories.firstOrNull { it.id.equals(raw, ignoreCase = true) }?.let { return it.id }
            val prefixed = if (raw.startsWith("cat_", ignoreCase = true)) raw.lowercase() else "cat_${raw.lowercase()}"
            categories.firstOrNull { it.id.equals(prefixed, ignoreCase = true) }?.let { return it.id }
            categories.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.nameBn.equals(raw, ignoreCase = true)
            }?.let { return it.id }
            categories.firstOrNull {
                it.name.contains(raw, ignoreCase = true) ||
                    it.nameBn.contains(raw, ignoreCase = true) ||
                    raw.contains(it.name, ignoreCase = true) ||
                    raw.contains(it.nameBn, ignoreCase = true)
            }?.let { return it.id }
        }

        val combined = "$raw $description".lowercase()
        val candidateId = when {
            listOf("tea", "coffee", "breakfast", "lunch", "dinner", "snack", "food", "dining", "restaurant", "biryani", "চা", "কফি", "নাস্তা", "খাবার", "দুপুরের", "রাতের", "বিরিয়ানি", "হোটেল খাবার", "রেস্তোরাঁ").any { it in combined } -> "cat_food"
            listOf("milk", "dairy", "curd", "paneer", "butter", "cheese", "দুধ", "দই", "ছানা", "মাখন").any { it in combined } -> "cat_dairy"
            listOf("grocery", "groceries", "vegetable", "fruit", "rice", "fish", "meat", "bazar", "বাজার", "সবজি", "মুদি", "চাল", "ডাল", "মাছ", "মাংস", "ফল", "ডিম").any { it in combined } -> "cat_groceries"
            listOf("fuel", "petrol", "diesel", "cng", "transport", "bus", "train", "uber", "rickshaw", "auto", "taxi", "fare", "ভাড়া", "রিকশা", "অটো", "বাস", "ট্রেন", "তেল", "পেট্রোল", "যাতায়াত").any { it in combined } -> "cat_fuel"
            listOf("bill", "bills", "electricity", "water", "recharge", "mobile", "internet", "wifi", "gas", "utility", "বিল", "বিদ্যুৎ", "গ্যাস", "পানি", "রিচার্জ", "নেট", "ওয়াইফাই").any { it in combined } -> "cat_bills"
            listOf("home", "house", "rent", "furniture", "repair", "বাড়ি", "ঘর", "বাসা ভাড়া", "ভাড়া ঘর").any { it in combined } -> "cat_home"
            listOf("shop", "shopping", "clothes", "shoe", "shoes", "dress", "shirt", "electronics", "কেনাকাটা", "জামা", "কাপড়", "জুতা", "শপিং").any { it in combined } -> "cat_shopping"
            listOf("health", "healthcare", "medicine", "doctor", "hospital", "clinic", "pharmacy", "test", "ওষুধ", "ডাক্তার", "হাসপাতাল", "চিকিৎসা", "টেস্ট").any { it in combined } -> "cat_healthcare"
            listOf("education", "school", "college", "book", "books", "course", "tuition", "শিক্ষা", "বই", "খাতা", "কলেজ", "স্কুল", "টিউশন").any { it in combined } -> "cat_education"
            listOf("entertainment", "movie", "cinema", "game", "subscription", "outing", "সিনেমা", "মুভি", "বিনোদন", "আড্ডা", "গেম").any { it in combined } -> "cat_entertainment"
            listOf("travel", "tour", "trip", "flight", "ticket", "ভ্রমণ", "ট্যুর", "টিকেট", "ফ্লাইট").any { it in combined } -> "cat_travel"
            listOf("family", "gift", "donation", "personal", "পরিবার", "উপহার", "গিফট", "সাহায্য", "দান").any { it in combined } -> "cat_family"
            else -> "cat_other"
        }

        if (candidateId in validIds) return candidateId
        if ("cat_other" in validIds) return "cat_other"
        return categories.last().id
    }

    private fun normalizePaymentMethodInput(raw: String?): String {
        val lower = raw?.trim()?.lowercase().orEmpty()
        return when {
            lower.isBlank() -> "Cash"
            listOf("cash", "ক্যাশ", "হাতে", "নগদ টাকা").any { it in lower } -> "Cash"
            listOf("upi", "bkash", "bikas", "nagad", "rocket", "upay", "gpay", "phonepe", "paytm", "বিকাশ", "নগদ", "রকেট", "উপায়", "ইউপিআই", "অনলাইন").any { it in lower } -> "UPI"
            listOf("credit", "ক্রেডিট").any { it in lower } -> "Credit Card"
            listOf("card", "debit", "কার্ড", "ডেবিট", "atm").any { it in lower } -> "Debit Card"
            listOf("bank", "transfer", "netbanking", "ব্যাংক", "ট্রান্সফার").any { it in lower } -> "Bank Transfer"
            else -> raw?.trim()?.ifBlank { "Cash" } ?: "Cash"
        }
    }

    private fun resolveExpenseDateInput(rawDate: String?, todayDate: String): String {
        val clean = rawDate?.trim().orEmpty()
        if (clean.matches(VM_ISO_DATE_REGEX)) return clean
        val lower = clean.lowercase()
        return when {
            lower == "yesterday" || "গতকাল" in lower || "কালকে" in lower || "kal" == lower -> {
                AppFormatters.getDateBounds("yesterday").startDate
            }
            else -> todayDate
        }
    }

    override fun onCleared() {
        super.onCleared()
        isAppInForeground = false
        detachDriveAuthLauncher()
        unregisterNetworkAutoReconnect()
        networkReconnectJob?.cancel()
        autoBackupJob?.cancel()
        aiChatJob?.cancel()
        if (offlineSpeechManagerLazy.isInitialized()) offlineSpeechManager.shutdown()
        if (voiceEngineLazy.isInitialized()) voiceEngine.shutdown()
    }

    private fun hasAnyPendingBackup(): Boolean =
        userPreferences.getPendingAutoBackupFlags().hasAny

    private fun capturePendingBackupSnapshot(): PendingAutoBackupFlags =
        userPreferences.getPendingAutoBackupFlags()

    private fun markPendingAutoBackup(
        selfAttendanceOnly: Boolean = false,
        notesOnly: Boolean = false
    ) {
        val updated = userPreferences.markPendingAutoBackup(
            selfAttendanceOnly = selfAttendanceOnly,
            notesOnly = notesOnly
        )
        _authUiState.value = _authUiState.value.copy(
            hasPendingOfflineBackup = updated.hasAny
        )
    }

    private fun clearPendingBackupIfUnchanged(
        clearedFull: Boolean,
        clearedAtt: Boolean,
        clearedNotes: Boolean,
        snapshot: PendingAutoBackupFlags
    ): Boolean {
        val remaining = userPreferences.clearPendingBackupIfUnchanged(
            clearedFull = clearedFull,
            clearedAtt = clearedAtt,
            clearedNotes = clearedNotes,
            snapshot = snapshot
        )
        val hasRemaining = remaining.hasAny
        if (!hasRemaining) {
            PendingCloudBackupScheduler.cancelScheduled(appContext)
        }
        _authUiState.value = _authUiState.value.copy(hasPendingOfflineBackup = hasRemaining)
        return hasRemaining
    }

    private fun clearAllPendingBackups() {
        userPreferences.clearPendingAutoBackupFlags()
        PendingCloudBackupScheduler.cancelScheduled(appContext)
        _authUiState.value = _authUiState.value.copy(hasPendingOfflineBackup = false)
    }

    // Google Sign-In & Cloud Backup Actions (Offline-First with persisted pending flags)
    private fun scheduleAutoBackup(
        selfAttendanceOnly: Boolean = false,
        notesOnly: Boolean = false
    ) {
        val currentUser = try {
            authManager.currentUser()
        } catch (_: Exception) {
            null
        } ?: return
        if (currentUser.uid.isBlank()) return

        markPendingAutoBackup(selfAttendanceOnly = selfAttendanceOnly, notesOnly = notesOnly)

        if (!isNetworkOnline()) {
            autoBackupJob?.cancel()
            _authUiState.value = _authUiState.value.copy(isAutoBackingUp = false)
            PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
            return
        }

        triggerAutoBackupDebounced(delayMs = 850L)
    }

    private fun triggerAutoBackupDebounced(delayMs: Long = 850L) {
        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch(Dispatchers.IO) {
            delay(delayMs)
            flushPendingAutoBackupsInternal()
        }
    }

    private suspend fun flushPendingAutoBackupsInternal(retryCount: Int = 0) {
        val currentUser = try {
            authManager.currentUser()
        } catch (_: Exception) {
            null
        }
        if (currentUser == null || currentUser.uid.isBlank()) return
        if (!isNetworkOnline()) {
            PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
            _authUiState.value = _authUiState.value.copy(
                isAutoBackingUp = false,
                hasPendingOfflineBackup = hasAnyPendingBackup()
            )
            return
        }
        if (_authUiState.value.isSyncing) return

        val snapshot = capturePendingBackupSnapshot()
        if (!snapshot.hasAny) {
            PendingCloudBackupScheduler.cancelScheduled(appContext)
            _authUiState.value = _authUiState.value.copy(
                isAutoBackingUp = false,
                hasPendingOfflineBackup = false
            )
            return
        }

        _authUiState.value = _authUiState.value.copy(isAutoBackingUp = true)
        try {
            val result = withTimeout(180_000L) {
                CloudBackupSyncLock.mutex.withLock {
                    val attendanceSnapshot = selfAttendanceStore.exportBackupSnapshot()
                    val notesSnapshot = notesStore.exportBackupSnapshot()
                    val recentlyDeletedSnapshot = recentlyDeletedStore.exportBackupSnapshot()
                    val latestExpenses = repository.allExpenses.first()
                    val latestBudgets = repository.allBudgets.first()
                    val latestCategories = repository.allCategories.first()
                    val latestRecurring = repository.allRecurring.first()
                    val latestNotifications = repository.allNotifications.first()
                    val appStateSnapshot = AppStateBackupSnapshot(
                        categories = latestCategories,
                        recurring = latestRecurring,
                        notifications = latestNotifications,
                        aiMemory = aiMemoryStore.exportBackupSnapshot(),
                        settingsJson = userPreferences.exportSettingsJson(),
                        wipePassword = userPreferences.exportWipePasswordCredentials()
                    )
                    cloudSyncRepository.backupToCloud(
                        expenses = latestExpenses,
                        budgets = latestBudgets,
                        currencyCode = settings.value.currencyCode,
                        selfAttendance = attendanceSnapshot,
                        notes = notesSnapshot,
                        recentlyDeleted = recentlyDeletedSnapshot,
                        appState = appStateSnapshot,
                        allowInteractiveConsent = false
                    )
                }
            }

            result.onSuccess { summary ->
                summary.lastSyncedMillis?.let { userPreferences.updateLastSyncedMillis(it) }
                val stillHasPending = clearPendingBackupIfUnchanged(
                    clearedFull = snapshot.fullBackup,
                    clearedAtt = snapshot.attendanceBackup,
                    clearedNotes = snapshot.notesBackup,
                    snapshot = snapshot
                )
                _authUiState.value = _authUiState.value.copy(
                    isAutoBackingUp = false,
                    lastSyncedMillis = summary.lastSyncedMillis ?: _authUiState.value.lastSyncedMillis,
                    hasPendingOfflineBackup = stillHasPending
                )
                if (stillHasPending && isNetworkOnline()) {
                    triggerAutoBackupDebounced(delayMs = 500L)
                }
            }.onFailure { err ->
                Log.w(VM_TAG, "Automatic Google Drive backup deferred for retry: ${err.message}")
                val stillPending = hasAnyPendingBackup()
                val needsInteractiveConsent = err is DriveAuthorizationRequiredException || err is DriveQuotaExceededException
                if (stillPending && !needsInteractiveConsent) {
                    PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
                }
                _authUiState.value = _authUiState.value.copy(
                    isAutoBackingUp = false,
                    hasPendingOfflineBackup = stillPending
                )
                if (!needsInteractiveConsent && isNetworkOnline() && retryCount < 2) {
                    delay(3_500L * (retryCount + 1))
                    flushPendingAutoBackupsInternal(retryCount + 1)
                }
            }
        } catch (_: TimeoutCancellationException) {
            Log.w(VM_TAG, "Automatic Google Drive backup timed out; keeping pending offline queue")
            val stillPending = hasAnyPendingBackup()
            if (stillPending) {
                PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
            }
            _authUiState.value = _authUiState.value.copy(
                isAutoBackingUp = false,
                hasPendingOfflineBackup = stillPending
            )
            if (isNetworkOnline() && retryCount < 1) {
                delay(4_000L)
                flushPendingAutoBackupsInternal(retryCount + 1)
            }
        } catch (e: CancellationException) {
            val stillPending = hasAnyPendingBackup()
            if (stillPending) {
                PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
            }
            _authUiState.value = _authUiState.value.copy(
                isAutoBackingUp = false,
                hasPendingOfflineBackup = stillPending
            )
            throw e
        } catch (e: Exception) {
            Log.w(VM_TAG, "Automatic Google Drive backup error: ${e.message}")
            val stillPending = hasAnyPendingBackup()
            if (stillPending) {
                PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
            }
            _authUiState.value = _authUiState.value.copy(
                isAutoBackingUp = false,
                hasPendingOfflineBackup = stillPending
            )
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
                    val statusRes = cloudSyncRepository.fetchSyncStatus()
                    statusRes.onFailure { err ->
                        Log.w(VM_TAG, "Drive backup status check skipped after sign-in: ${err.message}")
                    }
                    val lastSync = statusRes.getOrNull()
                    lastSync?.let { userPreferences.updateLastSyncedMillis(it) }
                    val lang = settings.value.language
                    val msg = when (lang) {
                        "bn" -> "${user.email ?: user.displayName ?: "Gmail"} দিয়ে Google Drive যুক্ত হয়েছে (অটো ব্যাকআপ চালু)"
                        "hi" -> "${user.email ?: user.displayName ?: "Gmail"} से Google Drive जुड़ गया है (ऑटो बैकअप चालू)"
                        else -> "Signed in as ${user.email ?: user.displayName ?: "Google user"} (Drive Auto-backup ON)"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSigningIn = false,
                        lastSyncedMillis = lastSync ?: _authUiState.value.lastSyncedMillis,
                        statusMessage = msg,
                        isError = false
                    )
                    if (hasAnyPendingBackup() && isNetworkOnline()) {
                        triggerAutoBackupDebounced(delayMs = 500L)
                    }
                },
                onFailure = { error ->
                    val isCancelled = error.message == "Sign-in cancelled" || error.message == "DRIVE_CONSENT_CANCELLED"
                    val lang = settings.value.language
                    val msg = if (isCancelled) {
                        when (lang) {
                            "bn" -> "লগইন বাতিল করা হয়েছে"
                            "hi" -> "साइन-इन रद्द किया गया"
                            else -> "Sign-in cancelled"
                        }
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
        if (!isNetworkOnline()) {
            val lang = settings.value.language
            val offlineMsg = if (lang == "bn") {
                "ইন্টারনেট সংযোগ নেই — অনলাইন হলেই পরিবর্তনগুলো Google Drive-এ অটো ব্যাকআপ হয়ে যাবে।"
            } else {
                "No internet connection — changes are queued and will auto-backup to Google Drive when online."
            }
            _authUiState.value = _authUiState.value.copy(
                isSyncing = false,
                isBackingUp = false,
                isRestoring = false,
                statusMessage = offlineMsg,
                isError = true
            )
            return
        }
        autoBackupJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = capturePendingBackupSnapshot()
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                isBackingUp = true,
                isRestoring = false,
                isAutoBackingUp = false,
                statusMessage = null,
                isError = false
            )
            val result = try {
                withTimeout(180_000L) {
                    CloudBackupSyncLock.mutex.withLock {
                        val latestExpenses = repository.allExpenses.first()
                        val latestBudgets = repository.allBudgets.first()
                        val latestCategories = repository.allCategories.first()
                        val latestRecurring = repository.allRecurring.first()
                        val latestNotifications = repository.allNotifications.first()
                        val attendanceSnapshot = selfAttendanceStore.exportBackupSnapshot()
                        val notesSnapshot = notesStore.exportBackupSnapshot()
                        val recentlyDeletedSnapshot = recentlyDeletedStore.exportBackupSnapshot()
                        val appStateSnapshot = AppStateBackupSnapshot(
                            categories = latestCategories,
                            recurring = latestRecurring,
                            notifications = latestNotifications,
                            aiMemory = aiMemoryStore.exportBackupSnapshot(),
                            settingsJson = userPreferences.exportSettingsJson(),
                            wipePassword = userPreferences.exportWipePasswordCredentials()
                        )
                        cloudSyncRepository.backupToCloud(
                            expenses = latestExpenses,
                            budgets = latestBudgets,
                            currencyCode = settings.value.currencyCode,
                            selfAttendance = attendanceSnapshot,
                            notes = notesSnapshot,
                            recentlyDeleted = recentlyDeletedSnapshot,
                            appState = appStateSnapshot,
                            allowInteractiveConsent = true
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Result.failure(e)
            }
            result.fold(
                onSuccess = { summary ->
                    summary.lastSyncedMillis?.let { userPreferences.updateLastSyncedMillis(it) }
                    val stillHasPending = clearPendingBackupIfUnchanged(
                        clearedFull = true,
                        clearedAtt = true,
                        clearedNotes = true,
                        snapshot = snapshot
                    )
                    val lang = settings.value.language
                    val msg = when (lang) {
                        "bn" -> "${summary.syncedExpenseCount}টি খরচ, ${summary.syncedBudgetCount}টি বাজেট, ${summary.syncedNoteCount}টি নোট, ${summary.syncedRecentlyDeletedCount}টি রিসেন্টলি ডিলিটেড, অ্যাটেনডেন্স, ${summary.syncedMediaCount}টি ফাইল ও সেটিংস Google Drive-এ ব্যাকআপ হয়েছে"
                        "hi" -> "${summary.syncedExpenseCount} खर्च, ${summary.syncedBudgetCount} बजट, ${summary.syncedNoteCount} नोट्स, ${summary.syncedMediaCount} फाइलें, अटेंडेंस और सेटिंग्स Google Drive में बैकअप हो गए"
                        else -> "Backed up ${summary.syncedExpenseCount} expenses, ${summary.syncedBudgetCount} budgets, ${summary.syncedNoteCount} notes, ${summary.syncedRecentlyDeletedCount} trash items, ${summary.syncedMediaCount} files, attendance & settings to Google Drive"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        isBackingUp = false,
                        isRestoring = false,
                        lastSyncedMillis = summary.lastSyncedMillis ?: _authUiState.value.lastSyncedMillis,
                        hasPendingOfflineBackup = stillHasPending,
                        statusMessage = msg,
                        isError = false
                    )
                    if (stillHasPending && isNetworkOnline()) {
                        triggerAutoBackupDebounced(delayMs = 500L)
                    }
                },
                onFailure = { error ->
                    val stillPending = hasAnyPendingBackup()
                    if (stillPending && error !is DriveAuthorizationRequiredException && error !is DriveQuotaExceededException) {
                        PendingCloudBackupScheduler.scheduleWhenOnline(appContext)
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        isBackingUp = false,
                        isRestoring = false,
                        hasPendingOfflineBackup = stillPending,
                        statusMessage = formatCloudSyncError(error, settings.value.language, isBackup = true),
                        isError = true
                    )
                }
            )
        }
    }

    private fun formatCloudSyncError(error: Throwable, language: String, isBackup: Boolean): String {
        if (error is DriveBackupNotFoundException || error.message == "NO_DRIVE_BACKUP_FOUND") {
            return when (language) {
                "bn" -> "এই Gmail অ্যাকাউন্টের Google Drive-এ এখনো কোনো ব্যাকআপ পাওয়া যায়নি।"
                "hi" -> "इस Gmail अकाउंट के Google Drive में अभी कोई बैकअप नहीं मिला।"
                else -> "No backup found yet in this Google account's Drive app folder."
            }
        }
        if (error is DriveQuotaExceededException || error.message == "DRIVE_QUOTA_EXCEEDED") {
            return when (language) {
                "bn" -> "আপনার Google Drive স্টোরেজ পূর্ণ — কিছু জায়গা খালি করে আবার চেষ্টা করুন।"
                "hi" -> "आपका Google Drive स्टोरेज भर गया है — कुछ जगह खाली करके फिर प्रयास करें।"
                else -> "Your Google Drive storage quota is full. Free up space and try again."
            }
        }
        if (error is DriveAuthorizationRequiredException || error.message == "DRIVE_PERMISSION_REQUIRED" || error.message == "DRIVE_CONSENT_CANCELLED") {
            return when (language) {
                "bn" -> "Google Drive অ্যাপ-ফোল্ডারে ব্যাকআপ করার অনুমতি দিন এবং আবার চেষ্টা করুন।"
                "hi" -> "कृपया Google Drive ऐप फ़ोल्डर की अनुमति दें और फिर से प्रयास करें।"
                else -> "Please allow Google Drive app-folder access and try again."
            }
        }
        val raw = error.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        val isTransient = error is TimeoutCancellationException ||
            "internal" in lower || "unavailable" in lower || "network" in lower || "deadline" in lower || "timeout" in lower || "unable to resolve host" in lower
        return if (isTransient) {
            if (language == "bn") {
                if (isBackup) "Google Drive সংযোগে সাময়িক সমস্যা হয়েছে — ইন্টারনেট চেক করে আবার ব্যাকআপ চাপুন।"
                else "Google Drive সংযোগে সাময়িক সমস্যা হয়েছে — ইন্টারনেট চেক করে আবার রিস্টোর চাপুন।"
            } else {
                if (isBackup) "Temporary Google Drive connection issue — please check internet and tap Backup again."
                else "Temporary Google Drive connection issue — please check internet and tap Restore again."
            }
        } else {
            raw.ifBlank { if (isBackup) "Backup failed" else "Restore failed" }
        }
    }

    fun restoreFromCloud() {
        if (_authUiState.value.isSyncing) return
        if (!isNetworkOnline()) {
            val lang = settings.value.language
            val offlineMsg = if (lang == "bn") {
                "Google Drive থেকে রিস্টোর করতে ইন্টারনেট সংযোগ চালু করুন।"
            } else {
                "Please turn on internet connection to restore from Google Drive."
            }
            _authUiState.value = _authUiState.value.copy(
                isSyncing = false,
                isBackingUp = false,
                isRestoring = false,
                statusMessage = offlineMsg,
                isError = true
            )
            return
        }
        autoBackupJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            _authUiState.value = _authUiState.value.copy(
                isSyncing = true,
                isBackingUp = false,
                isRestoring = true,
                isAutoBackingUp = false,
                statusMessage = null,
                isError = false
            )
            val result = try {
                withTimeout(180_000L) {
                    CloudBackupSyncLock.mutex.withLock {
                        cloudSyncRepository.restoreFromCloud(allowInteractiveConsent = true)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Result.failure(e)
            }
            result.fold(
                onSuccess = { payload ->
                    repository.restoreFullCloudBackup(
                        expenses = payload.expenses,
                        budgets = payload.budgets,
                        categories = payload.categories,
                        recurring = payload.recurring,
                        notifications = payload.notifications
                    )
                    val restoredAttendanceDays = payload.selfAttendanceSnapshot?.let { snapshot ->
                        selfAttendanceStore.importBackupSnapshot(snapshot)
                        val loadedDays = selfAttendanceStore.loadDays()
                        _selfAttendanceDays.value = loadedDays
                        _selfAttendanceSettings.value = selfAttendanceStore.loadSettings()
                        _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
                        _selfAttendanceRevision.value += 1
                        loadedDays.size
                    } ?: 0
                    val restoredNoteCount = payload.notesSnapshot?.let { snapshot ->
                        val loadedNotes = notesStore.importBackupSnapshot(snapshot)
                        _userNotes.value = loadedNotes
                        loadedNotes.size
                    } ?: 0
                    val restoredTrashCount = payload.recentlyDeletedSnapshot?.let { snapshot ->
                        val loadedTrash = recentlyDeletedStore.importBackupSnapshot(snapshot)
                        _recentlyDeletedItems.value = loadedTrash
                        loadedTrash.size
                    } ?: 0
                    payload.aiMemorySnapshot?.let { memSnapshot ->
                        val restoredMem = aiMemoryStore.importBackupSnapshot(memSnapshot)
                        _aiFriendUiState.value = _aiFriendUiState.value.copy(
                            conversationHistory = restoredMem.history,
                            learnedFacts = restoredMem.learnedFacts,
                            currentEmotion = restoredMem.recentMood
                        )
                    }
                    payload.settingsJson?.let { rawSettings ->
                        userPreferences.importSettingsJson(rawSettings)
                        ensureIndianBaseCurrency()
                        val s = userPreferences.settings.value
                        if (s.notificationsEnabled && s.dailyReminderEnabled) {
                            NotificationHelper.scheduleDailyReminder(appContext, s.reminderHour, s.reminderMinute)
                        } else {
                            NotificationHelper.cancelDailyReminder(appContext)
                        }
                    }
                    if (payload.hasAppStateDoc) {
                        userPreferences.restoreWipePasswordCredentials(
                            saltHex = payload.wipePasswordSalt,
                            hashHex = payload.wipePasswordHash
                        )
                    }
                    clearAllPendingBackups()
                    val lang = settings.value.language
                    val msg = when (lang) {
                        "bn" -> "${payload.expenses.size}টি খরচ, ${payload.budgets.size}টি বাজেট, ${restoredNoteCount}টি নোট, ${restoredTrashCount}টি রিসেন্টলি ডিলিটেড, অ্যাটেনডেন্স (${restoredAttendanceDays} দিন), ${payload.restoredMediaCount}টি ফাইল, সেটিংস ও পাসওয়ার্ড Google Drive থেকে রিস্টোর হয়েছে"
                        "hi" -> "${payload.expenses.size} खर्च, ${payload.budgets.size} बजट, ${restoredNoteCount} नोट्स, ${payload.restoredMediaCount} फाइलें, अटेंडेंस (${restoredAttendanceDays} दिन) और सेटिंग्स Google Drive से रीस्टोर हो गए"
                        else -> "Restored ${payload.expenses.size} expenses, ${payload.budgets.size} budgets, ${restoredNoteCount} notes, ${restoredTrashCount} trash items, ${payload.restoredMediaCount} files, ${restoredAttendanceDays} attendance days, settings & password from Google Drive"
                    }
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        isBackingUp = false,
                        isRestoring = false,
                        hasPendingOfflineBackup = false,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    _authUiState.value = _authUiState.value.copy(
                        isSyncing = false,
                        isBackingUp = false,
                        isRestoring = false,
                        hasPendingOfflineBackup = hasAnyPendingBackup(),
                        statusMessage = formatCloudSyncError(error, settings.value.language, isBackup = false),
                        isError = true
                    )
                }
            )
        }
    }

    fun dismissLocalBackupMessage() {
        _localBackupUiState.value = _localBackupUiState.value.copy(
            statusMessage = null,
            isError = false
        )
    }

    fun exportOfflineBackup(targetUri: Uri) {
        if (_localBackupUiState.value.isWorking) return
        viewModelScope.launch(Dispatchers.IO) {
            _localBackupUiState.value = _localBackupUiState.value.copy(
                isWorking = true,
                isBackingUp = true,
                isRestoring = false,
                statusMessage = null,
                isError = false
            )
            val result = CloudBackupSyncLock.mutex.withLock {
                val latestExpenses = repository.allExpenses.first()
                val latestBudgets = repository.allBudgets.first()
                val latestCategories = repository.allCategories.first()
                val latestRecurring = repository.allRecurring.first()
                val latestNotifications = repository.allNotifications.first()
                val attendanceSnapshot = selfAttendanceStore.exportBackupSnapshot()
                val notesSnapshot = notesStore.exportBackupSnapshot()
                val recentlyDeletedSnapshot = recentlyDeletedStore.exportBackupSnapshot()
                val appStateSnapshot = AppStateBackupSnapshot(
                    categories = latestCategories,
                    recurring = latestRecurring,
                    notifications = latestNotifications,
                    aiMemory = aiMemoryStore.exportBackupSnapshot(),
                    settingsJson = userPreferences.exportSettingsJson(),
                    wipePassword = userPreferences.exportWipePasswordCredentials()
                )
                localBackupManager.exportToZip(
                    targetUri = targetUri,
                    expenses = latestExpenses,
                    budgets = latestBudgets,
                    selfAttendance = attendanceSnapshot,
                    notes = notesSnapshot,
                    recentlyDeleted = recentlyDeletedSnapshot,
                    appState = appStateSnapshot
                )
            }
            val lang = settings.value.language
            result.fold(
                onSuccess = { summary ->
                    userPreferences.updateLastLocalBackupMillis(summary.createdAtMillis)
                    val msg = when (lang) {
                        "bn" -> "${summary.expenseCount}টি খরচ, ${summary.budgetCount}টি বাজেট, ${summary.noteCount}টি নোট, ${summary.recentlyDeletedCount}টি রিসেন্টলি ডিলিটেড, অ্যাটেনডেন্স (${summary.attendanceDays} দিন), ${summary.mediaCount}টি ফাইল ও সেটিংস অফলাইনে ব্যাকআপ হয়েছে।"
                        "hi" -> "${summary.expenseCount} खर्च, ${summary.budgetCount} बजट, ${summary.noteCount} नोट्स, ${summary.attendanceDays} अटेंडेंस दिन, ${summary.mediaCount} फाइलें और सेटिंग्स ऑफलाइन बैकअप हो गए।"
                        else -> "Saved offline backup: ${summary.expenseCount} expenses, ${summary.budgetCount} budgets, ${summary.noteCount} notes, ${summary.attendanceDays} attendance days, ${summary.mediaCount} files & settings."
                    }
                    _localBackupUiState.value = _localBackupUiState.value.copy(
                        isWorking = false,
                        isBackingUp = false,
                        isRestoring = false,
                        lastLocalBackupMillis = summary.createdAtMillis,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    val errMsg = when (lang) {
                        "bn" -> "অফলাইন ব্যাকআপ সেভ করা যায়নি — অন্য ফোল্ডার বেছে নিয়ে আবার চেষ্টা করুন।"
                        "hi" -> "ऑफलाइन बैकअप सेव नहीं हो सका — कोई दूसरा फोल्डर चुनकर फिर से कोशिश करें।"
                        else -> "Offline backup failed: ${error.localizedMessage ?: "Please try another folder."}"
                    }
                    _localBackupUiState.value = _localBackupUiState.value.copy(
                        isWorking = false,
                        isBackingUp = false,
                        isRestoring = false,
                        statusMessage = errMsg,
                        isError = true
                    )
                }
            )
        }
    }

    fun importOfflineBackup(sourceUri: Uri) {
        if (_localBackupUiState.value.isWorking) return
        autoBackupJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            _localBackupUiState.value = _localBackupUiState.value.copy(
                isWorking = true,
                isBackingUp = false,
                isRestoring = true,
                statusMessage = null,
                isError = false
            )
            val result = CloudBackupSyncLock.mutex.withLock {
                localBackupManager.importFromZip(sourceUri)
            }
            val lang = settings.value.language
            result.fold(
                onSuccess = { payload ->
                    repository.restoreFullCloudBackup(
                        expenses = payload.expenses,
                        budgets = payload.budgets,
                        categories = payload.categories,
                        recurring = payload.recurring,
                        notifications = payload.notifications
                    )
                    val restoredAttendanceDays = payload.selfAttendanceSnapshot?.let { snapshot ->
                        selfAttendanceStore.importBackupSnapshot(snapshot)
                        val loadedDays = selfAttendanceStore.loadDays()
                        _selfAttendanceDays.value = loadedDays
                        _selfAttendanceSettings.value = selfAttendanceStore.loadSettings()
                        _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
                        _selfAttendanceRevision.value += 1
                        loadedDays.size
                    } ?: 0
                    val restoredNoteCount = payload.notesSnapshot?.let { snapshot ->
                        val loadedNotes = notesStore.importBackupSnapshot(snapshot)
                        _userNotes.value = loadedNotes
                        loadedNotes.size
                    } ?: 0
                    val restoredTrashCount = payload.recentlyDeletedSnapshot?.let { snapshot ->
                        val loadedTrash = recentlyDeletedStore.importBackupSnapshot(snapshot)
                        _recentlyDeletedItems.value = loadedTrash
                        loadedTrash.size
                    } ?: 0
                    payload.aiMemorySnapshot?.let { memSnapshot ->
                        val restoredMem = aiMemoryStore.importBackupSnapshot(memSnapshot)
                        _aiFriendUiState.value = _aiFriendUiState.value.copy(
                            conversationHistory = restoredMem.history,
                            learnedFacts = restoredMem.learnedFacts,
                            currentEmotion = restoredMem.recentMood
                        )
                    }
                    payload.settingsJson?.let { rawSettings ->
                        userPreferences.importSettingsJson(rawSettings)
                        ensureIndianBaseCurrency()
                        val s = userPreferences.settings.value
                        if (s.notificationsEnabled && s.dailyReminderEnabled) {
                            NotificationHelper.scheduleDailyReminder(appContext, s.reminderHour, s.reminderMinute)
                        } else {
                            NotificationHelper.cancelDailyReminder(appContext)
                        }
                    }
                    if (payload.hasWipePasswordField) {
                        userPreferences.restoreWipePasswordCredentials(
                            saltHex = payload.wipePasswordSalt,
                            hashHex = payload.wipePasswordHash
                        )
                    }
                    clearAllPendingBackups()
                    val msg = when (lang) {
                        "bn" -> "${payload.expenses.size}টি খরচ, ${payload.budgets.size}টি বাজেট, ${restoredNoteCount}টি নোট, ${restoredTrashCount}টি রিসেন্টলি ডিলিটেড, অ্যাটেনডেন্স (${restoredAttendanceDays} দিন), ${payload.restoredMediaCount}টি ফাইল ও সেটিংস রিস্টোর হয়েছে।"
                        "hi" -> "${payload.expenses.size} खर्च, ${payload.budgets.size} बजट, ${restoredNoteCount} नोट्स, ${restoredAttendanceDays} अटेंडेंस दिन, ${payload.restoredMediaCount} फाइलें और सेटिंग्स रीस्टोर हो गए।"
                        else -> "Restored ${payload.expenses.size} expenses, ${payload.budgets.size} budgets, ${restoredNoteCount} notes, ${restoredAttendanceDays} attendance days, ${payload.restoredMediaCount} files & settings."
                    }
                    _localBackupUiState.value = _localBackupUiState.value.copy(
                        isWorking = false,
                        isBackingUp = false,
                        isRestoring = false,
                        statusMessage = msg,
                        isError = false
                    )
                },
                onFailure = { error ->
                    val errMsg = when (lang) {
                        "bn" -> "সঠিক Bikash Hisab ব্যাকআপ .zip ফাইল বেছে নিন — ফাইলটি পড়া যায়নি।"
                        "hi" -> "कृपया सही Bikash Hisab बैकअप .zip फाइल चुनें — फाइल पढ़ी नहीं जा सकी।"
                        else -> if (error.message == "INVALID_BACKUP_FILE") {
                            "Selected file is not a valid Bikash Hisab backup (.zip)."
                        } else {
                            "Offline restore failed: ${error.localizedMessage ?: "Invalid backup file."}"
                        }
                    }
                    _localBackupUiState.value = _localBackupUiState.value.copy(
                        isWorking = false,
                        isBackingUp = false,
                        isRestoring = false,
                        statusMessage = errMsg,
                        isError = true
                    )
                }
            )
        }
    }

    fun signOut(context: Context) {
        autoBackupJob?.cancel()
        networkReconnectJob?.cancel()
        clearAllPendingBackups()
        userPreferences.updateLastSyncedMillis(null)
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

    fun notifySelfAttendanceChanged() {
        scheduleAutoBackup(selfAttendanceOnly = true)
    }

    fun notifyNotesChanged() {
        scheduleAutoBackup(notesOnly = true)
    }

    fun saveSelfAttendanceDay(day: SelfAttendanceDay) {
        val updated = _selfAttendanceDays.value.toMutableMap()
        updated[day.date] = day.copy(
            otHours = day.otHours.coerceAtLeast(0.0),
            shift = day.shift.trim(),
            workMode = day.workMode.trim(),
            inTime = day.inTime.trim(),
            outTime = day.outTime.trim(),
            note = day.note.trim()
        )
        _selfAttendanceDays.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveDays(updated, commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun clearSelfAttendanceDay(date: String) {
        if (!_selfAttendanceDays.value.containsKey(date)) return
        val updated = _selfAttendanceDays.value.toMutableMap()
        updated.remove(date)
        _selfAttendanceDays.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveDays(updated, commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun clearSelfAttendanceMonth(yearMonthPrefix: String) {
        val currentMap = _selfAttendanceDays.value
        if (currentMap.keys.none { it.startsWith(yearMonthPrefix) }) return
        val updated = currentMap.filterKeys { !it.startsWith(yearMonthPrefix) }
        _selfAttendanceDays.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveDays(updated, commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun clearAllSelfAttendance() {
        _selfAttendanceDays.value = emptyMap()
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveDays(emptyMap(), commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun updateSelfAttendanceTitle(newTitle: String) {
        val updated = _selfAttendanceSettings.value.copy(
            title = newTitle.trim().ifBlank { "Attendance" }
        )
        _selfAttendanceSettings.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveSettings(updated, commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun updateSelfAttendanceTarget(targetPercent: Int) {
        val updated = _selfAttendanceSettings.value.copy(
            targetPercent = targetPercent.coerceIn(1, 100)
        )
        _selfAttendanceSettings.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.saveSettings(updated, commitNow = true)
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun addSelfAttendanceSubject(title: String, targetPercent: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            selfAttendanceStore.addSubject(title, targetPercent)
            _selfAttendanceDays.value = selfAttendanceStore.loadDays()
            _selfAttendanceSettings.value = selfAttendanceStore.loadSettings()
            _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
            _selfAttendanceRevision.value += 1
            scheduleAutoBackup(selfAttendanceOnly = true)
        }
    }

    fun switchSelfAttendanceSubject(subjectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (selfAttendanceStore.switchSubject(subjectId)) {
                _selfAttendanceDays.value = selfAttendanceStore.loadDays()
                _selfAttendanceSettings.value = selfAttendanceStore.loadSettings()
                _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
            }
        }
    }

    fun deleteSelfAttendanceSubject(subjectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (selfAttendanceStore.deleteSubject(subjectId)) {
                _selfAttendanceDays.value = selfAttendanceStore.loadDays()
                _selfAttendanceSettings.value = selfAttendanceStore.loadSettings()
                _selfAttendanceSubjects.value = selfAttendanceStore.loadSubjects()
                _selfAttendanceRevision.value += 1
                scheduleAutoBackup(selfAttendanceOnly = true)
            }
        }
    }

    // Notes CRUD + Off-Main-Thread JSON Persistence + Auto Cloud Backup
    fun saveUserNote(note: UserNote) {
        val current = _userNotes.value.toMutableList()
        val idx = current.indexOfFirst { it.id == note.id }
        if (idx >= 0 && com.example.data.preferences.areNotesEquivalentIgnoringTimestamps(current[idx], note)) {
            return
        }
        val stamped = note.copy(updatedAtMs = System.currentTimeMillis())
        if (idx >= 0) {
            current[idx] = stamped
        } else {
            current.add(0, stamped)
        }
        val sorted = current.sortedWith(
            compareByDescending<UserNote> { it.isPinned }.thenByDescending { it.updatedAtMs }
        )
        _userNotes.value = sorted
        viewModelScope.launch(Dispatchers.IO) {
            notesStore.saveNotes(sorted, commitNow = true)
            scheduleAutoBackup(notesOnly = true)
        }
    }

    fun deleteUserNote(noteId: String) {
        val target = _userNotes.value.find { it.id == noteId } ?: return
        val updated = _userNotes.value.filterNot { it.id == noteId }
        _userNotes.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            notesStore.saveNotes(updated, commitNow = true)
            archiveNoteDeleted(target)
            scheduleAutoBackup(notesOnly = true)
        }
    }

    fun togglePinUserNote(noteId: String) {
        if (_userNotes.value.none { it.id == noteId }) return
        val now = System.currentTimeMillis()
        val updated = _userNotes.value.map { n ->
            if (n.id == noteId) n.copy(isPinned = !n.isPinned, updatedAtMs = now) else n
        }.sortedWith(
            compareByDescending<UserNote> { it.isPinned }.thenByDescending { it.updatedAtMs }
        )
        _userNotes.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            notesStore.saveNotes(updated, commitNow = true)
            scheduleAutoBackup(notesOnly = true)
        }
    }

    fun duplicateUserNote(note: UserNote) {
        val now = System.currentTimeMillis()
        val copy = note.copy(
            id = UUID.randomUUID().toString(),
            title = if (note.title.isNotBlank()) "${note.title} (Copy)" else "",
            isPinned = false,
            checklistItems = note.checklistItems.map { it.copy(id = UUID.randomUUID().toString()) },
            createdAtMs = now,
            updatedAtMs = now
        )
        saveUserNote(copy)
    }

    fun toggleNoteChecklistItem(noteId: String, itemId: String) {
        val targetNote = _userNotes.value.find { it.id == noteId } ?: return
        if (targetNote.checklistItems.none { it.id == itemId }) return
        val now = System.currentTimeMillis()
        val updated = _userNotes.value.map { n ->
            if (n.id == noteId) {
                n.copy(
                    checklistItems = n.checklistItems.map { item ->
                        if (item.id == itemId) item.copy(checked = !item.checked) else item
                    },
                    updatedAtMs = now
                )
            } else {
                n
            }
        }.sortedWith(
            compareByDescending<UserNote> { it.isPinned }.thenByDescending { it.updatedAtMs }
        )
        _userNotes.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            notesStore.saveNotes(updated, commitNow = true)
            scheduleAutoBackup(notesOnly = true)
        }
    }

    // Recently Deleted (30-Day Soft-Delete Archive & Recovery)
    private fun archiveExpenseDeleted(expense: ExpenseEntity) {
        val sym = when (expense.currency.uppercase(Locale.US)) {
            "BDT" -> "৳"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "SAR" -> "﷼"
            "AED" -> "د.إ"
            else -> "₹"
        }
        val subtitle = buildString {
            append(expense.expenseDate)
            if (expense.paymentMethod.isNotBlank()) {
                append(" · ")
                append(expense.paymentMethod)
            }
            if (!expense.notes.isNullOrBlank()) {
                append(" · ")
                append(expense.notes.take(48))
            }
        }
        val item = RecentlyDeletedItem(
            type = DeletedItemType.EXPENSE,
            title = expense.description.ifBlank { "Expense" },
            subtitle = subtitle,
            amount = expense.amount,
            currencySymbol = sym,
            payloadJson = RecentlyDeletedStore.encodeExpense(expense)
        )
        _recentlyDeletedItems.value = recentlyDeletedStore.addItem(item)
    }

    private fun archiveNoteDeleted(note: UserNote) {
        val previewTitle = note.title.trim().ifBlank {
            note.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(48)
                ?: note.checklistItems.firstOrNull { it.text.isNotBlank() }?.text?.take(48)
                ?: "Untitled Note"
        }
        val bodySnippet = note.content.replace('\n', ' ').trim().take(72)
        val checklistSnippet = if (note.isChecklist && note.checklistItems.isNotEmpty()) {
            "${note.checklistItems.size} checklist items"
        } else ""
        val mediaSnippet = buildList {
            if (note.imagePaths.isNotEmpty()) add("${note.imagePaths.size} photo")
            if (note.audioClips.isNotEmpty()) add("${note.audioClips.size} audio")
        }.joinToString(" · ")
        val subtitleParts = listOf(note.category, bodySnippet, checklistSnippet, mediaSnippet)
            .filter { it.isNotBlank() }
        val item = RecentlyDeletedItem(
            type = DeletedItemType.NOTE,
            title = previewTitle,
            subtitle = subtitleParts.joinToString(" · "),
            payloadJson = RecentlyDeletedStore.encodeNote(note)
        )
        _recentlyDeletedItems.value = recentlyDeletedStore.addItem(item)
    }

    private fun archiveBudgetDeleted(budget: BudgetEntity) {
        val label = if (budget.budgetType == "monthly") "Monthly Budget" else "Category Budget"
        val item = RecentlyDeletedItem(
            type = DeletedItemType.BUDGET,
            title = label,
            subtitle = "${budget.periodStart} → ${budget.periodEnd}",
            amount = budget.amount,
            currencySymbol = settings.value.currencySymbol,
            payloadJson = RecentlyDeletedStore.encodeBudget(budget)
        )
        _recentlyDeletedItems.value = recentlyDeletedStore.addItem(item)
    }

    private fun archiveCategoryDeleted(category: CategoryEntity) {
        val item = RecentlyDeletedItem(
            type = DeletedItemType.CATEGORY,
            title = category.name.ifBlank { category.nameBn },
            subtitle = category.nameBn.takeIf { it.isNotBlank() && it != category.name } ?: "Category",
            payloadJson = RecentlyDeletedStore.encodeCategory(category)
        )
        _recentlyDeletedItems.value = recentlyDeletedStore.addItem(item)
    }

    private fun archiveRecurringDeleted(recurring: RecurringEntity) {
        val item = RecentlyDeletedItem(
            type = DeletedItemType.RECURRING,
            title = recurring.title,
            subtitle = "${recurring.frequency.replaceFirstChar { it.uppercase() }} · ${recurring.paymentMethod}",
            amount = recurring.amount,
            currencySymbol = settings.value.currencySymbol,
            payloadJson = RecentlyDeletedStore.encodeRecurring(recurring)
        )
        _recentlyDeletedItems.value = recentlyDeletedStore.addItem(item)
    }

    fun restoreRecentlyDeletedItem(trashId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val (removed, remaining) = recentlyDeletedStore.removeItem(trashId)
            val item = removed ?: return@launch
            _recentlyDeletedItems.value = remaining
            val restoreScope = restoreSingleTrashPayload(item)
            when (restoreScope) {
                RestoreSyncScope.FULL -> {
                    checkBudgetThresholdsAndNotify()
                    scheduleAutoBackup()
                }
                RestoreSyncScope.NOTES -> scheduleAutoBackup(notesOnly = true)
                RestoreSyncScope.ATTENDANCE -> scheduleAutoBackup(selfAttendanceOnly = true)
                RestoreSyncScope.NONE -> Unit
            }
        }
    }

    fun restoreAllRecentlyDeleted() {
        viewModelScope.launch(Dispatchers.IO) {
            val items = recentlyDeletedStore.clearAll()
            _recentlyDeletedItems.value = emptyList()
            if (items.isEmpty()) return@launch
            var needsFull = false
            var needsNotes = false
            var needsAtt = false
            // Restore in chronological order (oldest first so latest stays on top)
            for (item in items.reversed()) {
                when (restoreSingleTrashPayload(item)) {
                    RestoreSyncScope.FULL -> needsFull = true
                    RestoreSyncScope.NOTES -> needsNotes = true
                    RestoreSyncScope.ATTENDANCE -> needsAtt = true
                    RestoreSyncScope.NONE -> Unit
                }
            }
            if (needsFull) {
                checkBudgetThresholdsAndNotify()
                scheduleAutoBackup()
            } else {
                if (needsNotes) scheduleAutoBackup(notesOnly = true)
                if (needsAtt) scheduleAutoBackup(selfAttendanceOnly = true)
            }
        }
    }

    fun permanentlyDeleteTrashItem(trashId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val (removed, remaining) = recentlyDeletedStore.removeItem(trashId)
            _recentlyDeletedItems.value = remaining
            if (removed != null) {
                cleanupUnreferencedMediaForTrashItems(listOf(removed))
                scheduleAutoBackup()
            }
        }
    }

    fun emptyRecentlyDeleted() {
        viewModelScope.launch(Dispatchers.IO) {
            val removedAll = recentlyDeletedStore.clearAll()
            _recentlyDeletedItems.value = emptyList()
            if (removedAll.isNotEmpty()) {
                cleanupUnreferencedMediaForTrashItems(removedAll)
                scheduleAutoBackup()
            }
        }
    }

    private enum class RestoreSyncScope { FULL, NOTES, ATTENDANCE, NONE }

    private suspend fun restoreSingleTrashPayload(item: RecentlyDeletedItem): RestoreSyncScope {
        return when (item.type) {
            DeletedItemType.EXPENSE -> {
                val exp = RecentlyDeletedStore.decodeExpense(item.payloadJson) ?: return RestoreSyncScope.NONE
                val activeCode = settings.value.currencyCode
                val converted = if (!exp.currency.equals(activeCode, ignoreCase = true) && exp.currency.isNotBlank()) {
                    exp.copy(
                        id = 0,
                        amount = AppFormatters.convertCurrencyAmount(exp.amount, exp.currency, activeCode),
                        currency = activeCode
                    )
                } else {
                    exp.copy(id = 0, currency = activeCode)
                }
                repository.insertExpense(converted)
                RestoreSyncScope.FULL
            }
            DeletedItemType.BUDGET -> {
                val budget = RecentlyDeletedStore.decodeBudget(item.payloadJson) ?: return RestoreSyncScope.NONE
                repository.insertBudget(budget.copy(id = 0))
                RestoreSyncScope.FULL
            }
            DeletedItemType.CATEGORY -> {
                val cat = RecentlyDeletedStore.decodeCategory(item.payloadJson) ?: return RestoreSyncScope.NONE
                repository.insertCategory(cat)
                RestoreSyncScope.FULL
            }
            DeletedItemType.RECURRING -> {
                val rec = RecentlyDeletedStore.decodeRecurring(item.payloadJson) ?: return RestoreSyncScope.NONE
                repository.insertRecurring(rec.copy(id = 0))
                RestoreSyncScope.FULL
            }
            DeletedItemType.NOTE -> {
                val note = RecentlyDeletedStore.decodeNote(item.payloadJson) ?: return RestoreSyncScope.NONE
                val current = _userNotes.value.toMutableList()
                val restoredNote = if (current.any { it.id == note.id }) {
                    note.copy(id = UUID.randomUUID().toString(), updatedAtMs = System.currentTimeMillis())
                } else {
                    note.copy(updatedAtMs = System.currentTimeMillis())
                }
                current.add(0, restoredNote)
                val sorted = current.sortedWith(
                    compareByDescending<UserNote> { it.isPinned }.thenByDescending { it.updatedAtMs }
                )
                _userNotes.value = sorted
                notesStore.saveNotes(sorted)
                RestoreSyncScope.NOTES
            }
            DeletedItemType.ATTENDANCE,
            DeletedItemType.SALARY_ADJUSTMENT -> RestoreSyncScope.NONE
        }
    }

    private suspend fun cleanupUnreferencedMediaForTrashItems(removedItems: List<RecentlyDeletedItem>) {
        val activeExpensePhotos = repository.allExpenses.first().mapNotNull { it.photoPath }.toSet()
        val activeNotes = _userNotes.value
        val activeNotePaths = HashSet<String>().apply {
            activeNotes.forEach { n ->
                addAll(n.imagePaths)
                n.audioClips.forEach { add(it.filePath) }
            }
        }
        val remainingTrash = _recentlyDeletedItems.value
        val trashMediaPaths = HashSet<String>().apply {
            remainingTrash.forEach { item ->
                RecentlyDeletedStore.extractExpensePhotoPath(item)?.let { add(it) }
                addAll(RecentlyDeletedStore.extractNoteMediaPaths(item))
            }
        }

        for (item in removedItems) {
            RecentlyDeletedStore.extractExpensePhotoPath(item)?.let { photoPath ->
                if (photoPath !in activeExpensePhotos && photoPath !in trashMediaPaths) {
                    ReceiptImageHelper.deleteReceiptFile(photoPath)
                }
            }
            for (mediaPath in RecentlyDeletedStore.extractNoteMediaPaths(item)) {
                if (mediaPath !in activeNotePaths && mediaPath !in trashMediaPaths) {
                    NoteMediaHelper.deleteMediaFile(mediaPath)
                }
            }
        }
    }
}
