package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.configureAppCheck
import com.example.ui.components.AddBudgetDialog
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AddRecurringDialog
import com.example.ui.components.AiFriendDialog
import com.example.ui.components.AiMinimizedSidePill
import com.example.ui.components.AppBottomNav
import com.example.ui.components.AppHeader
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.InstallGuideDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RecurringScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.util.AppStrings
import com.example.util.NotificationHelper

class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        NotificationHelper.ensureNotificationChannels(this)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isDark = if (settings.isSystemTheme) androidx.compose.foundation.isSystemInDarkTheme() else settings.isDarkMode

            MyApplicationTheme(darkTheme = isDark) {
                MainAppContent(
                    viewModel = viewModel,
                    isDark = isDark,
                    onGoogleSignIn = { viewModel.signInWithGoogle(this@MainActivity) },
                    onGoogleSignOut = { viewModel.signOut(this@MainActivity) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.ensureAiConnectedIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!intent.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrBlank()) {
            configureAppCheck(this, intent)
            viewModel.connectAiAutomatically(forceRefreshAppCheck = true, preferAutoGoogleAi = true)
        }
    }
}

@Composable
fun MainAppContent(
    viewModel: ExpenseViewModel,
    isDark: Boolean,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {}
) {
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
    val recurring by viewModel.allRecurring.collectAsStateWithLifecycle()
    val notifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val authUser by viewModel.authUser.collectAsStateWithLifecycle()
    val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val dateRangeMode by viewModel.dateRangeMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val selectedPaymentFilter by viewModel.selectedPaymentFilter.collectAsStateWithLifecycle()
    val groupByDay by viewModel.groupByDay.collectAsStateWithLifecycle()

    val showExpenseDialog by viewModel.showExpenseDialog.collectAsStateWithLifecycle()
    val editingExpense by viewModel.editingExpense.collectAsStateWithLifecycle()
    val showCategoryDialog by viewModel.showCategoryDialog.collectAsStateWithLifecycle()
    val editingCategory by viewModel.editingCategory.collectAsStateWithLifecycle()
    val showBudgetDialog by viewModel.showBudgetDialog.collectAsStateWithLifecycle()
    val editingBudget by viewModel.editingBudget.collectAsStateWithLifecycle()
    val showRecurringDialog by viewModel.showRecurringDialog.collectAsStateWithLifecycle()
    val editingRecurring by viewModel.editingRecurring.collectAsStateWithLifecycle()
    val deleteConfirmExpense by viewModel.showDeleteConfirm.collectAsStateWithLifecycle()
    val showInstallDialog by viewModel.showInstallDialog.collectAsStateWithLifecycle()
    val showNotificationsDialog by viewModel.showNotificationsDialog.collectAsStateWithLifecycle()
    val previewPhotoPath by viewModel.previewPhotoPath.collectAsStateWithLifecycle()
    val aiConnectionState by viewModel.aiConnectionState.collectAsStateWithLifecycle()
    val showAiFriendDialog by viewModel.showAiFriendDialog.collectAsStateWithLifecycle()
    val isAiFriendMinimized by viewModel.isAiFriendMinimized.collectAsStateWithLifecycle()
    val aiFriendUiState by viewModel.aiFriendUiState.collectAsStateWithLifecycle()
    val isAiSpeaking by viewModel.isAiSpeaking.collectAsStateWithLifecycle()
    val isAiSynthesizing by viewModel.isAiSynthesizing.collectAsStateWithLifecycle()
    val aiSpeechLevel by viewModel.aiSpeechLevel.collectAsStateWithLifecycle()
    val aiVoiceError by viewModel.aiVoiceError.collectAsStateWithLifecycle()
    val activeVoiceEngineLabel by viewModel.activeVoiceEngineLabel.collectAsStateWithLifecycle()
    val geminiLiveState by viewModel.geminiLiveState.collectAsStateWithLifecycle()

    // Back handling: If on secondary tab, back button returns to dashboard
    BackHandler(enabled = currentTab != "dashboard") {
        viewModel.setTab("dashboard")
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (currentTab != "categories" && currentTab != "budgets") {
                AppHeader(
                    title = if (currentTab == "dashboard") settings.appHeaderTitle else AppStrings.t(currentTab, settings.language),
                    isDarkMode = isDark,
                    unreadNotificationCount = unreadNotificationCount,
                    onNotificationClick = { viewModel.showNotificationsDialog.value = true },
                    userPhotoUrl = authUser?.photoUrl?.toString(),
                    userDisplayName = authUser?.displayName,
                    isTitleEditable = currentTab == "dashboard",
                    onTitleEdited = { newTitle -> viewModel.setAppHeaderTitle(newTitle) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (currentTab) {
                "dashboard" -> {
                    DashboardScreen(
                        expenses = expenses,
                        categories = categories,
                        budgets = budgets,
                        dateRangeMode = dateRangeMode,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        isDarkMode = isDark,
                        onPeriodSelected = { viewModel.setDateRange(it) },
                        onOpenAddExpense = {
                            viewModel.editingExpense.value = null
                            viewModel.showExpenseDialog.value = true
                        },
                        onEditExpense = { exp ->
                            viewModel.editingExpense.value = exp
                            viewModel.showExpenseDialog.value = true
                        },
                        onDuplicateExpense = { exp ->
                            viewModel.duplicateExpense(exp)
                        },
                        onDeleteExpense = { exp ->
                            viewModel.showDeleteConfirm.value = exp
                        },
                        onNavigateToTab = { tab ->
                            viewModel.setTab(tab)
                        },
                        onViewPhoto = { path ->
                            viewModel.previewPhotoPath.value = path
                        }
                    )
                }

                "transactions" -> {
                    TransactionsScreen(
                        expenses = expenses,
                        categories = categories,
                        searchQuery = searchQuery,
                        selectedCategoryFilter = selectedCategoryFilter,
                        selectedPaymentFilter = selectedPaymentFilter,
                        groupByDay = groupByDay,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                        onPaymentFilterChange = { viewModel.setPaymentFilter(it) },
                        onToggleGroupByDay = { viewModel.toggleGroupByDay() },
                        onEditExpense = { exp ->
                            viewModel.editingExpense.value = exp
                            viewModel.showExpenseDialog.value = true
                        },
                        onDuplicateExpense = { exp ->
                            viewModel.duplicateExpense(exp)
                        },
                        onDeleteExpense = { exp ->
                            viewModel.showDeleteConfirm.value = exp
                        },
                        onOpenAddExpense = {
                            viewModel.editingExpense.value = null
                            viewModel.showExpenseDialog.value = true
                        },
                        onViewPhoto = { path ->
                            viewModel.previewPhotoPath.value = path
                        }
                    )
                }

                "reports", "analytics" -> {
                    ReportsScreen(
                        expenses = expenses,
                        categories = categories,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        onEditExpense = { exp ->
                            viewModel.editingExpense.value = exp
                            viewModel.showExpenseDialog.value = true
                        }
                    )
                }

                "budgets" -> {
                    BudgetScreen(
                        budgets = budgets,
                        categories = categories,
                        expenses = expenses,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        onBack = { viewModel.setTab("dashboard") },
                        onOpenAddBudget = {
                            viewModel.editingBudget.value = null
                            viewModel.showBudgetDialog.value = true
                        },
                        onEditBudget = { b ->
                            viewModel.editingBudget.value = b
                            viewModel.showBudgetDialog.value = true
                        },
                        onDeleteBudget = { id ->
                            viewModel.deleteBudget(id)
                        }
                    )
                }

                "categories" -> {
                    CategoriesScreen(
                        categories = categories,
                        expenses = expenses,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        onBack = { viewModel.setTab("dashboard") },
                        onOpenAddCategory = {
                            viewModel.editingCategory.value = null
                            viewModel.showCategoryDialog.value = true
                        },
                        onEditCategory = { cat ->
                            viewModel.editingCategory.value = cat
                            viewModel.showCategoryDialog.value = true
                        },
                        onArchiveCategory = { id, archived ->
                            viewModel.setCategoryArchived(id, archived)
                        },
                        onDeleteCategory = { id ->
                            viewModel.deleteCategory(id)
                        }
                    )
                }

                "recurring" -> {
                    RecurringScreen(
                        recurringItems = recurring,
                        categories = categories,
                        currencySymbol = settings.currencySymbol,
                        language = settings.language,
                        onOpenAddRecurring = {
                            viewModel.editingRecurring.value = null
                            viewModel.showRecurringDialog.value = true
                        },
                        onRecordNow = { item ->
                            viewModel.recordRecurringNow(item)
                        },
                        onEditRecurring = { item ->
                            viewModel.editingRecurring.value = item
                            viewModel.showRecurringDialog.value = true
                        },
                        onDeleteRecurring = { id ->
                            viewModel.deleteRecurring(id)
                        }
                    )
                }

                "settings" -> {
                    SettingsScreen(
                        currentCurrencyCode = settings.currencyCode,
                        currentCurrencySymbol = settings.currencySymbol,
                        currentLanguage = settings.language,
                        isDarkMode = settings.isDarkMode,
                        authUser = authUser,
                        authUiState = authUiState,
                        onGoogleSignIn = onGoogleSignIn,
                        onGoogleSignOut = onGoogleSignOut,
                        onBackupToCloud = { viewModel.backupToCloud() },
                        onRestoreFromCloud = { viewModel.restoreFromCloud() },
                        onDismissAuthMessage = { viewModel.clearAuthMessages() },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onCurrencyChange = { code, symbol ->
                            viewModel.setCurrency(code, symbol)
                        },
                        onLanguageChange = { lang ->
                            viewModel.setLanguage(lang)
                        },
                        onNavigateToTab = { tab ->
                            viewModel.setTab(tab)
                        },
                        onOpenInstallGuide = {
                            viewModel.showInstallDialog.value = true
                        },
                        onResetDemoData = {
                            viewModel.resetDemoData()
                        },
                        onWipeAllData = {
                            viewModel.wipeAllData()
                        },
                        notificationsEnabled = settings.notificationsEnabled,
                        budgetAlertsEnabled = settings.budgetAlertsEnabled,
                        dailyReminderEnabled = settings.dailyReminderEnabled,
                        reminderHour = settings.reminderHour,
                        reminderMinute = settings.reminderMinute,
                        onNotificationsEnabledChange = { viewModel.setNotificationsEnabled(it) },
                        onBudgetAlertsEnabledChange = { viewModel.setBudgetAlertsEnabled(it) },
                        onDailyReminderChange = { enabled, hour, minute ->
                            viewModel.setDailyReminder(enabled, hour, minute)
                        },
                        onSendTestNotification = { viewModel.sendTestNotification() },
                        onOpenNotificationsCenter = { viewModel.showNotificationsDialog.value = true },
                        aiConnectionState = aiConnectionState,
                        savedManualApiKey = settings.manualAiApiKey,
                        onEnsureAutoConnectAi = { viewModel.ensureAiConnectedIfNeeded() },
                        onRetryAutoConnectAi = {
                            viewModel.connectAiAutomatically(
                                forceRefreshAppCheck = true,
                                preferAutoGoogleAi = true
                            )
                        },
                        onConnectManualApiKey = { viewModel.connectManualAiApiKey(it) },
                        onClearManualApiKey = { viewModel.clearManualAiApiKey() },
                        voiceFeedbackEnabled = settings.voiceFeedbackEnabled,
                        selectedAiVoiceId = settings.aiVoiceName,
                        isAiSpeaking = isAiSpeaking,
                        isAiSynthesizing = isAiSynthesizing,
                        activeVoiceEngineLabel = activeVoiceEngineLabel,
                        aiVoiceError = aiVoiceError,
                        aiLearnedFactsCount = aiFriendUiState.learnedFacts.size,
                        onVoiceFeedbackEnabledChange = { viewModel.setVoiceFeedbackEnabled(it) },
                        onSelectAiVoice = { viewModel.setAiVoiceName(it) },
                        onPreviewAiVoice = { viewModel.previewAiVoice(it) },
                        onStopAiVoice = { viewModel.stopAiVoice() },
                        onClearAiMemory = { viewModel.clearAiMemory() }
                    )
                }
            }

            // Floating Liquid Glass bottom navigation dock (0.05s press on + launches Live Bengali AI)
            AppBottomNav(
                currentTab = currentTab,
                onTabSelected = { viewModel.setTab(it) },
                onOpenAddExpense = {
                    viewModel.editingExpense.value = null
                    viewModel.showExpenseDialog.value = true
                },
                onOpenAiFriend = {
                    viewModel.openAiFriendDialog()
                },
                isDarkMode = isDark,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Compact minimized AI side pill (keeps Gemini Live call running while browsing the app)
            if (showAiFriendDialog && isAiFriendMinimized) {
                AiMinimizedSidePill(
                    geminiLiveState = geminiLiveState,
                    isAiSpeaking = isAiSpeaking,
                    selectedVoiceId = settings.aiVoiceName,
                    onExpand = { viewModel.expandAiFriendDialog() },
                    onClose = { viewModel.closeAiFriendDialog() },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }

    // Dialogs
    AddExpenseDialog(
        isOpen = showExpenseDialog,
        onClose = {
            viewModel.showExpenseDialog.value = false
            viewModel.editingExpense.value = null
        },
        categories = categories,
        currencySymbol = settings.currencySymbol,
        language = settings.language,
        editingExpense = editingExpense,
        onOpenAddCategory = {
            viewModel.editingCategory.value = null
            viewModel.showCategoryDialog.value = true
        },
        onViewPhoto = { path ->
            viewModel.previewPhotoPath.value = path
        },
        onSave = { amount, categoryId, subcategoryId, description, expenseDate, expenseTime, paymentMethod, notes, photoPath, existingId ->
            viewModel.saveExpense(
                amount, categoryId, subcategoryId, description,
                expenseDate, expenseTime, paymentMethod, notes, photoPath, existingId
            )
        }
    )

    NotificationsDialog(
        isOpen = showNotificationsDialog,
        notifications = notifications,
        language = settings.language,
        notificationsEnabled = settings.notificationsEnabled,
        budgetAlertsEnabled = settings.budgetAlertsEnabled,
        dailyReminderEnabled = settings.dailyReminderEnabled,
        reminderHour = settings.reminderHour,
        reminderMinute = settings.reminderMinute,
        onNotificationsEnabledChange = { viewModel.setNotificationsEnabled(it) },
        onBudgetAlertsEnabledChange = { viewModel.setBudgetAlertsEnabled(it) },
        onDailyReminderChange = { enabled, hour, minute ->
            viewModel.setDailyReminder(enabled, hour, minute)
        },
        onClose = { viewModel.showNotificationsDialog.value = false },
        onMarkRead = { id -> viewModel.markNotificationRead(id) },
        onMarkAllRead = { viewModel.markAllNotificationsRead() },
        onDeleteNotification = { id -> viewModel.deleteNotification(id) },
        onClearAll = { viewModel.clearAllNotifications() },
        onSendTestNotification = { viewModel.sendTestNotification() },
        onOpenSettings = { viewModel.setTab("settings") },
        onOpenBudgets = { viewModel.setTab("budgets") }
    )

    PhotoPreviewDialog(
        photoPath = previewPhotoPath,
        onDismiss = { viewModel.previewPhotoPath.value = null }
    )

    AddCategoryDialog(
        isOpen = showCategoryDialog,
        onClose = {
            viewModel.showCategoryDialog.value = false
            viewModel.editingCategory.value = null
        },
        language = settings.language,
        editingCategory = editingCategory,
        onSave = { id, name, nameBn, colorHex, icon, subcategories, isExisting ->
            viewModel.saveCategory(id, name, nameBn, colorHex, icon, subcategories, isExisting)
        }
    )

    AddBudgetDialog(
        isOpen = showBudgetDialog,
        onClose = {
            viewModel.showBudgetDialog.value = false
            viewModel.editingBudget.value = null
        },
        categories = categories,
        currencySymbol = settings.currencySymbol,
        language = settings.language,
        editingBudget = editingBudget,
        onSave = { budgetType, categoryId, amount, periodStart, periodEnd, warningThreshold, existingId ->
            viewModel.saveBudget(
                budgetType, categoryId, amount, periodStart, periodEnd, warningThreshold, existingId
            )
        }
    )

    AddRecurringDialog(
        isOpen = showRecurringDialog,
        onClose = {
            viewModel.showRecurringDialog.value = false
            viewModel.editingRecurring.value = null
        },
        categories = categories,
        currencySymbol = settings.currencySymbol,
        language = settings.language,
        editingRecurring = editingRecurring,
        onSave = { title, amount, categoryId, paymentMethod, frequency, dayOfMonth, notes, existingId ->
            viewModel.saveRecurring(
                title, amount, categoryId, paymentMethod, frequency, dayOfMonth, notes, existingId
            )
        }
    )

    DeleteConfirmDialog(
        expense = deleteConfirmExpense,
        language = settings.language,
        currencySymbol = settings.currencySymbol,
        onConfirm = {
            deleteConfirmExpense?.let { viewModel.deleteExpense(it.id) }
        },
        onDismiss = {
            viewModel.showDeleteConfirm.value = null
        }
    )

    InstallGuideDialog(
        isOpen = showInstallDialog,
        onClose = {
            viewModel.showInstallDialog.value = false
        },
        language = settings.language
    )

    AiFriendDialog(
        isOpen = showAiFriendDialog,
        isMinimized = isAiFriendMinimized,
        uiState = aiFriendUiState,
        geminiLiveState = geminiLiveState,
        isAiSpeaking = isAiSpeaking,
        isAiSynthesizing = isAiSynthesizing,
        aiSpeechLevel = aiSpeechLevel,
        aiVoiceError = aiVoiceError,
        voiceFeedbackEnabled = settings.voiceFeedbackEnabled,
        selectedVoiceId = settings.aiVoiceName,
        isApiConnected = aiConnectionState.isConnected,
        onMinimize = { viewModel.minimizeAiFriendDialog() },
        onClose = { viewModel.closeAiFriendDialog() },
        onSendMessage = { viewModel.sendAiFriendMessage(it) },
        onStartLiveCall = { viewModel.startGeminiLiveCall() },
        onStopLiveCall = { viewModel.stopGeminiLiveCall() },
        onListeningChanged = { viewModel.setAiListening(it) },
        onLiveTranscriptChanged = { viewModel.updateLiveUserTranscript(it) },
        onStopVoice = { viewModel.stopAiVoice() },
        onReplayMessage = { text, emotion -> viewModel.replayAiMessage(text, emotion) },
        onToggleVoiceFeedback = { viewModel.setVoiceFeedbackEnabled(it) },
        onSelectVoice = { viewModel.setAiVoiceName(it) },
        onPreviewVoice = { viewModel.previewAiVoice(it) },
        onRemoveMemoryFact = { viewModel.removeLearnedFact(it) },
        onClearMemory = { viewModel.clearAiMemory() },
        onDismissError = { viewModel.clearAiError() },
        onOpenManualAddExpense = {
            viewModel.editingExpense.value = null
            viewModel.showExpenseDialog.value = true
        }
    )
}
