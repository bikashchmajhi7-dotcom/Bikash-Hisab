package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RecurringEntity
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.UserNote
import com.example.data.remote.AppForegroundTracker
import com.example.ui.components.AddBudgetDialog
import com.example.ui.components.AddCategoryDialog
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AddRecurringDialog
import com.example.ui.components.AiFriendDialog
import com.example.ui.components.AiMinimizedSidePill
import com.example.ui.components.AnalyticsFloatingWindow
import com.example.ui.components.AppBottomNav
import com.example.ui.components.AppHeader
import com.example.ui.components.BudgetsFloatingWindow
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.InstallGuideDialog
import com.example.ui.components.NotesScreen
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.RecentlyDeletedOverlay
import com.example.ui.components.SelfAttendanceScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.RecurringScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.appHorizontalOverlayEnter
import com.example.ui.theme.appHorizontalOverlayExit
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.util.AppStrings
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    private val driveAuthConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveAuthorizationActivityResult(result.resultCode, result.data)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.attachDriveAuthLauncher { intentSender ->
            driveAuthConsentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
        window.setFlags(
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )
        enableHighestRefreshRate()
        val initialSettings = viewModel.settings.value
        val initialDark = if (initialSettings.isSystemTheme) {
            (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        } else {
            initialSettings.isDarkMode
        }
        enableEdgeToEdge(
            statusBarStyle = if (initialDark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (initialDark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
        window.decorView.setBackgroundColor(if (initialDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !initialDark
            isAppearanceLightNavigationBars = !initialDark
        }
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isDark = if (settings.isSystemTheme) {
                androidx.compose.foundation.isSystemInDarkTheme()
            } else {
                settings.isDarkMode
            }

            var appliedDark by remember { mutableStateOf(initialDark) }
            LaunchedEffect(isDark) {
                if (appliedDark != isDark) {
                    appliedDark = isDark
                    if (isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            ),
                            navigationBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        )
                    }
                    val bgColorInt = if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    window.decorView.setBackgroundColor(bgColorInt)
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.isAppearanceLightStatusBars = !isDark
                    insetsController.isAppearanceLightNavigationBars = !isDark
                }
            }

            val onGoogleSignIn = remember(viewModel) { { viewModel.signInWithGoogle(this@MainActivity) } }
            val onGoogleSignOut = remember(viewModel) { { viewModel.signOut(this@MainActivity) } }
            val onExitApp = remember {
                {
                    AppForegroundTracker.onActivityStopped(this@MainActivity)
                    viewModel.onAppBackgrounded()
                    finish()
                }
            }

            MyApplicationTheme(darkTheme = isDark) {
                MainAppContent(
                    viewModel = viewModel,
                    isDark = isDark,
                    onGoogleSignIn = onGoogleSignIn,
                    onGoogleSignOut = onGoogleSignOut,
                    onExitApp = onExitApp
                )
            }
        }
    }

    /**
     * Requests the highest native display refresh rate (90Hz/120Hz) matching the current
     * physical resolution so scrolling, horizontal swipes, and tab transitions run at
     * full panel refresh rate on high-Hz phones (e.g., Poco F5 / MIUI / HyperOS).
     */
    @Suppress("DEPRECATION")
    private fun enableHighestRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode ?: return
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (bestMode.modeId != currentMode.modeId || bestMode.refreshRate > 60f) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
                window.attributes = params
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppForegroundTracker.onActivityStarted(this)
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        AppForegroundTracker.onActivityStopped(this)
        viewModel.onAppBackgrounded()
    }

    override fun onDestroy() {
        viewModel.detachDriveAuthLauncher()
        AppForegroundTracker.onActivityDestroyed(this)
        super.onDestroy()
    }
}

private val PRIMARY_PAGER_TABS = listOf("dashboard", "transactions", "reports", "settings")
private val PRIMARY_KEEP_ALIVE_TABS = PRIMARY_PAGER_TABS.toSet()

private fun normalizeTabKey(tab: String): String = tab

/**
 * Root shell with strict StateFlow isolation and adaptive HorizontalPager tab hosting:
 * Starts focused on Dashboard for instant first-frame scroll smoothness, then keeps 1 adjacent
 * page warm for fluid horizontal swiping without inflating all heavy tabs upfront.
 */
@Composable
fun MainAppContent(
    viewModel: ExpenseViewModel,
    isDark: Boolean,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onExitApp: () -> Unit = {}
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()

    val showRecentlyDeleted by viewModel.showRecentlyDeletedDialog.collectAsStateWithLifecycle()
    val showAnalyticsWindow by viewModel.showAnalyticsWindow.collectAsStateWithLifecycle()
    val showBudgetsWindow by viewModel.showBudgetsWindow.collectAsStateWithLifecycle()
    val isSelfAttendanceOpen = currentTab == "self_attendance"
    val isNotesOpen = currentTab == "notes"
    val isFullScreenOverlayOpen = isSelfAttendanceOpen || isNotesOpen || showRecentlyDeleted
    val lastNonOverlayTabHolder = remember {
        object {
            var tab: String = "dashboard"
        }
    }
    val lastMainTab = if (!isFullScreenOverlayOpen) {
        lastNonOverlayTabHolder.tab = currentTab
        currentTab
    } else {
        lastNonOverlayTabHolder.tab
    }
    val normalizedMainTab = normalizeTabKey(lastMainTab)
    val isPrimaryTab = normalizedMainTab in PRIMARY_KEEP_ALIVE_TABS
    val secondaryStateHolder = rememberSaveableStateHolder()

    val pagerState = rememberPagerState(
        initialPage = PRIMARY_PAGER_TABS.indexOf(normalizedMainTab).coerceAtLeast(0),
        pageCount = { PRIMARY_PAGER_TABS.size }
    )
    var isProgrammaticScroll by remember { mutableStateOf(false) }

    // Crisp glide when tab changes via Bottom Nav, Back button, or Quick Navigation
    LaunchedEffect(normalizedMainTab) {
        val targetPage = PRIMARY_PAGER_TABS.indexOf(normalizedMainTab)
        if (targetPage >= 0 && pagerState.currentPage != targetPage) {
            isProgrammaticScroll = true
            try {
                pagerState.animateScrollToPage(
                    page = targetPage,
                    animationSpec = tween(
                        durationMillis = if (kotlin.math.abs(pagerState.currentPage - targetPage) <= 1) 250 else 310,
                        easing = AppSilkEase
                    )
                )
            } finally {
                isProgrammaticScroll = false
            }
        }
    }

    // Sync user left/right horizontal swipe back to ViewModel once settled
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (!isProgrammaticScroll) {
                    val settledTab = PRIMARY_PAGER_TABS.getOrNull(settled) ?: return@collect
                    val currentNorm = normalizeTabKey(viewModel.currentTab.value)
                    if (currentNorm in PRIMARY_KEEP_ALIVE_TABS && currentNorm != settledTab) {
                        viewModel.setTab(settledTab)
                    }
                }
            }
    }

    // Instant bottom-nav / header tracking while swiping between primary tabs
    val latestIsPrimaryTab by rememberUpdatedState(isPrimaryTab)
    val latestLastMainTab by rememberUpdatedState(lastMainTab)
    val displayedMainTab by remember(pagerState) {
        derivedStateOf {
            if (latestIsPrimaryTab) {
                PRIMARY_PAGER_TABS.getOrElse(pagerState.targetPage) { latestLastMainTab }
            } else {
                latestLastMainTab
            }
        }
    }

    var isOverlayCoveringPager by remember { mutableStateOf(false) }
    LaunchedEffect(isFullScreenOverlayOpen) {
        if (isFullScreenOverlayOpen) {
            kotlinx.coroutines.delay(275L)
            isOverlayCoveringPager = true
        } else {
            isOverlayCoveringPager = false
        }
    }

    BackHandler(enabled = currentTab != "dashboard" && !isFullScreenOverlayOpen && !showAnalyticsWindow && !showBudgetsWindow) {
        viewModel.navigateBack()
    }
    BackHandler(enabled = currentTab == "dashboard" && !isFullScreenOverlayOpen && !showAnalyticsWindow && !showBudgetsWindow) {
        onExitApp()
    }

    val onSelectBottomTab = remember(viewModel) {
        { tab: String ->
            if (normalizeTabKey(tab) != normalizeTabKey(viewModel.currentTab.value)) {
                viewModel.setTab(tab)
            }
        }
    }
    val onOpenAddExpense = remember(viewModel) {
        {
            viewModel.editingExpense.value = null
            viewModel.showExpenseDialog.value = true
        }
    }
    val onOpenAiFriend = remember(viewModel) { { viewModel.openAiFriendDialog() } }

    val isHeaderlessSubTab = normalizedMainTab == "categories"
    val lastHeaderlessTabHolder = remember {
        object {
            var tab: String = "categories"
        }
    }
    val activeHeaderlessTab = if (isHeaderlessSubTab) {
        lastHeaderlessTabHolder.tab = normalizedMainTab
        normalizedMainTab
    } else {
        lastHeaderlessTabHolder.tab
    }

    // Keep AppHeaderHost completely stable (never hide/collapse topBar or flash "Budgets"/"Categories" on transition)
    val latestNormalizedMainTab by rememberUpdatedState(normalizedMainTab)
    val headerTab by remember(pagerState) {
        derivedStateOf {
            if (latestNormalizedMainTab == "recurring") {
                "recurring"
            } else {
                PRIMARY_PAGER_TABS.getOrElse(pagerState.targetPage) { "dashboard" }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassBackdrop(isDarkMode = isDark) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    AppHeaderHost(
                        viewModel = viewModel,
                        lastMainTab = headerTab,
                        isDark = isDark
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    // Focus frame-1 on Dashboard cleanly, then progressively keep all 4 primary tabs warm
                    // so switching tabs while scrolling never triggers fresh composition or scroll-lock lag
                    var warmPageCount by remember { mutableIntStateOf(0) }
                    LaunchedEffect(pagerState) {
                        kotlinx.coroutines.delay(450L)
                        for (stage in 1..3) {
                            kotlinx.coroutines.withTimeoutOrNull(350L) {
                                snapshotFlow { pagerState.isScrollInProgress }
                                    .filter { !it }
                                    .first()
                            }
                            warmPageCount = stage
                            if (stage < 3) kotlinx.coroutines.delay(110L)
                        }
                    }
                    val snapSpec = remember {
                        spring<Float>(
                            dampingRatio = 0.92f,
                            stiffness = 780f,
                            visibilityThreshold = 0.001f
                        )
                    }
                    val pagerFlingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.28f,
                        snapAnimationSpec = snapSpec
                    )
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = warmPageCount,
                        userScrollEnabled = isPrimaryTab && !isFullScreenOverlayOpen && !isProgrammaticScroll,
                        flingBehavior = pagerFlingBehavior,
                        key = { PRIMARY_PAGER_TABS[it] },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (!isOverlayCoveringPager) 1f else 0f
                            }
                    ) { pageIndex ->
                        MainTabContentHost(
                            viewModel = viewModel,
                            tab = PRIMARY_PAGER_TABS[pageIndex],
                            isDark = isDark,
                            onGoogleSignIn = onGoogleSignIn,
                            onGoogleSignOut = onGoogleSignOut
                        )
                    }

                    // Recurring sub-tab layered below stationary AppHeaderHost
                    AnimatedVisibility(
                        visible = normalizedMainTab == "recurring",
                        enter = appHorizontalOverlayEnter(divisor = 8),
                        exit = appHorizontalOverlayExit(divisor = 8),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        secondaryStateHolder.SaveableStateProvider("recurring") {
                            LiquidGlassBackdrop(
                                isDarkMode = isDark,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {}
                            ) {
                                MainTabContentHost(
                                    viewModel = viewModel,
                                    tab = "recurring",
                                    isDark = isDark,
                                    onGoogleSignIn = onGoogleSignIn,
                                    onGoogleSignOut = onGoogleSignOut
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-top headerless sub-screens (Budgets, Categories) cleanly glide over stationary AppHeader + Pager
        // with zero Scaffold topBar height jump or ghost header flash
        AnimatedVisibility(
            visible = isHeaderlessSubTab,
            enter = appHorizontalOverlayEnter(divisor = 8),
            exit = appHorizontalOverlayExit(divisor = 8),
            modifier = Modifier.fillMaxSize()
        ) {
            secondaryStateHolder.SaveableStateProvider(activeHeaderlessTab) {
                LiquidGlassBackdrop(
                    isDarkMode = isDark,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {}
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        MainTabContentHost(
                            viewModel = viewModel,
                            tab = activeHeaderlessTab,
                            isDark = isDark,
                            onGoogleSignIn = onGoogleSignIn,
                            onGoogleSignOut = onGoogleSignOut
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass bottom navigation dock (sits cleanly above sub-screens, hides on full-screen overlays)
        AnimatedVisibility(
            visible = !isFullScreenOverlayOpen,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(250, easing = AppSilkEase)
            ) + fadeIn(tween(210, easing = AppSilkEase)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(200, easing = AppExitEase)
            ) + fadeOut(tween(170, easing = AppExitEase)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val navSettings by viewModel.settings.collectAsStateWithLifecycle()
            AppBottomNav(
                currentTab = displayedMainTab,
                onTabSelected = onSelectBottomTab,
                onOpenAddExpense = onOpenAddExpense,
                onOpenAiFriend = onOpenAiFriend,
                isDarkMode = isDark,
                language = navSettings.language
            )
        }

        SelfAttendanceOverlayHost(
            viewModel = viewModel,
            isVisible = isSelfAttendanceOpen,
            isDark = isDark
        )

        NotesOverlayHost(
            viewModel = viewModel,
            isVisible = isNotesOpen,
            isDark = isDark
        )

        RecentlyDeletedOverlayHost(
            viewModel = viewModel,
            isVisible = showRecentlyDeleted,
            isDark = isDark
        )

        AnalyticsFloatingOverlayHost(
            viewModel = viewModel,
            isVisible = showAnalyticsWindow,
            isDark = isDark
        )

        BudgetsFloatingOverlayHost(
            viewModel = viewModel,
            isVisible = showBudgetsWindow,
            isDark = isDark
        )

        AiMinimizedPillHost(
            viewModel = viewModel,
            isDark = isDark,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }

    AppDialogsHost(
        viewModel = viewModel,
        isDark = isDark
    )
}

@Composable
private fun AppHeaderHost(
    viewModel: ExpenseViewModel,
    lastMainTab: String,
    isDark: Boolean
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val authUser by viewModel.authUser.collectAsStateWithLifecycle()

    val onNotificationClick = remember(viewModel) { { viewModel.showNotificationsDialog.value = true } }
    val onTitleEdited = remember(viewModel) { { newTitle: String -> viewModel.setAppHeaderTitle(newTitle) } }

    AppHeader(
        title = if (lastMainTab == "dashboard") settings.appHeaderTitle else AppStrings.t(lastMainTab, settings.language),
        isDarkMode = isDark,
        unreadNotificationCount = unreadNotificationCount,
        onNotificationClick = onNotificationClick,
        userPhotoUrl = authUser?.photoUrl?.toString(),
        userDisplayName = authUser?.displayName,
        isTitleEditable = lastMainTab == "dashboard",
        onTitleEdited = onTitleEdited
    )
}

@Composable
private fun MainTabContentHost(
    viewModel: ExpenseViewModel,
    tab: String,
    isDark: Boolean,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onDashboardVerticalScrollChanged: (Boolean) -> Unit = {}
) {
    when (tab) {
        "dashboard" -> {
            val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
            val categories by viewModel.allCategories.collectAsStateWithLifecycle()
            val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
            val dateRangeMode by viewModel.dateRangeMode.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val onPeriodSelected = remember(viewModel) { { period: String -> viewModel.setDateRange(period) } }
            val onOpenAddExpense = remember(viewModel) {
                {
                    viewModel.editingExpense.value = null
                    viewModel.showExpenseDialog.value = true
                }
            }
            val onEditExpense = remember(viewModel) {
                { exp: ExpenseEntity ->
                    viewModel.editingExpense.value = exp
                    viewModel.showExpenseDialog.value = true
                }
            }
            val onDuplicateExpense = remember(viewModel) {
                { exp: ExpenseEntity -> viewModel.duplicateExpense(exp) }
            }
            val onDeleteExpense = remember(viewModel) {
                { exp: ExpenseEntity -> viewModel.showDeleteConfirm.value = exp }
            }
            val onNavigateToTab = remember(viewModel) { { nextTab: String -> viewModel.setTab(nextTab) } }
            val onViewPhoto = remember(viewModel) { { path: String? -> viewModel.previewPhotoPath.value = path } }
            val onOpenSelfAttendance = remember(viewModel) { { viewModel.setTab("self_attendance") } }
            val onOpenNotes = remember(viewModel) { { viewModel.setTab("notes") } }

            DashboardScreen(
                expenses = expenses,
                categories = categories,
                budgets = budgets,
                dateRangeMode = dateRangeMode,
                currencySymbol = settings.currencySymbol,
                language = settings.language,
                isDarkMode = isDark,
                onPeriodSelected = onPeriodSelected,
                onOpenAddExpense = onOpenAddExpense,
                onEditExpense = onEditExpense,
                onDuplicateExpense = onDuplicateExpense,
                onDeleteExpense = onDeleteExpense,
                onNavigateToTab = onNavigateToTab,
                onViewPhoto = onViewPhoto,
                onOpenSelfAttendance = onOpenSelfAttendance,
                onOpenNotes = onOpenNotes,
                onVerticalScrollChanged = onDashboardVerticalScrollChanged
            )
        }

        "transactions" -> {
            val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
            val categories by viewModel.allCategories.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
            val selectedPaymentFilter by viewModel.selectedPaymentFilter.collectAsStateWithLifecycle()
            val groupByDay by viewModel.groupByDay.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val onSearchChange = remember(viewModel) { { q: String -> viewModel.setSearchQuery(q) } }
            val onCategoryFilterChange = remember(viewModel) { { id: String -> viewModel.setCategoryFilter(id) } }
            val onPaymentFilterChange = remember(viewModel) { { pm: String -> viewModel.setPaymentFilter(pm) } }
            val onToggleGroupByDay = remember(viewModel) { { viewModel.toggleGroupByDay() } }
            val onEditExpense = remember(viewModel) {
                { exp: ExpenseEntity ->
                    viewModel.editingExpense.value = exp
                    viewModel.showExpenseDialog.value = true
                }
            }
            val onDuplicateExpense = remember(viewModel) {
                { exp: ExpenseEntity -> viewModel.duplicateExpense(exp) }
            }
            val onDeleteExpense = remember(viewModel) {
                { exp: ExpenseEntity -> viewModel.showDeleteConfirm.value = exp }
            }
            val onOpenAddExpense = remember(viewModel) {
                {
                    viewModel.editingExpense.value = null
                    viewModel.showExpenseDialog.value = true
                }
            }
            val onViewPhoto = remember(viewModel) { { path: String? -> viewModel.previewPhotoPath.value = path } }

            TransactionsScreen(
                expenses = expenses,
                categories = categories,
                searchQuery = searchQuery,
                selectedCategoryFilter = selectedCategoryFilter,
                selectedPaymentFilter = selectedPaymentFilter,
                groupByDay = groupByDay,
                currencySymbol = settings.currencySymbol,
                language = settings.language,
                isDarkMode = isDark,
                onSearchChange = onSearchChange,
                onCategoryFilterChange = onCategoryFilterChange,
                onPaymentFilterChange = onPaymentFilterChange,
                onToggleGroupByDay = onToggleGroupByDay,
                onEditExpense = onEditExpense,
                onDuplicateExpense = onDuplicateExpense,
                onDeleteExpense = onDeleteExpense,
                onOpenAddExpense = onOpenAddExpense,
                onViewPhoto = onViewPhoto
            )
        }

        "reports" -> {
            val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
            val categories by viewModel.allCategories.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val onEditExpense = remember(viewModel) {
                { exp: ExpenseEntity ->
                    viewModel.editingExpense.value = exp
                    viewModel.showExpenseDialog.value = true
                }
            }

            ReportsScreen(
                expenses = expenses,
                categories = categories,
                currencySymbol = settings.currencySymbol,
                language = settings.language,
                isDarkMode = isDark,
                onEditExpense = onEditExpense
            )
        }

        "categories" -> {
            val categories by viewModel.allCategories.collectAsStateWithLifecycle()
            val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val onBack = remember(viewModel) {
                {
                    if (viewModel.currentTab.value == "categories") {
                        viewModel.navigateBack()
                    }
                    Unit
                }
            }
            val onOpenAddCategory = remember(viewModel) {
                {
                    viewModel.editingCategory.value = null
                    viewModel.showCategoryDialog.value = true
                }
            }
            val onEditCategory = remember(viewModel) {
                { cat: CategoryEntity ->
                    viewModel.editingCategory.value = cat
                    viewModel.showCategoryDialog.value = true
                }
            }
            val onArchiveCategory = remember(viewModel) {
                { id: String, archived: Boolean -> viewModel.setCategoryArchived(id, archived) }
            }
            val onDeleteCategory = remember(viewModel) { { id: String -> viewModel.deleteCategory(id) } }

            CategoriesScreen(
                categories = categories,
                expenses = expenses,
                currencySymbol = settings.currencySymbol,
                language = settings.language,
                isDarkMode = isDark,
                enableBackHandler = false,
                onBack = onBack,
                onOpenAddCategory = onOpenAddCategory,
                onEditCategory = onEditCategory,
                onArchiveCategory = onArchiveCategory,
                onDeleteCategory = onDeleteCategory
            )
        }

        "recurring" -> {
            val recurring by viewModel.allRecurring.collectAsStateWithLifecycle()
            val categories by viewModel.allCategories.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val onOpenAddRecurring = remember(viewModel) {
                {
                    viewModel.editingRecurring.value = null
                    viewModel.showRecurringDialog.value = true
                }
            }
            val onRecordNow = remember(viewModel) {
                { item: RecurringEntity -> viewModel.recordRecurringNow(item) }
            }
            val onEditRecurring = remember(viewModel) {
                { item: RecurringEntity ->
                    viewModel.editingRecurring.value = item
                    viewModel.showRecurringDialog.value = true
                }
            }
            val onDeleteRecurring = remember(viewModel) { { id: Long -> viewModel.deleteRecurring(id) } }

            RecurringScreen(
                recurringItems = recurring,
                categories = categories,
                currencySymbol = settings.currencySymbol,
                language = settings.language,
                isDarkMode = isDark,
                onOpenAddRecurring = onOpenAddRecurring,
                onRecordNow = onRecordNow,
                onEditRecurring = onEditRecurring,
                onDeleteRecurring = onDeleteRecurring
            )
        }

        "settings" -> {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val authUser by viewModel.authUser.collectAsStateWithLifecycle()
            val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()
            val localBackupUiState by viewModel.localBackupUiState.collectAsStateWithLifecycle()
            val aiFriendUiState by viewModel.aiFriendUiState.collectAsStateWithLifecycle()
            val isAiSpeaking by viewModel.isAiSpeaking.collectAsStateWithLifecycle()
            val isAiSynthesizing by viewModel.isAiSynthesizing.collectAsStateWithLifecycle()
            val activeVoiceEngineLabel by viewModel.activeVoiceEngineLabel.collectAsStateWithLifecycle()
            val aiVoiceError by viewModel.aiVoiceError.collectAsStateWithLifecycle()
            val recentlyDeletedItems by viewModel.recentlyDeletedItems.collectAsStateWithLifecycle()

            val onBackupToCloud = remember(viewModel) { { viewModel.backupToCloud() } }
            val onRestoreFromCloud = remember(viewModel) { { viewModel.restoreFromCloud() } }
            val onDismissAuthMessage = remember(viewModel) { { viewModel.clearAuthMessages() } }
            val onExportOfflineBackup = remember(viewModel) { { uri: android.net.Uri -> viewModel.exportOfflineBackup(uri) } }
            val onImportOfflineBackup = remember(viewModel) { { uri: android.net.Uri -> viewModel.importOfflineBackup(uri) } }
            val onDismissLocalBackupMessage = remember(viewModel) { { viewModel.dismissLocalBackupMessage() } }
            val onToggleTheme = remember(viewModel) { { viewModel.toggleTheme() } }
            val onSelectTheme = remember(viewModel) { { dark: Boolean -> viewModel.setTheme(isDark = dark, isSystem = false) } }
            val onSelectSystemTheme = remember(viewModel) { { viewModel.setSystemTheme() } }
            val onLanguageChange = remember(viewModel) { { lang: String -> viewModel.setLanguage(lang) } }
            val onNavigateToTab = remember(viewModel) { { nextTab: String -> viewModel.setTab(nextTab) } }
            val onOpenInstallGuide = remember(viewModel) { { viewModel.showInstallDialog.value = true } }
            val onResetDemoData = remember(viewModel) { { viewModel.resetDemoData() } }
            val onSetWipePassword = remember(viewModel) { { password: String -> viewModel.setDataWipePassword(password) } }
            val onChangeWipePassword = remember(viewModel) {
                { oldPassword: String, newPassword: String -> viewModel.changeDataWipePassword(oldPassword, newPassword) }
            }
            val onWipeAllDataWithPassword = remember(viewModel) {
                { password: String -> viewModel.wipeAllDataWithPassword(password) }
            }
            val onNotificationsEnabledChange = remember(viewModel) { { enabled: Boolean -> viewModel.setNotificationsEnabled(enabled) } }
            val onBudgetAlertsEnabledChange = remember(viewModel) { { enabled: Boolean -> viewModel.setBudgetAlertsEnabled(enabled) } }
            val onDailyReminderChange = remember(viewModel) {
                { enabled: Boolean, hour: Int, minute: Int -> viewModel.setDailyReminder(enabled, hour, minute) }
            }
            val onSendTestNotification = remember(viewModel) { { viewModel.sendTestNotification() } }
            val onOpenNotificationsCenter = remember(viewModel) { { viewModel.showNotificationsDialog.value = true } }
            val onVoiceFeedbackEnabledChange = remember(viewModel) { { enabled: Boolean -> viewModel.setVoiceFeedbackEnabled(enabled) } }
            val onSelectAiVoice = remember(viewModel) { { voice: String -> viewModel.setAiVoiceName(voice) } }
            val onPreviewAiVoice = remember(viewModel) { { voice: String -> viewModel.previewAiVoice(voice) } }
            val onStopAiVoice = remember(viewModel) { { viewModel.stopAiVoice() } }
            val onClearAiMemory = remember(viewModel) { { viewModel.clearAiMemory() } }
            val onOpenRecentlyDeleted = remember(viewModel) { { viewModel.showRecentlyDeletedDialog.value = true } }

            SettingsScreen(
                currentLanguage = settings.language,
                isDarkMode = isDark,
                isSystemTheme = settings.isSystemTheme,
                authUser = authUser,
                authUiState = authUiState,
                onGoogleSignIn = onGoogleSignIn,
                onGoogleSignOut = onGoogleSignOut,
                onBackupToCloud = onBackupToCloud,
                onRestoreFromCloud = onRestoreFromCloud,
                onDismissAuthMessage = onDismissAuthMessage,
                localBackupUiState = localBackupUiState,
                onExportOfflineBackup = onExportOfflineBackup,
                onImportOfflineBackup = onImportOfflineBackup,
                onDismissLocalBackupMessage = onDismissLocalBackupMessage,
                onToggleTheme = onToggleTheme,
                onSelectTheme = onSelectTheme,
                onSelectSystemTheme = onSelectSystemTheme,
                onLanguageChange = onLanguageChange,
                onNavigateToTab = onNavigateToTab,
                onOpenInstallGuide = onOpenInstallGuide,
                onResetDemoData = onResetDemoData,
                hasWipePassword = settings.hasWipePassword,
                onSetWipePassword = onSetWipePassword,
                onChangeWipePassword = onChangeWipePassword,
                onWipeAllDataWithPassword = onWipeAllDataWithPassword,
                notificationsEnabled = settings.notificationsEnabled,
                budgetAlertsEnabled = settings.budgetAlertsEnabled,
                dailyReminderEnabled = settings.dailyReminderEnabled,
                reminderHour = settings.reminderHour,
                reminderMinute = settings.reminderMinute,
                onNotificationsEnabledChange = onNotificationsEnabledChange,
                onBudgetAlertsEnabledChange = onBudgetAlertsEnabledChange,
                onDailyReminderChange = onDailyReminderChange,
                onSendTestNotification = onSendTestNotification,
                onOpenNotificationsCenter = onOpenNotificationsCenter,
                voiceFeedbackEnabled = settings.voiceFeedbackEnabled,
                selectedAiVoiceId = settings.aiVoiceName,
                isAiSpeaking = isAiSpeaking,
                isAiSynthesizing = isAiSynthesizing,
                activeVoiceEngineLabel = activeVoiceEngineLabel,
                aiVoiceError = aiVoiceError,
                aiLearnedFactsCount = aiFriendUiState.learnedFacts.size,
                onVoiceFeedbackEnabledChange = onVoiceFeedbackEnabledChange,
                onSelectAiVoice = onSelectAiVoice,
                onPreviewAiVoice = onPreviewAiVoice,
                onStopAiVoice = onStopAiVoice,
                onClearAiMemory = onClearAiMemory,
                recentlyDeletedCount = recentlyDeletedItems.size,
                onOpenRecentlyDeleted = onOpenRecentlyDeleted
            )
        }
    }
}

@Composable
private fun SelfAttendanceOverlayHost(
    viewModel: ExpenseViewModel,
    isVisible: Boolean,
    isDark: Boolean
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = appHorizontalOverlayEnter(divisor = 5),
        exit = appHorizontalOverlayExit(divisor = 5)
    ) {
        val selfAttendanceDays by viewModel.selfAttendanceDays.collectAsStateWithLifecycle()
        val selfAttendanceSettings by viewModel.selfAttendanceSettings.collectAsStateWithLifecycle()
        val selfAttendanceSubjects by viewModel.selfAttendanceSubjects.collectAsStateWithLifecycle()
        val selfAttendanceRevision by viewModel.selfAttendanceRevision.collectAsStateWithLifecycle()
        val authUser by viewModel.authUser.collectAsStateWithLifecycle()
        val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()

        val onBack = remember(viewModel) { { viewModel.navigateBack(); Unit } }
        val onSaveDay = remember(viewModel) {
            { day: SelfAttendanceDay -> viewModel.saveSelfAttendanceDay(day) }
        }
        val onClearDay = remember(viewModel) { { date: String -> viewModel.clearSelfAttendanceDay(date) } }
        val onClearMonth = remember(viewModel) { { prefix: String -> viewModel.clearSelfAttendanceMonth(prefix) } }
        val onClearAll = remember(viewModel) { { viewModel.clearAllSelfAttendance() } }
        val onUpdateTitle = remember(viewModel) { { title: String -> viewModel.updateSelfAttendanceTitle(title) } }
        val onUpdateTargetPercent = remember(viewModel) { { target: Int -> viewModel.updateSelfAttendanceTarget(target) } }
        val onAddSubject = remember(viewModel) { { title: String, target: Int -> viewModel.addSelfAttendanceSubject(title, target) } }
        val onSwitchSubject = remember(viewModel) { { id: String -> viewModel.switchSelfAttendanceSubject(id) } }
        val onDeleteSubject = remember(viewModel) { { id: String -> viewModel.deleteSelfAttendanceSubject(id) } }
        val onAttendanceDataChanged = remember(viewModel) { { viewModel.notifySelfAttendanceChanged() } }
        val onOpenAiFriend = remember(viewModel) { { viewModel.openAiFriendDialog() } }

        SelfAttendanceScreen(
            days = selfAttendanceDays,
            settings = selfAttendanceSettings,
            subjects = selfAttendanceSubjects,
            isDarkMode = isDark,
            isCloudAutoBackupEnabled = authUser != null,
            isAutoBackingUp = authUiState.isAutoBackingUp,
            onBack = onBack,
            onSaveDay = onSaveDay,
            onClearDay = onClearDay,
            onClearMonth = onClearMonth,
            onClearAll = onClearAll,
            onUpdateTitle = onUpdateTitle,
            onUpdateTargetPercent = onUpdateTargetPercent,
            onAddSubject = onAddSubject,
            onSwitchSubject = onSwitchSubject,
            onDeleteSubject = onDeleteSubject,
            onAttendanceDataChanged = onAttendanceDataChanged,
            attendanceRevision = selfAttendanceRevision,
            onOpenAiFriend = onOpenAiFriend
        )
    }
}

@Composable
private fun NotesOverlayHost(
    viewModel: ExpenseViewModel,
    isVisible: Boolean,
    isDark: Boolean
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = appHorizontalOverlayEnter(divisor = 5),
        exit = appHorizontalOverlayExit(divisor = 5)
    ) {
        val userNotes by viewModel.userNotes.collectAsStateWithLifecycle()
        val authUser by viewModel.authUser.collectAsStateWithLifecycle()
        val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()

        val onBack = remember(viewModel) { { viewModel.navigateBack(); Unit } }
        val onSaveNote = remember(viewModel) {
            { note: UserNote -> viewModel.saveUserNote(note) }
        }
        val onDeleteNote = remember(viewModel) { { id: String -> viewModel.deleteUserNote(id) } }
        val onTogglePin = remember(viewModel) { { id: String -> viewModel.togglePinUserNote(id) } }
        val onDuplicateNote = remember(viewModel) {
            { note: UserNote -> viewModel.duplicateUserNote(note) }
        }
        val onToggleChecklistItem = remember(viewModel) {
            { noteId: String, itemId: String -> viewModel.toggleNoteChecklistItem(noteId, itemId) }
        }
        val onCustomCategoriesChanged = remember(viewModel) {
            { viewModel.notifyNotesChanged() }
        }

        NotesScreen(
            notes = userNotes,
            isDarkMode = isDark,
            isCloudAutoBackupEnabled = authUser != null,
            isAutoBackingUp = authUiState.isAutoBackingUp,
            onBack = onBack,
            onSaveNote = onSaveNote,
            onDeleteNote = onDeleteNote,
            onTogglePin = onTogglePin,
            onDuplicateNote = onDuplicateNote,
            onToggleChecklistItem = onToggleChecklistItem,
            onNotesCustomCategoriesChanged = onCustomCategoriesChanged
        )
    }
}

@Composable
private fun RecentlyDeletedOverlayHost(
    viewModel: ExpenseViewModel,
    isVisible: Boolean,
    isDark: Boolean
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = appHorizontalOverlayEnter(divisor = 5),
        exit = appHorizontalOverlayExit(divisor = 5)
    ) {
        val trashItems by viewModel.recentlyDeletedItems.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()

        val onBack = remember(viewModel) { { viewModel.showRecentlyDeletedDialog.value = false } }
        val onRestoreItem = remember(viewModel) { { id: String -> viewModel.restoreRecentlyDeletedItem(id) } }
        val onRestoreAll = remember(viewModel) { { viewModel.restoreAllRecentlyDeleted() } }
        val onPermanentDeleteItem = remember(viewModel) { { id: String -> viewModel.permanentlyDeleteTrashItem(id) } }
        val onEmptyTrash = remember(viewModel) { { viewModel.emptyRecentlyDeleted() } }

        RecentlyDeletedOverlay(
            items = trashItems,
            language = settings.language,
            isDarkMode = isDark,
            onBack = onBack,
            onRestoreItem = onRestoreItem,
            onRestoreAll = onRestoreAll,
            onPermanentDeleteItem = onPermanentDeleteItem,
            onEmptyTrash = onEmptyTrash
        )
    }
}

@Composable
private fun AnalyticsFloatingOverlayHost(
    viewModel: ExpenseViewModel,
    isVisible: Boolean,
    isDark: Boolean
) {
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val onDismiss = remember(viewModel) { { viewModel.showAnalyticsWindow.value = false } }

    AnalyticsFloatingWindow(
        isOpen = isVisible,
        expenses = expenses,
        categories = categories,
        currencySymbol = settings.currencySymbol,
        language = settings.language,
        isDarkMode = isDark,
        onDismiss = onDismiss
    )
}

@Composable
private fun BudgetsFloatingOverlayHost(
    viewModel: ExpenseViewModel,
    isVisible: Boolean,
    isDark: Boolean
) {
    val budgets by viewModel.allBudgets.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val onDismiss = remember(viewModel) { { viewModel.showBudgetsWindow.value = false } }
    val onOpenAddBudget = remember(viewModel) {
        {
            viewModel.editingBudget.value = null
            viewModel.showBudgetDialog.value = true
        }
    }
    val onEditBudget = remember(viewModel) {
        { b: BudgetEntity ->
            viewModel.editingBudget.value = b
            viewModel.showBudgetDialog.value = true
        }
    }
    val onDeleteBudget = remember(viewModel) { { id: Long -> viewModel.deleteBudget(id) } }

    BudgetsFloatingWindow(
        isOpen = isVisible,
        budgets = budgets,
        categories = categories,
        expenses = expenses,
        currencySymbol = settings.currencySymbol,
        language = settings.language,
        isDarkMode = isDark,
        onDismiss = onDismiss,
        onOpenAddBudget = onOpenAddBudget,
        onEditBudget = onEditBudget,
        onDeleteBudget = onDeleteBudget
    )
}

@Composable
private fun AiMinimizedPillHost(
    viewModel: ExpenseViewModel,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val showAiFriendDialog by viewModel.showAiFriendDialog.collectAsStateWithLifecycle()
    val isAiFriendMinimized by viewModel.isAiFriendMinimized.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = showAiFriendDialog && isAiFriendMinimized,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(250, easing = AppSilkEase)
        ) + fadeIn(tween(210, easing = AppSilkEase)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(210, easing = AppExitEase)
        ) + fadeOut(tween(170, easing = AppExitEase)),
        modifier = modifier
    ) {
        val geminiLiveState by viewModel.geminiLiveState.collectAsStateWithLifecycle()
        val isAiSpeaking by viewModel.isAiSpeaking.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()

        val onExpand = remember(viewModel) { { viewModel.expandAiFriendDialog() } }
        val onClose = remember(viewModel) { { viewModel.closeAiFriendDialog() } }

        AiMinimizedSidePill(
            geminiLiveState = geminiLiveState,
            isAiSpeaking = isAiSpeaking,
            selectedVoiceId = settings.aiVoiceName,
            isDarkMode = isDark,
            onExpand = onExpand,
            onClose = onClose
        )
    }
}

/**
 * Isolated dialog host: each modal collects its supporting StateFlows ONLY while open,
 * preventing background 60Hz voice meters or database updates from invalidating closed dialogs.
 */
@Composable
private fun AppDialogsHost(
    viewModel: ExpenseViewModel,
    isDark: Boolean
) {
    val showExpenseDialog by viewModel.showExpenseDialog.collectAsStateWithLifecycle()
    if (showExpenseDialog) {
        val categories by viewModel.allCategories.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val editingExpense by viewModel.editingExpense.collectAsStateWithLifecycle()

        val onCloseExpense = remember(viewModel) {
            {
                viewModel.showExpenseDialog.value = false
                viewModel.editingExpense.value = null
            }
        }
        val onOpenAddCategory = remember(viewModel) {
            {
                viewModel.editingCategory.value = null
                viewModel.showCategoryDialog.value = true
            }
        }
        val onViewPhoto = remember(viewModel) { { path: String -> viewModel.previewPhotoPath.value = path } }
        val onSaveExpense = remember(viewModel) {
            { amount: Double, categoryId: String, subcategoryId: String?, description: String,
              expenseDate: String, expenseTime: String, paymentMethod: String, notes: String?,
              photoPath: String?, existingId: Long? ->
                viewModel.saveExpense(
                    amount, categoryId, subcategoryId, description,
                    expenseDate, expenseTime, paymentMethod, notes, photoPath, existingId
                )
            }
        }

        AddExpenseDialog(
            isOpen = true,
            onClose = onCloseExpense,
            categories = categories,
            currencySymbol = settings.currencySymbol,
            language = settings.language,
            isDarkMode = isDark,
            editingExpense = editingExpense,
            onOpenAddCategory = onOpenAddCategory,
            onViewPhoto = onViewPhoto,
            onSave = onSaveExpense
        )
    }

    val showNotificationsDialog by viewModel.showNotificationsDialog.collectAsStateWithLifecycle()
    if (showNotificationsDialog) {
        val notifications by viewModel.allNotifications.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()

        val onNotificationsEnabledChange = remember(viewModel) { { enabled: Boolean -> viewModel.setNotificationsEnabled(enabled) } }
        val onBudgetAlertsEnabledChange = remember(viewModel) { { enabled: Boolean -> viewModel.setBudgetAlertsEnabled(enabled) } }
        val onDailyReminderChange = remember(viewModel) {
            { enabled: Boolean, hour: Int, minute: Int -> viewModel.setDailyReminder(enabled, hour, minute) }
        }
        val onCloseNotifications = remember(viewModel) { { viewModel.showNotificationsDialog.value = false } }
        val onMarkRead = remember(viewModel) { { id: Long -> viewModel.markNotificationRead(id) } }
        val onMarkAllRead = remember(viewModel) { { viewModel.markAllNotificationsRead() } }
        val onDeleteNotification = remember(viewModel) { { id: Long -> viewModel.deleteNotification(id) } }
        val onClearAll = remember(viewModel) { { viewModel.clearAllNotifications() } }
        val onSendTestNotification = remember(viewModel) { { viewModel.sendTestNotification() } }
        val onOpenSettings = remember(viewModel) { { viewModel.setTab("settings") } }
        val onOpenBudgets = remember(viewModel) { { viewModel.setTab("budgets") } }

        NotificationsDialog(
            isOpen = true,
            notifications = notifications,
            language = settings.language,
            isDarkMode = isDark,
            notificationsEnabled = settings.notificationsEnabled,
            budgetAlertsEnabled = settings.budgetAlertsEnabled,
            dailyReminderEnabled = settings.dailyReminderEnabled,
            reminderHour = settings.reminderHour,
            reminderMinute = settings.reminderMinute,
            onNotificationsEnabledChange = onNotificationsEnabledChange,
            onBudgetAlertsEnabledChange = onBudgetAlertsEnabledChange,
            onDailyReminderChange = onDailyReminderChange,
            onClose = onCloseNotifications,
            onMarkRead = onMarkRead,
            onMarkAllRead = onMarkAllRead,
            onDeleteNotification = onDeleteNotification,
            onClearAll = onClearAll,
            onSendTestNotification = onSendTestNotification,
            onOpenSettings = onOpenSettings,
            onOpenBudgets = onOpenBudgets
        )
    }

    val previewPhotoPath by viewModel.previewPhotoPath.collectAsStateWithLifecycle()
    if (previewPhotoPath != null) {
        val onDismissPhoto = remember(viewModel) { { viewModel.previewPhotoPath.value = null } }
        PhotoPreviewDialog(
            photoPath = previewPhotoPath,
            isDarkMode = isDark,
            onDismiss = onDismissPhoto
        )
    }

    val showCategoryDialog by viewModel.showCategoryDialog.collectAsStateWithLifecycle()
    if (showCategoryDialog) {
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val editingCategory by viewModel.editingCategory.collectAsStateWithLifecycle()

        val onCloseCategory = remember(viewModel) {
            {
                viewModel.showCategoryDialog.value = false
                viewModel.editingCategory.value = null
            }
        }
        val onSaveCategory = remember(viewModel) {
            { id: String, name: String, nameBn: String, colorHex: String, icon: String,
              subcategories: String, isExisting: Boolean ->
                viewModel.saveCategory(id, name, nameBn, colorHex, icon, subcategories, isExisting)
            }
        }

        AddCategoryDialog(
            isOpen = true,
            onClose = onCloseCategory,
            language = settings.language,
            isDarkMode = isDark,
            editingCategory = editingCategory,
            onSave = onSaveCategory
        )
    }

    val showBudgetDialog by viewModel.showBudgetDialog.collectAsStateWithLifecycle()
    if (showBudgetDialog) {
        val categories by viewModel.allCategories.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val editingBudget by viewModel.editingBudget.collectAsStateWithLifecycle()

        val onCloseBudget = remember(viewModel) {
            {
                viewModel.showBudgetDialog.value = false
                viewModel.editingBudget.value = null
            }
        }
        val onSaveBudget = remember(viewModel) {
            { budgetType: String, categoryId: String?, amount: Double, upiAmount: Double, cashAmount: Double,
              periodStart: String, periodEnd: String, warningThreshold: Int, existingId: Long? ->
                viewModel.saveBudget(
                    budgetType = budgetType,
                    categoryId = categoryId,
                    amount = amount,
                    periodStart = periodStart,
                    periodEnd = periodEnd,
                    warningThreshold = warningThreshold,
                    existingId = existingId,
                    upiAmount = upiAmount,
                    cashAmount = cashAmount
                )
            }
        }

        AddBudgetDialog(
            isOpen = true,
            onClose = onCloseBudget,
            categories = categories,
            currencySymbol = settings.currencySymbol,
            language = settings.language,
            isDarkMode = isDark,
            editingBudget = editingBudget,
            onSave = onSaveBudget
        )
    }

    val showRecurringDialog by viewModel.showRecurringDialog.collectAsStateWithLifecycle()
    if (showRecurringDialog) {
        val categories by viewModel.allCategories.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val editingRecurring by viewModel.editingRecurring.collectAsStateWithLifecycle()

        val onCloseRecurring = remember(viewModel) {
            {
                viewModel.showRecurringDialog.value = false
                viewModel.editingRecurring.value = null
            }
        }
        val onSaveRecurring = remember(viewModel) {
            { title: String, amount: Double, categoryId: String, paymentMethod: String,
              frequency: String, dayOfMonth: Int?, notes: String?, existingId: Long? ->
                viewModel.saveRecurring(
                    title, amount, categoryId, paymentMethod, frequency, dayOfMonth, notes, existingId
                )
            }
        }

        AddRecurringDialog(
            isOpen = true,
            onClose = onCloseRecurring,
            categories = categories,
            currencySymbol = settings.currencySymbol,
            language = settings.language,
            isDarkMode = isDark,
            editingRecurring = editingRecurring,
            onSave = onSaveRecurring
        )
    }

    val deleteConfirmExpense by viewModel.showDeleteConfirm.collectAsStateWithLifecycle()
    if (deleteConfirmExpense != null) {
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val latestDeleteExpense by rememberUpdatedState(deleteConfirmExpense)
        val onConfirmDelete: () -> Unit = remember(viewModel) {
            {
                latestDeleteExpense?.let { viewModel.deleteExpense(it.id) }
            }
        }
        val onDismissDelete = remember(viewModel) { { viewModel.showDeleteConfirm.value = null } }
        DeleteConfirmDialog(
            expense = deleteConfirmExpense,
            language = settings.language,
            currencySymbol = settings.currencySymbol,
            isDarkMode = isDark,
            onConfirm = onConfirmDelete,
            onDismiss = onDismissDelete
        )
    }

    val showInstallDialog by viewModel.showInstallDialog.collectAsStateWithLifecycle()
    if (showInstallDialog) {
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val onCloseInstall = remember(viewModel) { { viewModel.showInstallDialog.value = false } }
        InstallGuideDialog(
            isOpen = true,
            onClose = onCloseInstall,
            language = settings.language,
            isDarkMode = isDark
        )
    }

    val showAiFriendDialog by viewModel.showAiFriendDialog.collectAsStateWithLifecycle()
    if (showAiFriendDialog) {
        val isAiFriendMinimized by viewModel.isAiFriendMinimized.collectAsStateWithLifecycle()
        val aiFriendUiState by viewModel.aiFriendUiState.collectAsStateWithLifecycle()
        val geminiLiveState by viewModel.geminiLiveState.collectAsStateWithLifecycle()
        val isAiSpeaking by viewModel.isAiSpeaking.collectAsStateWithLifecycle()
        val isAiSynthesizing by viewModel.isAiSynthesizing.collectAsStateWithLifecycle()
        val aiSpeechLevel by viewModel.aiSpeechLevel.collectAsStateWithLifecycle()
        val aiVoiceError by viewModel.aiVoiceError.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()

        val onMinimize = remember(viewModel) { { viewModel.minimizeAiFriendDialog() } }
        val onClose = remember(viewModel) { { viewModel.closeAiFriendDialog() } }
        val onSendMessage = remember(viewModel) { { msg: String -> viewModel.sendAiFriendMessage(msg) } }
        val onStartLiveCall = remember(viewModel) { { viewModel.startGeminiLiveCall() } }
        val onStartListeningNow = remember(viewModel) { { viewModel.startOfflineMicNow() } }
        val onStopLiveCall = remember(viewModel) { { viewModel.stopGeminiLiveCall() } }
        val onListeningChanged = remember(viewModel) { { active: Boolean -> viewModel.setAiListening(active) } }
        val onLiveTranscriptChanged = remember(viewModel) { { text: String -> viewModel.updateLiveUserTranscript(text) } }
        val onMicLevelChanged = remember(viewModel) { { level: Float -> viewModel.updateOfflineMicLevel(level) } }
        val onStopVoice = remember(viewModel) { { viewModel.stopAiVoice() } }
        val onReplayMessage = remember(viewModel) { { text: String -> viewModel.replayAiMessage(text) } }
        val onSelectVoice = remember(viewModel) { { voice: String -> viewModel.setAiVoiceName(voice) } }
        val onSelectAiLanguage = remember(viewModel) { { lang: String -> viewModel.setAiLanguageMode(lang) } }
        val onPreviewVoice = remember(viewModel) { { voice: String -> viewModel.previewAiVoice(voice) } }
        val onRemoveMemoryFact = remember(viewModel) { { fact: String -> viewModel.removeLearnedFact(fact) } }
        val onClearMemory = remember(viewModel) { { viewModel.clearAiMemory() } }
        val onDismissError = remember(viewModel) { { viewModel.clearAiError() } }
        val onOpenManualAddExpense = remember(viewModel) {
            {
                viewModel.editingExpense.value = null
                viewModel.showExpenseDialog.value = true
            }
        }

        AiFriendDialog(
            isOpen = true,
            isMinimized = isAiFriendMinimized,
            isDarkMode = isDark,
            uiState = aiFriendUiState,
            geminiLiveState = geminiLiveState,
            isAiSpeaking = isAiSpeaking,
            isAiSynthesizing = isAiSynthesizing,
            aiSpeechLevel = aiSpeechLevel,
            aiVoiceError = aiVoiceError,
            selectedVoiceId = settings.aiVoiceName,
            aiLanguageMode = settings.aiLanguageMode,
            onMinimize = onMinimize,
            onClose = onClose,
            onSendMessage = onSendMessage,
            onStartLiveCall = onStartLiveCall,
            onStartListeningNow = onStartListeningNow,
            onStopLiveCall = onStopLiveCall,
            onListeningChanged = onListeningChanged,
            onLiveTranscriptChanged = onLiveTranscriptChanged,
            onMicLevelChanged = onMicLevelChanged,
            onStopVoice = onStopVoice,
            onReplayMessage = onReplayMessage,
            onSelectVoice = onSelectVoice,
            onSelectAiLanguage = onSelectAiLanguage,
            onPreviewVoice = onPreviewVoice,
            onRemoveMemoryFact = onRemoveMemoryFact,
            onClearMemory = onClearMemory,
            onDismissError = onDismissError,
            onOpenManualAddExpense = onOpenManualAddExpense
        )
    }
}
