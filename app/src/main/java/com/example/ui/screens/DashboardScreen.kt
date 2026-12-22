package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.components.NotesBadgeIcon
import com.example.ui.components.SelfAttendanceBadgeIcon
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

@Immutable
data class DailyTrendItem(
    val isoDate: String,
    val dayNumber: String,
    val dateLabel: String,
    val weekdayShort: String,
    val weekdayInitial: String,
    val amount: Double,
    val formattedAmount: String = "",
    val compactAmountLabel: String = "",
    val barHeightDp: Float = 4f,
    val hasAmount: Boolean = false,
    val isToday: Boolean = false
)

@Immutable
private data class RecentExpenseRowUi(
    val expense: ExpenseEntity,
    val catName: String,
    val catColor: Color,
    val catIcon: ImageVector,
    val dateSubtitle: String,
    val formattedAmount: String
)

private val DashboardPeriods = listOf(
    "today" to "Today's Expenses",
    "yesterday" to "Yesterday's Expenses",
    "this_week" to "This Week's Expenses",
    "this_month" to "This Month's Expenses",
    "last_month" to "Last Month's Expenses",
    "this_quarter" to "This Quarter's Expenses",
    "this_year" to "This Year's Expenses",
    "all_time" to "All-Time Expenses",
    "custom" to "Custom Date"
)

private val DashShape26 = RoundedCornerShape(26.dp)
private val DashShape22 = RoundedCornerShape(22.dp)
private val DashShape20 = RoundedCornerShape(20.dp)
private val DashShape18 = RoundedCornerShape(18.dp)
private val DashShape16 = RoundedCornerShape(16.dp)
private val DashShape15 = RoundedCornerShape(15.dp)
private val DashShape14 = RoundedCornerShape(14.dp)
private val DashShape12 = RoundedCornerShape(12.dp)
private val DashShape11 = RoundedCornerShape(11.dp)
private val DashShape10 = RoundedCornerShape(10.dp)
private val DashShape9 = RoundedCornerShape(9.dp)
private val DashShape8 = RoundedCornerShape(8.dp)
private val DashShape6 = RoundedCornerShape(6.dp)

@Composable
fun DashboardScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    dateRangeMode: String,
    customStartDate: String = "",
    customEndDate: String = "",
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean = true,
    onPeriodSelected: (String) -> Unit,
    onCustomPeriodSelected: (String, String) -> Unit = { _, _ -> },
    onOpenAddExpense: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onViewPhoto: (String) -> Unit = {},
    onOpenSelfAttendance: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onVerticalScrollChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Slate400 else Color(0xFF64748B)

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    // Time period date bounds
    val todayBounds = remember { AppFormatters.getDateBounds("today") }
    val thisWeekBounds = remember { AppFormatters.getDateBounds("this_week") }
    val thisMonthBounds = remember { AppFormatters.getDateBounds("this_month") }
    val lastMonthBounds = remember { AppFormatters.getDateBounds("last_month") }
    val thisQuarterBounds = remember { AppFormatters.getDateBounds("this_quarter") }
    val thisYearBounds = remember { AppFormatters.getDateBounds("this_year") }
    val selectedBounds = remember(dateRangeMode, customStartDate, customEndDate) {
        if (dateRangeMode == "custom") {
            val s = customStartDate.ifBlank { thisMonthBounds.startDate }
            val e = customEndDate.ifBlank { thisMonthBounds.endDate }
            AppFormatters.getDateBounds("custom", s, e)
        } else {
            AppFormatters.getDateBounds(dateRangeMode)
        }
    }
    val currentPeriodBadgeText = remember(dateRangeMode, selectedBounds) {
        if (dateRangeMode == "custom") {
            "${AppFormatters.formatDateDisplay(selectedBounds.startDate)} → ${AppFormatters.formatDateDisplay(selectedBounds.endDate)}"
        } else {
            DashboardPeriods.find { it.first == dateRangeMode }?.second?.uppercase() ?: "THIS MONTH'S EXPENSES"
        }
    }

    // Single-pass O(N) calculation of all dashboard metrics, top categories, payment stats, recent 6, and daily trend
    // Synchronous fast-path for <= 150 rows (zero frame delay); background Dispatchers.Default for larger ledgers (120Hz UI)
    val useSyncMetrics = expenses.size <= 150
    val syncBundle = remember(
        if (useSyncMetrics) expenses else null,
        if (useSyncMetrics) categoryMap else null,
        if (useSyncMetrics) dateRangeMode else "",
        if (useSyncMetrics) currencySymbol else "",
        todayBounds, thisWeekBounds, thisMonthBounds, lastMonthBounds, thisQuarterBounds, thisYearBounds, selectedBounds
    ) {
        if (useSyncMetrics) {
            computeDashboardMetrics(
                expenses = expenses,
                categoryMap = categoryMap,
                dateRangeMode = dateRangeMode,
                currencySymbol = currencySymbol,
                todayBounds = todayBounds,
                thisWeekBounds = thisWeekBounds,
                thisMonthBounds = thisMonthBounds,
                lastMonthBounds = lastMonthBounds,
                thisQuarterBounds = thisQuarterBounds,
                thisYearBounds = thisYearBounds,
                selectedBounds = selectedBounds
            )
        } else {
            null
        }
    }
    var asyncBundle by remember { mutableStateOf<DashboardComputedBundle?>(null) }
    LaunchedEffect(
        expenses, categoryMap, dateRangeMode, currencySymbol,
        todayBounds, thisWeekBounds, thisMonthBounds, lastMonthBounds, thisQuarterBounds, thisYearBounds, selectedBounds
    ) {
        if (expenses.size > 150) {
            asyncBundle = withContext(Dispatchers.Default) {
                computeDashboardMetrics(
                    expenses = expenses,
                    categoryMap = categoryMap,
                    dateRangeMode = dateRangeMode,
                    currencySymbol = currencySymbol,
                    todayBounds = todayBounds,
                    thisWeekBounds = thisWeekBounds,
                    thisMonthBounds = thisMonthBounds,
                    lastMonthBounds = lastMonthBounds,
                    thisQuarterBounds = thisQuarterBounds,
                    thisYearBounds = thisYearBounds,
                    selectedBounds = selectedBounds
                )
            }
        }
    }
    val emptyFallbackBundle = remember(currencySymbol) {
        val zeroStr = AppFormatters.formatAmount(0.0, currencySymbol, showDecimals = false)
        DashboardComputedBundle(
            todayTotal = 0.0,
            thisWeekTotal = 0.0,
            thisMonthTotal = 0.0,
            lastMonthTotal = 0.0,
            thisQuarterTotal = 0.0,
            thisYearTotal = 0.0,
            allTimeTotal = 0.0,
            formattedTodayTotal = zeroStr,
            formattedThisWeekTotal = zeroStr,
            formattedThisMonthTotal = zeroStr,
            formattedLastMonthTotal = zeroStr,
            formattedThisQuarterTotal = zeroStr,
            formattedThisYearTotal = zeroStr,
            formattedAllTimeTotal = zeroStr,
            formattedPeriodTotal = zeroStr,
            formattedZeroAmount = zeroStr,
            earliestExpenseDate = null,
            periodTotal = 0.0,
            periodCategoryTotals = emptyMap(),
            topCategories = emptyList(),
            mostUsedMethod = "None",
            weekendSpendPct = 0,
            recentExpenses = emptyList(),
            dailyTrendData = emptyList(),
            dailyTrendSubtitle = ""
        )
    }
    val dashboardMetrics = syncBundle ?: asyncBundle ?: emptyFallbackBundle

    val todayTotal = dashboardMetrics.todayTotal
    val thisWeekTotal = dashboardMetrics.thisWeekTotal
    val thisMonthTotal = dashboardMetrics.thisMonthTotal
    val lastMonthTotal = dashboardMetrics.lastMonthTotal
    val thisQuarterTotal = dashboardMetrics.thisQuarterTotal
    val thisYearTotal = dashboardMetrics.thisYearTotal
    val allTimeTotal = dashboardMetrics.allTimeTotal
    val earliestExpenseDate = dashboardMetrics.earliestExpenseDate
    val periodTotal = dashboardMetrics.periodTotal
    val topCategoriesList = dashboardMetrics.topCategories
    val mostUsedMethod = dashboardMetrics.mostUsedMethod
    val weekendSpendPct = dashboardMetrics.weekendSpendPct
    val recentExpenses = dashboardMetrics.recentExpenses
    val dailyTrendData = dashboardMetrics.dailyTrendData
    val dailyTrendSubtitle = dashboardMetrics.dailyTrendSubtitle

    val monthDeltaPercent = remember(thisMonthTotal, lastMonthTotal) {
        when {
            lastMonthTotal == 0.0 && thisMonthTotal == 0.0 -> 0
            lastMonthTotal == 0.0 -> 100
            else -> (((thisMonthTotal - lastMonthTotal) / lastMonthTotal) * 100).toInt()
        }
    }

    val periodDaysCount = remember(dateRangeMode, earliestExpenseDate, selectedBounds) {
        if (dateRangeMode == "custom") {
            ((AppFormatters.daysBetweenIsoDates(selectedBounds.startDate, selectedBounds.endDate) ?: 0) + 1).coerceAtLeast(1)
        } else {
            AppFormatters.getPeriodDayCount(dateRangeMode, earliestExpenseDate)
        }
    }
    val dailyAverage = remember(periodTotal, periodDaysCount) {
        if (periodTotal <= 0.0) 0.0 else (periodTotal / periodDaysCount.toDouble()).coerceAtLeast(0.0)
    }
    val formattedDailyAverage = remember(dailyAverage, currencySymbol) {
        AppFormatters.formatAmount(dailyAverage, currencySymbol, showDecimals = false)
    }

    // Highest spending category computed from single-pass category totals
    val highestCategoryEntry = remember(dashboardMetrics.periodCategoryTotals) {
        dashboardMetrics.periodCategoryTotals.maxByOrNull { it.value }
    }
    val highestCategoryName = highestCategoryEntry?.let { categoryMap[it.key]?.name ?: "Other" } ?: "None"
    val highestCategoryAmount = highestCategoryEntry?.value ?: 0.0
    val highestCategoryPct = if (periodTotal > 0.0 && highestCategoryAmount > 0.0) {
        ((highestCategoryAmount / periodTotal) * 100).toInt()
    } else {
        0
    }
    val formattedHighestCategorySub = remember(highestCategoryAmount, highestCategoryPct, currencySymbol) {
        "${AppFormatters.formatAmount(highestCategoryAmount, currencySymbol, showDecimals = false)} ($highestCategoryPct%)"
    }
    val highestCategoryIcon = resolveDashboardCategoryIcon(
        highestCategoryEntry?.key,
        highestCategoryEntry?.let { categoryMap[it.key]?.icon }
    )

    // Budget
    val activeDashboardBudget = remember(budgets) {
        budgets.find { it.budgetType == "monthly" } ?: budgets.firstOrNull()
    }
    val isCustomBudgetPeriod = remember(activeDashboardBudget, thisMonthBounds) {
        activeDashboardBudget != null &&
            activeDashboardBudget.periodStart.isNotBlank() &&
            activeDashboardBudget.periodEnd.isNotBlank() &&
            (activeDashboardBudget.periodStart != thisMonthBounds.startDate ||
                activeDashboardBudget.periodEnd != thisMonthBounds.endDate)
    }
    val dashboardBudgetSpent = remember(activeDashboardBudget, isCustomBudgetPeriod, expenses, thisMonthTotal) {
        if (activeDashboardBudget == null) {
            thisMonthTotal
        } else if (activeDashboardBudget.budgetType == "monthly" && !isCustomBudgetPeriod) {
            thisMonthTotal
        } else {
            val hasPeriod = activeDashboardBudget.periodStart.isNotBlank() && activeDashboardBudget.periodEnd.isNotBlank()
            expenses.sumOf { exp ->
                val inRange = !hasPeriod || (exp.expenseDate >= activeDashboardBudget.periodStart && exp.expenseDate <= activeDashboardBudget.periodEnd)
                val matchesType = activeDashboardBudget.budgetType == "monthly" || exp.categoryId == activeDashboardBudget.categoryId
                if (inRange && matchesType) exp.amount else 0.0
            }
        }
    }
    val monthlyBudgetAmount = activeDashboardBudget?.amount ?: 0.0
    val budgetPercent = if (monthlyBudgetAmount > 0.0) ((dashboardBudgetSpent / monthlyBudgetAmount) * 100).toInt() else 0
    val budgetRemaining = (monthlyBudgetAmount - dashboardBudgetSpent).coerceAtLeast(0.0)
    val formattedMonthlyBudgetAmount = remember(monthlyBudgetAmount, currencySymbol) {
        AppFormatters.formatAmount(monthlyBudgetAmount, currencySymbol, showDecimals = false)
    }
    val formattedDashboardBudgetSpent = remember(dashboardBudgetSpent, currencySymbol) {
        AppFormatters.formatAmount(dashboardBudgetSpent, currencySymbol, showDecimals = false)
    }
    val formattedBudgetRemaining = remember(budgetRemaining, currencySymbol) {
        AppFormatters.formatAmount(budgetRemaining, currencySymbol, showDecimals = false)
    }

    val (currentMonthName, currentQuarterStr, currentYearStr) = remember(todayBounds.startDate) {
        val packed = AppFormatters.parseIsoYmdPacked(todayBounds.startDate)
        val year = if (packed != 0) AppFormatters.packedYear(packed) else 2026
        val month1Based = if (packed != 0) AppFormatters.packedMonth(packed) else 1
        val monthStr = "${AppFormatters.formatMonthFullName(month1Based)} $year"
        val qStr = when (((month1Based - 1) / 3) + 1) {
            1 -> "Q1 (Jan - Mar)"
            2 -> "Q2 (Apr - Jun)"
            3 -> "Q3 (Jul - Sep)"
            else -> "Q4 (Oct - Dec)"
        }
        val yStr = "Year $year"
        Triple(monthStr, qStr, yStr)
    }
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling -> onVerticalScrollChanged(scrolling) }
    }

    // Progressive 3-frame staging: Frame 0 fills the initial viewport immediately, then mounts
    // remaining sections across the next 2 vsync frames (~16-32ms) and keeps them alive in GPU
    // RenderNodes so subsequent up/down flinging has zero teardown or recomposition hitches.
    var mountStage by rememberSaveable { mutableIntStateOf(if (scrollState.value > 0) 2 else 0) }
    LaunchedEffect(Unit) {
        if (mountStage < 1) {
            withFrameNanos { }
            mountStage = 1
        }
        if (mountStage < 2) {
            withFrameNanos { }
            mountStage = 2
        }
    }

    val badgeBg = remember(isDarkMode) {
        if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9)
    }
    val badgeBorder = remember(isDarkMode) {
        if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)
    }
    val onNavigateToReports = remember(onNavigateToTab) { { onNavigateToTab("reports") } }
    val onNavigateToBudgets = remember(onNavigateToTab) { { onNavigateToTab("budgets") } }
    val onNavigateToAnalytics = remember(onNavigateToTab) { { onNavigateToTab("analytics") } }
    val onNavigateToCategories = remember(onNavigateToTab) { { onNavigateToTab("categories") } }
    val onNavigateToTransactions = remember(onNavigateToTab) { { onNavigateToTab("transactions") } }
    val catTrackColor = remember(isDarkMode) {
        if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 108.dp)
    ) {
        // 1. Liquid Glass Hero Card
        DashboardHeroCard(
            currentPeriodBadgeText = currentPeriodBadgeText,
            dateRangeMode = dateRangeMode,
            customStartDate = selectedBounds.startDate,
            customEndDate = selectedBounds.endDate,
            periodDaysCount = periodDaysCount,
            formattedPeriodTotal = dashboardMetrics.formattedPeriodTotal,
            monthDeltaPercent = monthDeltaPercent,
            formattedLastMonthTotal = dashboardMetrics.formattedLastMonthTotal,
            isDarkMode = isDarkMode,
            language = language,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onPeriodSelected = onPeriodSelected,
            onCustomPeriodSelected = onCustomPeriodSelected,
            onOpenSelfAttendance = onOpenSelfAttendance,
            onOpenNotes = onOpenNotes,
            onOpenAddExpense = onOpenAddExpense,
            onNavigateToReports = onNavigateToReports
        )

        // 2. Section Header: FINANCIAL SUMMARY OVERVIEW
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(language, "FINANCIAL SUMMARY OVERVIEW", "আর্থিক সারসংক্ষেপ", "वित्तीय सारांश"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = textSecondary,
                letterSpacing = 0.6.sp
            )
            Text(
                text = AppStrings.pick(language, "Calculated in real-time", "রিয়েল-টাইমে হিসাব", "रियल-टाइम गणना"),
                fontSize = 11.sp,
                color = if (isDarkMode) Slate500 else Color(0xFF94A3B8)
            )
        }

        // 3. Summary Metric Rows 1..3 (visible on initial viewport)
        DashboardSummaryMetricRow(
            leftTitle = AppStrings.t("today_spent", language),
            leftAmount = dashboardMetrics.formattedTodayTotal,
            leftSubtitle = AppStrings.pick(language, "Current calendar day", "আজকের দিন", "आज का दिन"),
            leftIcon = Icons.Default.Schedule,
            leftTint = MintPrimary,
            rightTitle = AppStrings.t("this_week_spent", language),
            rightAmount = dashboardMetrics.formattedThisWeekTotal,
            rightSubtitle = AppStrings.pick(language, "Mon to Sun this week", "চলতি সপ্তাহের মোট", "इस सप्ताह का कुल"),
            rightIcon = Icons.Default.CalendarToday,
            rightTint = Color(0xFF06B6D4),
            isDarkMode = isDarkMode
        )

        DashboardSummaryMetricRow(
            leftTitle = AppStrings.t("this_month_spent", language),
            leftAmount = dashboardMetrics.formattedThisMonthTotal,
            leftSubtitle = currentMonthName,
            leftIcon = Icons.Default.LocalAtm,
            leftTint = Color(0xFF3B82F6),
            rightTitle = AppStrings.t("this_quarter_spent", language),
            rightAmount = dashboardMetrics.formattedThisQuarterTotal,
            rightSubtitle = currentQuarterStr,
            rightIcon = Icons.Default.LocalFireDepartment,
            rightTint = Color(0xFFF97316),
            isDarkMode = isDarkMode
        )

        DashboardSummaryMetricRow(
            leftTitle = AppStrings.t("this_year_spent", language),
            leftAmount = dashboardMetrics.formattedThisYearTotal,
            leftSubtitle = currentYearStr,
            leftIcon = Icons.Default.DateRange,
            leftTint = Color(0xFFA855F7),
            rightTitle = AppStrings.t("all_time_spent", language),
            rightAmount = dashboardMetrics.formattedAllTimeTotal,
            rightSubtitle = AppStrings.pick(language, "${expenses.size} Total records", "মোট ${expenses.size} টি রেকর্ড", "कुल ${expenses.size} रिकॉर्ड"),
            rightIcon = Icons.Default.AccountBalanceWallet,
            rightTint = Color(0xFF64748B),
            isDarkMode = isDarkMode
        )

        if (mountStage >= 1) {
            DashboardSummaryMetricRow(
                leftTitle = AppStrings.t("highest_category", language),
                leftAmount = highestCategoryName,
                leftSubtitle = formattedHighestCategorySub,
                leftIcon = highestCategoryIcon,
                leftTint = Color(0xFFF43F5E),
                leftIsTextAmount = true,
                leftSubtitleColor = if (highestCategoryAmount > 0.0) RoseExpense else textSecondary,
                rightTitle = AppStrings.t("daily_average", language),
                rightAmount = formattedDailyAverage,
                rightSubtitle = AppStrings.pick(language, "Per day in this period", "এই সময়ে দৈনিক গড়", "इस अवधि में दैनिक औसत"),
                rightIcon = when (currencySymbol) {
                    "₹" -> Icons.Default.CurrencyRupee
                    "$" -> Icons.Default.AttachMoney
                    else -> Icons.Default.Payments
                },
                rightTint = MintPrimary,
                isDarkMode = isDarkMode
            )

            // 4. Budget Status Card (Monthly or Custom Date)
            val dashboardBudgetCategoryName = activeDashboardBudget?.categoryId?.let { cid ->
                val cat = categoryMap[cid]
                if (language == "bn") (cat?.nameBn ?: cat?.name) else cat?.name
            }
            val dashboardBudgetTitle = when {
                activeDashboardBudget == null -> AppStrings.pick(language, "Monthly Budget Status", "মাসিক বাজেট অবস্থা", "मासिक बजट स्थिति")
                activeDashboardBudget.budgetType == "monthly" && isCustomBudgetPeriod -> AppStrings.pick(language, "Custom Budget Status", "কাস্টম বাজেট অবস্থা", "कस्टम बजट स्थिति")
                activeDashboardBudget.budgetType == "monthly" -> AppStrings.pick(language, "Monthly Budget Status", "মাসিক বাজেট অবস্থা", "मासिक बजट स्थिति")
                isCustomBudgetPeriod -> "${dashboardBudgetCategoryName ?: AppStrings.pick(language, "Category", "ক্যাটাগরি", "श्रेणी")} (${AppStrings.pick(language, "Custom", "কাস্টম", "कस्टम")})"
                else -> "${dashboardBudgetCategoryName ?: AppStrings.pick(language, "Category", "ক্যাটাগরি", "श्रेणी")} ${AppStrings.pick(language, "Budget", "বাজেট", "बजट")}"
            }
            val dashboardBudgetSubtitle = if (activeDashboardBudget != null && isCustomBudgetPeriod) {
                val rangeStr = "${AppFormatters.formatDateDisplay(activeDashboardBudget.periodStart)} → ${AppFormatters.formatDateDisplay(activeDashboardBudget.periodEnd)}"
                val rawDaysLeft = AppFormatters.daysBetweenIsoDates(todayBounds.startDate, activeDashboardBudget.periodEnd)
                when {
                    rawDaysLeft != null && rawDaysLeft < 0 -> AppStrings.pick(language, "$rangeStr (Ended)", "$rangeStr (সময় শেষ)", "$rangeStr (समाप्त)")
                    rawDaysLeft != null -> {
                        val d = rawDaysLeft.coerceAtLeast(1)
                        AppStrings.pick(language, "$rangeStr ($d days left)", "$rangeStr ($d দিন বাকি)", "$rangeStr ($d दिन शेष)")
                    }
                    else -> rangeStr
                }
            } else {
                AppStrings.pick(language, "$currentMonthName Spending Limit", "$currentMonthName খরচের সীমা", "$currentMonthName खर्च सीमा")
            }

            DashboardBudgetCard(
                title = dashboardBudgetTitle,
                subtitle = dashboardBudgetSubtitle,
                isCustomPeriod = isCustomBudgetPeriod,
                monthlyBudgetAmount = monthlyBudgetAmount,
                formattedMonthlyBudgetAmount = formattedMonthlyBudgetAmount,
                formattedTotalSpent = formattedDashboardBudgetSpent,
                budgetPercent = budgetPercent,
                formattedBudgetRemaining = formattedBudgetRemaining,
                isDarkMode = isDarkMode,
                language = language,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onNavigateToBudgets = onNavigateToBudgets
            )

            // 5. Daily Spending Trend Card
            DailySpendingTrendCard(
                dateRangeMode = dateRangeMode,
                dailyTrendData = dailyTrendData,
                dailyTrendSubtitle = dailyTrendSubtitle,
                currencySymbol = currencySymbol,
                isDarkMode = isDarkMode,
                language = language,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onNavigateToAnalytics = onNavigateToAnalytics,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        if (mountStage >= 2) {
            // 6. Top Categories Card (single GPU-cached LiquidGlass card)
            DashboardTopCategoriesCard(
                topCategoriesList = topCategoriesList,
                formattedZeroAmount = dashboardMetrics.formattedZeroAmount,
                mostUsedMethod = mostUsedMethod,
                weekendSpendPct = weekendSpendPct,
                isDarkMode = isDarkMode,
                language = language,
                catTrackColor = catTrackColor,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onNavigateToCategories = onNavigateToCategories
            )

            // 7. Recent Transactions Card (single GPU-cached LiquidGlass card)
            DashboardRecentTransactionsCard(
                recentExpenses = recentExpenses,
                totalExpenseCount = expenses.size,
                formattedZeroAmount = dashboardMetrics.formattedZeroAmount,
                isDarkMode = isDarkMode,
                language = language,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                badgeBg = badgeBg,
                badgeBorder = badgeBorder,
                onNavigateToTransactions = onNavigateToTransactions,
                onEditExpense = onEditExpense,
                onViewPhoto = onViewPhoto
            )
        }
    }
}

@Composable
private fun DashboardHeroCard(
    currentPeriodBadgeText: String,
    dateRangeMode: String,
    customStartDate: String,
    customEndDate: String,
    periodDaysCount: Int,
    formattedPeriodTotal: String,
    monthDeltaPercent: Int,
    formattedLastMonthTotal: String,
    isDarkMode: Boolean,
    language: String,
    textPrimary: Color,
    textSecondary: Color,
    onPeriodSelected: (String) -> Unit,
    onCustomPeriodSelected: (String, String) -> Unit,
    onOpenSelfAttendance: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onNavigateToReports: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .graphicsLayer()
            .liquidGlassHeroCard(isDarkMode = isDarkMode, shape = DashShape26)
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PeriodSelectorPill(
                        currentPeriodBadgeText = currentPeriodBadgeText,
                        dateRangeMode = dateRangeMode,
                        customStartDate = customStartDate,
                        customEndDate = customEndDate,
                        language = language,
                        isDarkMode = isDarkMode,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onPeriodSelected = onPeriodSelected,
                        onCustomPeriodSelected = onCustomPeriodSelected
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = AppStrings.pick(language, "Total Spending", "মোট খরচ", "कुल खर्च"),
                        fontSize = 13.sp,
                        color = textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = DashShape20,
                                isSelected = false,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onOpenSelfAttendance)
                            .padding(horizontal = 8.dp, vertical = 4.5.dp)
                            .testTag("self_attendance_quick_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SelfAttendanceBadgeIcon(size = 20.dp)
                        Text(
                            text = AppStrings.pick(language, "Self Attendance", "সেলফ অ্যাটেন্ডেন্স", "सेल्फ अटेंडेंस"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = DashShape20,
                                isSelected = false,
                                accentColor = Color(0xFFFF8F00)
                            )
                            .clickable(onClick = onOpenNotes)
                            .padding(horizontal = 8.dp, vertical = 4.5.dp)
                            .testTag("notes_quick_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        NotesBadgeIcon(size = 20.dp)
                        Text(
                            text = AppStrings.pick(language, "My Notes", "আমার নোট", "मेरे नोट्स"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = formattedPeriodTotal,
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            val isIncrease = monthDeltaPercent > 0
            val deltaColor = if (isIncrease) RoseExpense else MintPrimary
            val deltaArrow = when {
                monthDeltaPercent > 0 -> "↗"
                monthDeltaPercent < 0 -> "↘"
                else -> "→"
            }
            val deltaSign = if (monthDeltaPercent > 0) "+" else ""
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = DashShape10,
                            isSelected = true,
                            accentColor = deltaColor
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$deltaArrow $deltaSign$monthDeltaPercent%",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor
                    )
                }
                Text(
                    text = if (dateRangeMode == "custom") {
                        AppStrings.pick(
                            language,
                            "$periodDaysCount days · Custom period",
                            "$periodDaysCount দিন · কাস্টম সময়কাল",
                            "$periodDaysCount दिन · कस्टम अवधि"
                        )
                    } else {
                        "vs Last Month ($formattedLastMonthTotal)"
                    },
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .liquidGlassButton(
                            isDarkMode = isDarkMode,
                            shape = DashShape15,
                            accentColor = MintPrimary
                        )
                        .clickable(onClick = onOpenAddExpense)
                        .testTag("hero_record_expense_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = Color(0xFF062322)
                        )
                        Text(
                            text = AppStrings.t("add_expense", language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF062322)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = DashShape15,
                            isSelected = false
                        )
                        .clickable(onClick = onNavigateToReports),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Full Report", "সম্পূর্ণ রিপোর্ট", "पूरी रिपोर्ट"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = textPrimary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSummaryMetricRow(
    leftTitle: String,
    leftAmount: String,
    leftSubtitle: String,
    leftIcon: ImageVector,
    leftTint: Color,
    rightTitle: String,
    rightAmount: String,
    rightSubtitle: String,
    rightIcon: ImageVector,
    rightTint: Color,
    isDarkMode: Boolean,
    leftIsTextAmount: Boolean = false,
    leftSubtitleColor: Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .graphicsLayer(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenshotMetricCard(
            title = leftTitle,
            amount = leftAmount,
            subtitle = leftSubtitle,
            icon = leftIcon,
            iconTint = leftTint,
            isTextAmount = leftIsTextAmount,
            subtitleColor = leftSubtitleColor,
            isDarkMode = isDarkMode,
            modifier = Modifier.weight(1f)
        )
        ScreenshotMetricCard(
            title = rightTitle,
            amount = rightAmount,
            subtitle = rightSubtitle,
            icon = rightIcon,
            iconTint = rightTint,
            isDarkMode = isDarkMode,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DashboardBudgetCard(
    title: String,
    subtitle: String,
    isCustomPeriod: Boolean,
    monthlyBudgetAmount: Double,
    formattedMonthlyBudgetAmount: String,
    formattedTotalSpent: String,
    budgetPercent: Int,
    formattedBudgetRemaining: String,
    isDarkMode: Boolean,
    language: String,
    textPrimary: Color,
    textSecondary: Color,
    onNavigateToBudgets: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .graphicsLayer()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = DashShape22)
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .liquidGlassIconBox(isDarkMode, MintPrimary, DashShape11),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCustomPeriod) Icons.Default.CalendarMonth else Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = DashShape11,
                        isSelected = true,
                        accentColor = MintPrimary
                    )
                    .clickable(onClick = onNavigateToBudgets)
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .testTag("dashboard_manage_budget_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = AppStrings.pick(language, "Manage", "ম্যানেজ", "मैनेज"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassInset(isDarkMode, DashShape14)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = AppStrings.pick(language, "Target Limit", "নির্ধারিত সীমা", "लक्ष्य सीमा"),
                        fontSize = 10.5.sp,
                        color = textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = formattedMonthlyBudgetAmount,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassInset(
                        isDarkMode = isDarkMode,
                        shape = DashShape14,
                        accentTint = if (budgetPercent > 90) RoseExpense else MintPrimary
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = AppStrings.pick(language, "Total Spent", "মোট খরচ", "कुल खर्च"),
                        fontSize = 10.5.sp,
                        color = textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = formattedTotalSpent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (budgetPercent > 90) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(language, "Budget Utilization", "বাজেট ব্যবহার", "बजट उपयोग"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary
            )
            Box(
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = DashShape8,
                        isSelected = true,
                        accentColor = if (budgetPercent > 90) RoseExpense else MintPrimary
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$budgetPercent% Used",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (budgetPercent > 90) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val progress = (budgetPercent / 100f).coerceIn(0f, 1f)
        val barColor = if (budgetPercent > 90) RoseExpense else MintPrimary
        val trackColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .drawWithCache {
                    val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val fillSize = Size(size.width * progress, size.height)
                    onDrawBehind {
                        drawRoundRect(color = trackColor, cornerRadius = r)
                        if (progress > 0f) {
                            drawRoundRect(
                                color = barColor,
                                size = fillSize,
                                cornerRadius = r
                            )
                        }
                    }
                }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${AppStrings.t("budget_remaining", language)}:",
                    fontSize = 11.5.sp,
                    color = textSecondary
                )
                Text(
                    text = formattedBudgetRemaining,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            }

            Text(
                text = when {
                    monthlyBudgetAmount <= 0.0 -> AppStrings.pick(language, "○ No budget limit set", "○ বাজেট সেট করা হয়নি", "○ बजट सेट नहीं है")
                    budgetPercent <= 80 -> if (isCustomPeriod) {
                        AppStrings.pick(language, "● On track for custom period", "● কাস্টম সময়সীমায় নিয়ন্ত্রণে", "● कस्टम अवधि में नियंत्रण में")
                    } else {
                        AppStrings.pick(language, "● On track for the month", "● নিয়ন্ত্রণের মধ্যে আছে", "● नियंत्रण में है")
                    }
                    budgetPercent <= 100 -> AppStrings.pick(language, "▲ Approaching limit", "▲ সীমার কাছাকাছি", "▲ सीमा के करीब")
                    else -> AppStrings.pick(language, "⚠ Limit exceeded", "⚠ সীমা অতিক্রম করেছে", "⚠ सीमा पार हो गई")
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    monthlyBudgetAmount <= 0.0 -> textSecondary
                    budgetPercent <= 80 -> if (isDarkMode) MintPrimary else Color(0xFF047857)
                    budgetPercent <= 100 -> AmberAccent
                    else -> RoseExpense
                }
            )
        }
    }
}

@Composable
private fun DashboardTopCategoriesCard(
    topCategoriesList: List<CategoryRowData>,
    formattedZeroAmount: String,
    mostUsedMethod: String,
    weekendSpendPct: Int,
    isDarkMode: Boolean,
    language: String,
    catTrackColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onNavigateToCategories: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .graphicsLayer()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = DashShape22)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.t("top_categories", language),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .testTag("all_categories_button")
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = DashShape10,
                        isSelected = true,
                        accentColor = MintPrimary
                    )
                    .clickable(onClick = onNavigateToCategories)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = AppStrings.pick(language, "All Categories", "সব ক্যাটাগরি", "सभी श्रेणियां"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (topCategoriesList.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.pick(language, "No category spending yet", "এখনো কোনো খরচ নেই", "अभी कोई खर्च नहीं"),
                        fontSize = 12.5.sp,
                        color = textSecondary
                    )
                    Text(
                        text = "$formattedZeroAmount (0%)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .drawWithCache {
                            val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            onDrawBehind {
                                drawRoundRect(color = catTrackColor, cornerRadius = r)
                            }
                        }
                )
            }
        } else {
            topCategoriesList.forEach { cat ->
                TopCategoryRowItem(
                    cat = cat,
                    isDarkMode = isDarkMode,
                    catTrackColor = catTrackColor,
                    textPrimary = textPrimary
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Most used method: $mostUsedMethod",
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            Text(
                text = "Weekend spend: $weekendSpendPct%",
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopCategoryRowItem(
    cat: CategoryRowData,
    isDarkMode: Boolean,
    catTrackColor: Color,
    textPrimary: Color
) {
    val catProgress = (cat.pct / 100f).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .liquidGlassIconBox(isDarkMode, cat.color, DashShape9),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = cat.icon,
                        contentDescription = null,
                        tint = cat.color,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = cat.name,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = cat.formattedAmountWithPct,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .drawWithCache {
                    val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    val fillSize = Size(size.width * catProgress, size.height)
                    onDrawBehind {
                        drawRoundRect(color = catTrackColor, cornerRadius = r)
                        if (catProgress > 0f) {
                            drawRoundRect(
                                color = cat.color,
                                size = fillSize,
                                cornerRadius = r
                            )
                        }
                    }
                }
        )
    }
}

@Composable
private fun DashboardRecentTransactionsCard(
    recentExpenses: List<RecentExpenseRowUi>,
    totalExpenseCount: Int,
    formattedZeroAmount: String,
    isDarkMode: Boolean,
    language: String,
    textPrimary: Color,
    textSecondary: Color,
    badgeBg: Color,
    badgeBorder: Color,
    onNavigateToTransactions: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onViewPhoto: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = DashShape22)
            .padding(top = 16.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = AppStrings.t("recent_expenses", language),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = AppStrings.pick(language, "Latest recorded expenditures", "সর্বশেষ যোগ করা খরচ", "हाल के दर्ज खर्च"),
                    fontSize = 11.sp,
                    color = textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = DashShape10,
                        isSelected = true,
                        accentColor = MintPrimary
                    )
                    .clickable(onClick = onNavigateToTransactions)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${AppStrings.t("view_all", language)} ($totalExpenseCount)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (recentExpenses.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.t("no_expenses", language),
                    fontSize = 12.5.sp,
                    color = textSecondary
                )
                Text(
                    text = formattedZeroAmount,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            }
        } else {
            recentExpenses.forEach { rowUi ->
                RecentExpenseRow(
                    rowUi = rowUi,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    badgeBg = badgeBg,
                    badgeBorder = badgeBorder,
                    onEditExpense = onEditExpense,
                    onViewPhoto = onViewPhoto
                )
            }
        }
    }
}

@Composable
private fun RecentExpenseRow(
    rowUi: RecentExpenseRowUi,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    badgeBg: Color,
    badgeBorder: Color,
    onEditExpense: (ExpenseEntity) -> Unit,
    onViewPhoto: (String) -> Unit
) {
    val exp = rowUi.expense
    val onRowClick = remember(exp, onEditExpense) { { onEditExpense(exp) } }
    val onPhotoClick = remember(exp.photoPath, onViewPhoto) {
        {
            exp.photoPath?.let { onViewPhoto(it) }
            Unit
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .liquidGlassIconBox(isDarkMode, rowUi.catColor, DashShape11),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = rowUi.catIcon,
                    contentDescription = null,
                    tint = rowUi.catColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exp.description,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rowUi.dateSubtitle,
                        fontSize = 10.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fastGlassBadge(badgeBg, badgeBorder, cornerRadius = 6.dp, borderWidth = 0.75.dp)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = exp.paymentMethod,
                            fontSize = 9.sp,
                            color = textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!exp.photoPath.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fastGlassBadge(
                                    backgroundColor = MintPrimary.copy(alpha = 0.14f),
                                    borderColor = MintPrimary.copy(alpha = 0.32f),
                                    cornerRadius = 6.dp,
                                    borderWidth = 0.75.dp
                                )
                                .clickable(onClick = onPhotoClick)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Photo,
                                contentDescription = "Receipt Photo",
                                tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = rowUi.formattedAmount,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = RoseExpense,
            maxLines = 1
        )
    }
}

@Composable
private fun PeriodSelectorPill(
    currentPeriodBadgeText: String,
    dateRangeMode: String,
    customStartDate: String,
    customEndDate: String,
    language: String,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onPeriodSelected: (String) -> Unit,
    onCustomPeriodSelected: (String, String) -> Unit
) {
    var periodMenuExpanded by remember { mutableStateOf(false) }
    var showCustomPickerDialog by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .liquidGlassPill(
                    isDarkMode = isDarkMode,
                    shape = DashShape20,
                    isSelected = true,
                    accentColor = MintPrimary
                )
                .clickable { periodMenuExpanded = true }
                .padding(horizontal = 9.dp, vertical = 6.dp)
                .testTag("hero_period_selector"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarToday,
                contentDescription = null,
                tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                modifier = Modifier.size(12.5.dp)
            )
            Text(
                text = currentPeriodBadgeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDarkMode) MintPrimary else Color(0xFF047857),
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select Period",
                tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                modifier = Modifier.size(15.dp)
            )
        }

        if (periodMenuExpanded) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { periodMenuExpanded = false },
                containerColor = liquidGlassDropdownBg(isDarkMode),
                shape = DashShape16
            ) {
                DashboardPeriods.forEach { (key, label) ->
                    val displayLabel = if (key == "custom") {
                        AppStrings.pick(language, "Custom Date", "কাস্টম তারিখ", "कस्टम तिथि")
                    } else label
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = displayLabel,
                                fontWeight = if (key == dateRangeMode) FontWeight.Bold else FontWeight.Normal,
                                color = if (key == dateRangeMode) {
                                    if (isDarkMode) MintPrimary else Color(0xFF047857)
                                } else textPrimary
                            )
                        },
                        onClick = {
                            periodMenuExpanded = false
                            if (key == "custom") {
                                showCustomPickerDialog = true
                            } else {
                                onPeriodSelected(key)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showCustomPickerDialog) {
        val context = LocalContext.current
        val monthBounds = remember { AppFormatters.getDateBounds("this_month") }
        var draftStart by remember(customStartDate) {
            mutableStateOf(customStartDate.ifBlank { monthBounds.startDate })
        }
        var draftEnd by remember(customEndDate) {
            mutableStateOf(customEndDate.ifBlank { monthBounds.endDate })
        }
        val accentColor = if (isDarkMode) MintPrimary else Color(0xFF047857)
        val openPicker: (String, (String) -> Unit) -> Unit = remember(context) {
            { currentIso, onPicked ->
                val packed = AppFormatters.parseIsoYmdPacked(currentIso)
                    .takeIf { it != 0 }
                    ?: AppFormatters.parseIsoYmdPacked(AppFormatters.getTodayDate())
                DatePickerDialog(
                    context,
                    { _, year, month0, day ->
                        onPicked(AppFormatters.formatIsoYmd(year, month0 + 1, day))
                    },
                    AppFormatters.packedYear(packed),
                    (AppFormatters.packedMonth(packed) - 1).coerceIn(0, 11),
                    AppFormatters.packedDay(packed).coerceIn(1, 31)
                ).show()
            }
        }

        Dialog(
            onDismissRequest = { showCustomPickerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .liquidGlassDialog(isDarkMode, DashShape26, MintPrimary)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.pick(language, "Select Custom Date", "কাস্টম তারিখ নির্বাচন", "कस्टम तिथि चुनें"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .liquidGlassPill(isDarkMode, RoundedCornerShape(16.dp))
                            .clickable { showCustomPickerDialog = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple(
                            AppStrings.pick(language, "From", "শুরু", "से"),
                            draftStart,
                            true
                        ),
                        Triple(
                            AppStrings.pick(language, "To", "শেষ", "तक"),
                            draftEnd,
                            false
                        )
                    ).forEach { (lbl, dateVal, isStart) ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .minimumInteractiveComponentSize()
                                .liquidGlassPill(isDarkMode, DashShape14)
                                .clickable {
                                    openPicker(dateVal) { picked ->
                                        if (isStart) {
                                            draftStart = picked
                                            if (picked > draftEnd) draftEnd = picked
                                        } else {
                                            draftEnd = picked
                                            if (picked < draftStart) draftStart = picked
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lbl, fontSize = 10.5.sp, color = textSecondary, fontWeight = FontWeight.SemiBold)
                                Text(
                                    AppFormatters.formatIsoYmdToDdMmYyyy(dateVal),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = lbl,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassPill(isDarkMode, DashShape14)
                            .clickable { showCustomPickerDialog = false }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(AppStrings.t("cancel", language), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textSecondary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassButton(isDarkMode, DashShape14, MintPrimary)
                            .clickable {
                                val s = minOf(draftStart, draftEnd)
                                val e = maxOf(draftStart, draftEnd)
                                onCustomPeriodSelected(s, e)
                                showCustomPickerDialog = false
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Apply", "প্রয়োগ করুন", "लागू करें"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062322)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySpendingTrendCard(
    dateRangeMode: String,
    dailyTrendData: List<DailyTrendItem>,
    dailyTrendSubtitle: String,
    currencySymbol: String,
    isDarkMode: Boolean,
    language: String,
    textPrimary: Color,
    textSecondary: Color,
    onNavigateToAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTrendIso by remember(dateRangeMode) {
        val defaultItem = dailyTrendData.find { it.isToday }
            ?: dailyTrendData.lastOrNull { it.amount > 0.0 }
            ?: dailyTrendData.lastOrNull()
        mutableStateOf(defaultItem?.isoDate)
    }
    val selectedTrendItem = remember(dailyTrendData, selectedTrendIso) {
        dailyTrendData.find { it.isoDate == selectedTrendIso }
            ?: dailyTrendData.find { it.isToday }
            ?: dailyTrendData.lastOrNull()
    }
    val initialFocusIdx = remember(dateRangeMode) {
        val idx = dailyTrendData.indexOfFirst { it.isToday }
            .takeIf { it >= 0 }
            ?: dailyTrendData.indexOfLast { it.amount > 0.0 }.takeIf { it >= 0 }
            ?: (dailyTrendData.size - 1).coerceAtLeast(0)
        (idx - 3).coerceAtLeast(0)
    }
    @OptIn(ExperimentalFoundationApi::class)
    val trendListState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialFocusIdx,
        prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 6) }
    )
    var lastAutoScrolledMode by rememberSaveable { mutableStateOf<String?>(dateRangeMode) }
    LaunchedEffect(dateRangeMode, dailyTrendData.size) {
        if (lastAutoScrolledMode != dateRangeMode && dailyTrendData.isNotEmpty()) {
            lastAutoScrolledMode = dateRangeMode
            val focusIdx = dailyTrendData.indexOfFirst { it.isToday }
                .takeIf { it >= 0 }
                ?: dailyTrendData.indexOfLast { it.amount > 0.0 }.takeIf { it >= 0 }
                ?: (dailyTrendData.size - 1).coerceAtLeast(0)
            trendListState.scrollToItem((focusIdx - 3).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = DashShape22)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppStrings.t("daily_trend", language),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dailyTrendSubtitle,
                    fontSize = 11.sp,
                    color = textSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = DashShape10,
                        isSelected = true,
                        accentColor = MintPrimary
                    )
                    .clickable(onClick = onNavigateToAnalytics)
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("dashboard_analytics_button")
            ) {
                Text(
                    text = AppStrings.t("analytics", language),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (selectedTrendItem != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInset(isDarkMode = isDarkMode, shape = DashShape12)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${selectedTrendItem.dateLabel} (${selectedTrendItem.weekdayShort})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    if (selectedTrendItem.isToday) {
                        Text(
                            text = AppStrings.pick(language, "TODAY", "আজ", "आज"),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier
                                .background(
                                    if (isDarkMode) MintPrimary.copy(alpha = 0.16f)
                                    else MintPrimary.copy(alpha = 0.14f),
                                    DashShape6
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = selectedTrendItem.formattedAmount.ifEmpty {
                        AppFormatters.formatAmount(selectedTrendItem.amount, currencySymbol, showDecimals = false)
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selectedTrendItem.amount > 0.0) {
                        if (isDarkMode) MintPrimary else Color(0xFF047857)
                    } else {
                        textSecondary
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val selectedBgColor = remember(isDarkMode) {
            if (isDarkMode) MintPrimary.copy(alpha = 0.10f) else MintPrimary.copy(alpha = 0.12f)
        }
        val activeBarColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)
        val selectedEmptyBarColor = remember { MintPrimary.copy(alpha = 0.45f) }
        val emptyBarColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
        val highlightTextColor = if (isDarkMode) MintPrimary else Color(0xFF047857)
        val onSelectTrendBar = remember { { iso: String -> selectedTrendIso = iso } }

        LazyRow(
            state = trendListState,
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .testTag("daily_spending_trend_row"),
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            items(dailyTrendData, key = { it.isoDate }, contentType = { "trend_bar" }) { item ->
                val isSelected = selectedTrendItem?.isoDate == item.isoDate
                TrendDayBar(
                    item = item,
                    isSelected = isSelected,
                    selectedBgColor = selectedBgColor,
                    activeBarColor = activeBarColor,
                    selectedEmptyBarColor = selectedEmptyBarColor,
                    emptyBarColor = emptyBarColor,
                    highlightTextColor = highlightTextColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onSelect = onSelectTrendBar
                )
            }
        }
    }
}

@Composable
private fun TrendDayBar(
    item: DailyTrendItem,
    isSelected: Boolean,
    selectedBgColor: Color,
    activeBarColor: Color,
    selectedEmptyBarColor: Color,
    emptyBarColor: Color,
    highlightTextColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    onSelect: (String) -> Unit
) {
    val barColor = when {
        item.hasAmount && isSelected -> activeBarColor
        item.hasAmount -> MintPrimary
        isSelected -> selectedEmptyBarColor
        else -> emptyBarColor
    }
    val onBarClick = remember(onSelect, item.isoDate) { { onSelect(item.isoDate) } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
        modifier = Modifier
            .width(36.dp)
            .drawWithCache {
                val r = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                onDrawBehind {
                    if (isSelected) {
                        drawRoundRect(color = selectedBgColor, cornerRadius = r)
                    }
                }
            }
            .clickable(onClick = onBarClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("daily_trend_bar_${item.isoDate}")
    ) {
        if (item.compactAmountLabel.isNotEmpty()) {
            Text(
                text = item.compactAmountLabel,
                fontSize = 8.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) highlightTextColor else textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Spacer(modifier = Modifier.height(11.dp))
        }
        Spacer(modifier = Modifier.height(3.dp))
        Spacer(
            modifier = Modifier
                .width(20.dp)
                .height(item.barHeightDp.dp)
                .drawWithCache {
                    val r = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    onDrawBehind {
                        drawRoundRect(color = barColor, cornerRadius = r)
                    }
                }
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.dayNumber,
            fontSize = 10.sp,
            fontWeight = if (item.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (item.isToday || isSelected) highlightTextColor else textPrimary,
            maxLines = 1
        )
        Text(
            text = item.weekdayInitial,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            color = textSecondary,
            maxLines = 1
        )
    }
}

@Immutable
private data class DashboardComputedBundle(
    val todayTotal: Double,
    val thisWeekTotal: Double,
    val thisMonthTotal: Double,
    val lastMonthTotal: Double,
    val thisQuarterTotal: Double,
    val thisYearTotal: Double,
    val allTimeTotal: Double,
    val formattedTodayTotal: String,
    val formattedThisWeekTotal: String,
    val formattedThisMonthTotal: String,
    val formattedLastMonthTotal: String,
    val formattedThisQuarterTotal: String,
    val formattedThisYearTotal: String,
    val formattedAllTimeTotal: String,
    val formattedPeriodTotal: String,
    val formattedZeroAmount: String,
    val earliestExpenseDate: String?,
    val periodTotal: Double,
    val periodCategoryTotals: Map<String, Double>,
    val topCategories: List<CategoryRowData>,
    val mostUsedMethod: String,
    val weekendSpendPct: Int,
    val recentExpenses: List<RecentExpenseRowUi>,
    val dailyTrendData: List<DailyTrendItem>,
    val dailyTrendSubtitle: String
)

@Immutable
private data class CategoryRowData(
    val name: String,
    val amount: Double,
    val formattedAmountWithPct: String,
    val pct: Int,
    val color: Color,
    val icon: ImageVector
)

private fun parseDashColorHex(hex: String?, default: Color): Color {
    if (hex.isNullOrBlank()) return default
    return AppFormatters.parseColorHexCached(hex, default)
}

private fun resolveDashboardCategoryIcon(catId: String?, iconKey: String?): ImageVector {
    return when (catId) {
        "cat_groceries" -> Icons.Default.ShoppingCart
        "cat_food" -> Icons.Default.Restaurant
        "cat_dairy" -> Icons.Default.LocalDrink
        "cat_fuel" -> Icons.Default.LocalGasStation
        "cat_bills" -> Icons.Default.FlashOn
        "cat_shopping" -> Icons.Default.ShoppingBag
        "cat_healthcare" -> Icons.Default.Favorite
        "cat_education" -> Icons.Default.School
        "cat_home" -> Icons.Default.Home
        "cat_entertainment" -> Icons.Default.Movie
        "cat_travel" -> Icons.Default.Flight
        "cat_family" -> Icons.Default.People
        "cat_dokan" -> Icons.Default.Store
        "cat_other" -> Icons.Default.AttachMoney
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
            "store", "shop", "dokan", "storefront" -> Icons.Default.Store
            "milk", "localdrink" -> Icons.Default.LocalDrink
            "utensilscrossed", "restaurant", "food" -> Icons.Default.Restaurant
            "fuel", "gas" -> Icons.Default.LocalGasStation
            "zap", "bolt", "flash" -> Icons.Default.FlashOn
            "shoppingbag" -> Icons.Default.ShoppingBag
            "heartpulse", "favorite" -> Icons.Default.Favorite
            "graduationcap", "school" -> Icons.Default.School
            "home" -> Icons.Default.Home
            "film", "movie" -> Icons.Default.Movie
            "plane", "flight" -> Icons.Default.Flight
            "users", "people" -> Icons.Default.People
            "circledollarsign", "attachmoney", "money" -> Icons.Default.AttachMoney
            else -> Icons.Default.Circle
        }
    }
}

@Composable
private fun ScreenshotMetricCard(
    title: String,
    amount: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    isTextAmount: Boolean = false,
    subtitleColor: Color? = null
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Slate400 else Color(0xFF64748B)

    Column(
        modifier = modifier
            .height(122.dp)
            .liquidGlassCard(
                isDarkMode = isDarkMode,
                shape = DashShape18,
                accentTint = iconTint,
                elevation = 8.dp
            )
            .padding(13.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                lineHeight = 14.5.sp,
                color = textSecondary,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .liquidGlassIconBox(isDarkMode, iconTint, DashShape9),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = amount,
                fontSize = if (isTextAmount) 15.sp else 18.sp,
                fontWeight = FontWeight.Black,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = subtitleColor ?: if (isDarkMode) Slate500 else Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCompactTrendAmount(amount: Double): String {
    return when {
        amount >= 100000.0 -> {
            val tenths = ((amount / 100000.0) * 10.0 + 0.5).toInt()
            val whole = tenths / 10
            val frac = tenths % 10
            if (frac == 0) "${whole}L" else "$whole.${frac}L"
        }
        amount >= 1000.0 -> {
            val k = amount / 1000.0
            if (k >= 10.0) "${k.toInt()}k" else {
                val tenths = (k * 10.0 + 0.5).toInt()
                val whole = tenths / 10
                val frac = tenths % 10
                if (frac == 0) "${whole}k" else "$whole.${frac}k"
            }
        }
        else -> amount.toInt().toString()
    }
}

private fun computeDashboardMetrics(
    expenses: List<ExpenseEntity>,
    categoryMap: Map<String, CategoryEntity>,
    dateRangeMode: String,
    currencySymbol: String,
    todayBounds: AppFormatters.DateRangeBounds,
    thisWeekBounds: AppFormatters.DateRangeBounds,
    thisMonthBounds: AppFormatters.DateRangeBounds,
    lastMonthBounds: AppFormatters.DateRangeBounds,
    thisQuarterBounds: AppFormatters.DateRangeBounds,
    thisYearBounds: AppFormatters.DateRangeBounds,
    selectedBounds: AppFormatters.DateRangeBounds
): DashboardComputedBundle {
    var todaySum = 0.0
    var weekSum = 0.0
    var monthSum = 0.0
    var lastMonthSum = 0.0
    var quarterSum = 0.0
    var yearSum = 0.0
    var allSum = 0.0
    var earliestDate: String? = null
    var periodSum = 0.0
    var weekendAmt = 0.0
    val amountByDate = HashMap<String, Double>(64)
    val periodCatTotals = HashMap<String, Double>(16)
    val methodCounts = HashMap<String, Int>(8)
    val weekendCache = HashMap<String, Boolean>(64)

    // Maintain top-6 recent expenses in O(N) without sorting the full list
    val recentTop6 = ArrayList<ExpenseEntity>(7)
    val recentComparator = Comparator<ExpenseEntity> { a, b ->
        val dateCmp = b.expenseDate.compareTo(a.expenseDate)
        if (dateCmp != 0) dateCmp
        else {
            val timeCmp = b.expenseTime.compareTo(a.expenseTime)
            if (timeCmp != 0) timeCmp else b.id.compareTo(a.id)
        }
    }

    for (exp in expenses) {
        val d = exp.expenseDate
        val amt = exp.amount
        allSum += amt
        if (earliestDate == null || d < earliestDate) earliestDate = d
        if (d == todayBounds.startDate) todaySum += amt
        if (d >= thisWeekBounds.startDate && d <= thisWeekBounds.endDate) weekSum += amt
        if (d >= thisMonthBounds.startDate && d <= thisMonthBounds.endDate) monthSum += amt
        if (d >= lastMonthBounds.startDate && d <= lastMonthBounds.endDate) lastMonthSum += amt
        if (d >= thisQuarterBounds.startDate && d <= thisQuarterBounds.endDate) quarterSum += amt
        if (d >= thisYearBounds.startDate && d <= thisYearBounds.endDate) yearSum += amt
        amountByDate[d] = (amountByDate[d] ?: 0.0) + amt

        if (d >= selectedBounds.startDate && d <= selectedBounds.endDate) {
            periodSum += amt
            periodCatTotals[exp.categoryId] = (periodCatTotals[exp.categoryId] ?: 0.0) + amt
            methodCounts[exp.paymentMethod] = (methodCounts[exp.paymentMethod] ?: 0) + 1
            val isWeekend = weekendCache.getOrPut(d) { AppFormatters.isWeekendIsoDate(d) }
            if (isWeekend) weekendAmt += amt
        }

        if (recentTop6.size < 6 || recentComparator.compare(exp, recentTop6.last()) < 0) {
            var insertAt = recentTop6.size
            while (insertAt > 0 && recentComparator.compare(exp, recentTop6[insertAt - 1]) < 0) {
                insertAt--
            }
            recentTop6.add(insertAt, exp)
            if (recentTop6.size > 6) recentTop6.removeAt(6)
        }
    }

    val topCategories = periodCatTotals
        .entries
        .sortedByDescending { it.value }
        .take(5)
        .map { (catId, amt) ->
            val cat = categoryMap[catId]
            val pct = if (periodSum > 0.0) ((amt / periodSum) * 100).toInt() else 0
            val col = parseDashColorHex(cat?.colorHex, MintPrimary)
            val ico = resolveDashboardCategoryIcon(catId, cat?.icon)
            CategoryRowData(
                name = cat?.name ?: "Other",
                amount = amt,
                formattedAmountWithPct = "${AppFormatters.formatAmount(amt, currencySymbol, showDecimals = false)} ($pct%)",
                pct = pct,
                color = col,
                icon = ico
            )
        }
    val mostUsedMethod = methodCounts.maxByOrNull { it.value }?.key ?: "None"
    val weekendSpendPct = if (periodSum > 0.0) ((weekendAmt / periodSum) * 100).toInt() else 0

    val recentRowsUi = recentTop6.map { exp ->
        val cat = categoryMap[exp.categoryId]
        val catName = cat?.name ?: "Other"
        RecentExpenseRowUi(
            expense = exp,
            catName = catName,
            catColor = parseDashColorHex(cat?.colorHex, MintPrimary),
            catIcon = resolveDashboardCategoryIcon(exp.categoryId, cat?.icon),
            dateSubtitle = "$catName • ${AppFormatters.formatDateDisplay(exp.expenseDate)}",
            formattedAmount = "-${AppFormatters.formatAmount(exp.amount, currencySymbol, showDecimals = false)}"
        )
    }

    val todayIso = todayBounds.startDate
    val rawTrendPair: Pair<List<DailyTrendItem>, String> = when (dateRangeMode) {
        "this_week" -> {
            val startPacked = AppFormatters.parseIsoYmdPacked(thisWeekBounds.startDate)
            var y = if (startPacked != 0) AppFormatters.packedYear(startPacked) else 2026
            var m = if (startPacked != 0) AppFormatters.packedMonth(startPacked) else 1
            var d = if (startPacked != 0) AppFormatters.packedDay(startPacked) else 1
            var maxInCurMonth = AppFormatters.daysInMonth(y, m)
            var dow = AppFormatters.dayOfWeekSun0(y, m, d)
            val list = ArrayList<DailyTrendItem>(7)
            for (offset in 0 until 7) {
                if (offset > 0) {
                    d += 1
                    if (d > maxInCurMonth) {
                        d = 1
                        m += 1
                        if (m > 12) {
                            m = 1
                            y += 1
                        }
                        maxInCurMonth = AppFormatters.daysInMonth(y, m)
                    }
                    dow = (dow + 1) % 7
                }
                val iso = AppFormatters.formatIsoYmd(y, m, d)
                val dayNum = d.toString()
                val monShort = AppFormatters.formatMonthShortName(m)
                val weekday = AppFormatters.formatWeekdayShortSun0(dow)
                val amt = amountByDate[iso] ?: 0.0
                list.add(
                    DailyTrendItem(
                        isoDate = iso,
                        dayNumber = dayNum,
                        dateLabel = "$dayNum $monShort",
                        weekdayShort = weekday,
                        weekdayInitial = weekday.take(1),
                        amount = amt,
                        isToday = iso == todayIso
                    )
                )
            }
            list to "Every day of this week"
        }
        "custom" -> {
            val totalSpan = ((AppFormatters.daysBetweenIsoDates(selectedBounds.startDate, selectedBounds.endDate) ?: 0) + 1)
                .coerceAtLeast(1)
            val clampedDays = totalSpan.coerceAtMost(62)
            val effectiveStart = if (totalSpan > clampedDays) {
                AppFormatters.minusDaysIso(selectedBounds.endDate, clampedDays - 1)
            } else {
                selectedBounds.startDate
            }
            val startPacked = AppFormatters.parseIsoYmdPacked(effectiveStart)
            var y = if (startPacked != 0) AppFormatters.packedYear(startPacked) else 2026
            var m = if (startPacked != 0) AppFormatters.packedMonth(startPacked) else 1
            var d = if (startPacked != 0) AppFormatters.packedDay(startPacked) else 1
            var maxInCurMonth = AppFormatters.daysInMonth(y, m)
            var dow = AppFormatters.dayOfWeekSun0(y, m, d)
            val list = ArrayList<DailyTrendItem>(clampedDays)
            for (offset in 0 until clampedDays) {
                if (offset > 0) {
                    d += 1
                    if (d > maxInCurMonth) {
                        d = 1
                        m += 1
                        if (m > 12) {
                            m = 1
                            y += 1
                        }
                        maxInCurMonth = AppFormatters.daysInMonth(y, m)
                    }
                    dow = (dow + 1) % 7
                }
                val iso = AppFormatters.formatIsoYmd(y, m, d)
                val dayNum = d.toString()
                val monShort = AppFormatters.formatMonthShortName(m)
                val weekday = AppFormatters.formatWeekdayShortSun0(dow)
                val amt = amountByDate[iso] ?: 0.0
                list.add(
                    DailyTrendItem(
                        isoDate = iso,
                        dayNumber = dayNum,
                        dateLabel = "$dayNum $monShort",
                        weekdayShort = weekday,
                        weekdayInitial = weekday.take(1),
                        amount = amt,
                        isToday = iso == todayIso
                    )
                )
            }
            val subtitleStr = "${AppFormatters.formatDateDisplay(selectedBounds.startDate)} → ${AppFormatters.formatDateDisplay(selectedBounds.endDate)}"
            list to subtitleStr
        }
        else -> {
            val targetBounds = if (dateRangeMode == "last_month") lastMonthBounds else thisMonthBounds
            val packed = AppFormatters.parseIsoYmdPacked(targetBounds.startDate)
            val year = if (packed != 0) AppFormatters.packedYear(packed) else 2026
            val month1Based = if (packed != 0) AppFormatters.packedMonth(packed) else 1
            val daysInMonth = AppFormatters.daysInMonth(year, month1Based)
            val monthShort = AppFormatters.formatMonthShortName(month1Based)
            val monthTitle = "${AppFormatters.formatMonthFullName(month1Based)} $year"
            val list = ArrayList<DailyTrendItem>(daysInMonth)
            var dow = AppFormatters.dayOfWeekSun0(year, month1Based, 1)
            for (dayInt in 1..daysInMonth) {
                if (dayInt > 1) dow = (dow + 1) % 7
                val iso = AppFormatters.formatIsoYmd(year, month1Based, dayInt)
                val weekday = AppFormatters.formatWeekdayShortSun0(dow)
                val amt = amountByDate[iso] ?: 0.0
                list.add(
                    DailyTrendItem(
                        isoDate = iso,
                        dayNumber = dayInt.toString(),
                        dateLabel = "$dayInt $monthShort",
                        weekdayShort = weekday,
                        weekdayInitial = weekday.take(1),
                        amount = amt,
                        isToday = iso == todayIso
                    )
                )
            }
            list to "Every day of $monthTitle"
        }
    }

    val maxTrend = rawTrendPair.first.maxOfOrNull { it.amount } ?: 0.0
    val zeroFormatted = AppFormatters.formatAmount(0.0, currencySymbol, showDecimals = false)
    val precomputedTrend = rawTrendPair.first.map { item ->
        val hasAmt = item.amount > 0.0 && maxTrend > 0.0
        item.copy(
            formattedAmount = if (item.amount > 0.0) AppFormatters.formatAmount(item.amount, currencySymbol, showDecimals = false) else zeroFormatted,
            hasAmount = hasAmt,
            compactAmountLabel = if (hasAmt) formatCompactTrendAmount(item.amount) else "",
            barHeightDp = if (hasAmt) ((item.amount / maxTrend).toFloat().coerceIn(0.08f, 1f) * 86f) else 4f
        )
    }

    return DashboardComputedBundle(
        todayTotal = todaySum,
        thisWeekTotal = weekSum,
        thisMonthTotal = monthSum,
        lastMonthTotal = lastMonthSum,
        thisQuarterTotal = quarterSum,
        thisYearTotal = yearSum,
        allTimeTotal = allSum,
        formattedTodayTotal = AppFormatters.formatAmount(todaySum, currencySymbol, showDecimals = false),
        formattedThisWeekTotal = AppFormatters.formatAmount(weekSum, currencySymbol, showDecimals = false),
        formattedThisMonthTotal = AppFormatters.formatAmount(monthSum, currencySymbol, showDecimals = false),
        formattedLastMonthTotal = AppFormatters.formatAmount(lastMonthSum, currencySymbol, showDecimals = false),
        formattedThisQuarterTotal = AppFormatters.formatAmount(quarterSum, currencySymbol, showDecimals = false),
        formattedThisYearTotal = AppFormatters.formatAmount(yearSum, currencySymbol, showDecimals = false),
        formattedAllTimeTotal = AppFormatters.formatAmount(allSum, currencySymbol, showDecimals = false),
        formattedPeriodTotal = AppFormatters.formatAmount(periodSum, currencySymbol, showDecimals = false),
        formattedZeroAmount = zeroFormatted,
        earliestExpenseDate = earliestDate,
        periodTotal = periodSum,
        periodCategoryTotals = periodCatTotals,
        topCategories = topCategories,
        mostUsedMethod = mostUsedMethod,
        weekendSpendPct = weekendSpendPct,
        recentExpenses = recentRowsUi,
        dailyTrendData = precomputedTrend,
        dailyTrendSubtitle = rawTrendPair.second
    )
}


