package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.appFloatingWindowEnter
import com.example.ui.theme.appFloatingWindowExit
import com.example.ui.theme.appScrimEnter
import com.example.ui.theme.appScrimExit
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val AnalyticsWindowShape28 = RoundedCornerShape(28.dp)
private val AnalyticsCardShape20 = RoundedCornerShape(20.dp)
private val AnalyticsInsetShape16 = RoundedCornerShape(16.dp)
private val AnalyticsPillShape12 = RoundedCornerShape(12.dp)
private val AnalyticsFullPillShape = RoundedCornerShape(999.dp)

private enum class AnalyticsTab(val index: Int) {
    OVERVIEW(0),
    TRENDS(1),
    CATEGORIES(2)
}

@Immutable
private data class AnalyticsPeriodOption(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val labelHi: String
)

private val ANALYTICS_PERIOD_OPTIONS = listOf(
    AnalyticsPeriodOption("7d", "7 Days", "৭ দিন", "7 दिन"),
    AnalyticsPeriodOption("this_month", "This Month", "এই মাস", "इस माह"),
    AnalyticsPeriodOption("30d", "30 Days", "৩০ দিন", "30 दिन"),
    AnalyticsPeriodOption("90d", "90 Days", "৯০ দিন", "90 दिन"),
    AnalyticsPeriodOption("all_time", "All Time", "সব সময়", "सभी")
)

@Immutable
private data class AnalyticsDayPoint(
    val isoDate: String,
    val shortLabel: String,
    val amount: Double,
    val txCount: Int
)

@Immutable
private data class AnalyticsCategorySlice(
    val categoryId: String,
    val name: String,
    val color: Color,
    val amount: Double,
    val txCount: Int,
    val shareFraction: Float
)

@Immutable
private data class AnalyticsPaymentRow(
    val method: String,
    val amount: Double,
    val txCount: Int,
    val shareFraction: Float,
    val color: Color
)

@Immutable
private data class AnalyticsSnapshot(
    val totalAmount: Double = 0.0,
    val txCount: Int = 0,
    val dailyAvgAmount: Double = 0.0,
    val peakDay: AnalyticsDayPoint? = null,
    val topCategory: AnalyticsCategorySlice? = null,
    val thisMonthTotal: Double = 0.0,
    val lastMonthTotal: Double = 0.0,
    val monthDeltaPct: Int = 0,
    val daySeries: List<AnalyticsDayPoint> = emptyList(),
    val categorySlices: List<AnalyticsCategorySlice> = emptyList(),
    val paymentRows: List<AnalyticsPaymentRow> = emptyList()
)

@Composable
fun AnalyticsFloatingWindow(
    isOpen: Boolean,
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isOpen, onBack = onDismiss)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Animated Backdrop Scrim
        AnimatedVisibility(
            visible = isOpen,
            enter = appScrimEnter(),
            exit = appScrimExit(),
            modifier = Modifier.fillMaxSize()
        ) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDarkMode) Color.Black.copy(alpha = 0.62f)
                        else Color(0xFF0F172A).copy(alpha = 0.36f)
                    )
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // 2. Animated Floating Analytics Window
        AnimatedVisibility(
            visible = isOpen,
            enter = appFloatingWindowEnter(),
            exit = appFloatingWindowExit(),
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp)
        ) {
            AnalyticsFloatingWindowContent(
                expenses = expenses,
                categories = categories,
                currencySymbol = currencySymbol,
                language = language,
                isDarkMode = isDarkMode,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun AnalyticsFloatingWindowContent(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    val isBn = language == "bn"
    val isHi = language == "hi"
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentCyan = if (isDarkMode) Color(0xFF22D3EE) else Color(0xFF0891B2)
    val accentEmerald = if (isDarkMode) MintPrimary else Color(0xFF047857)

    var selectedPeriod by remember { mutableStateOf("this_month") }
    var selectedTab by remember { mutableStateOf(AnalyticsTab.OVERVIEW) }
    var selectedDayIndex by remember { mutableIntStateOf(-1) }

    var snapshot by remember { mutableStateOf(AnalyticsSnapshot()) }
    LaunchedEffect(expenses, categories, selectedPeriod, language) {
        val computed = withContext(Dispatchers.Default) {
            computeAnalyticsSnapshot(
                expenses = expenses,
                categories = categories,
                periodKey = selectedPeriod,
                language = language
            )
        }
        snapshot = computed
        selectedDayIndex = (computed.daySeries.size - 1).coerceAtLeast(0)
    }

    val chartReveal = remember { Animatable(0f) }
    LaunchedEffect(selectedTab, selectedPeriod, snapshot.txCount, snapshot.totalAmount) {
        chartReveal.snapTo(0f)
        chartReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = AppSilkEase)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .fillMaxHeight(0.86f)
            .liquidGlassDialog(
                isDarkMode = isDarkMode,
                shape = AnalyticsWindowShape28,
                accentTint = accentCyan
            )
            .pointerInput(Unit) {}
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("analytics_floating_window")
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlassIconBox(isDarkMode, accentCyan, AnalyticsPillShape12),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QueryStats,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = when {
                            isBn -> "অ্যানালিটিক্স"
                            isHi -> "एनालिटिक्स"
                            else -> "Analytics"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isBn -> "${snapshot.txCount}টি লেনদেন · ${AppFormatters.formatAmount(snapshot.totalAmount, currencySymbol, false)}"
                            isHi -> "${snapshot.txCount} लेनदेन · ${AppFormatters.formatAmount(snapshot.totalAmount, currencySymbol, false)}"
                            else -> "${snapshot.txCount} records · ${AppFormatters.formatAmount(snapshot.totalAmount, currencySymbol, false)}"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("analytics_window_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (isBn) "বন্ধ করুন" else "Close Analytics",
                    tint = textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Period Chips Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(ANALYTICS_PERIOD_OPTIONS, key = { it.key }) { option ->
                val isSelected = selectedPeriod == option.key
                val label = when {
                    isBn -> option.labelBn
                    isHi -> option.labelHi
                    else -> option.labelEn
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = AnalyticsFullPillShape,
                            isSelected = isSelected,
                            accentColor = accentCyan
                        )
                        .clickable { selectedPeriod = option.key }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("analytics_period_${option.key}")
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accentCyan else textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Inner Animated Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassInset(isDarkMode = isDarkMode, shape = AnalyticsInsetShape16)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnalyticsInnerTabPill(
                label = if (isBn) "একনজর" else if (isHi) "सारांश" else "Overview",
                icon = Icons.Default.Insights,
                selected = selectedTab == AnalyticsTab.OVERVIEW,
                isDarkMode = isDarkMode,
                accentColor = accentEmerald,
                onClick = { selectedTab = AnalyticsTab.OVERVIEW },
                modifier = Modifier.weight(1f),
                testTag = "analytics_tab_overview"
            )
            AnalyticsInnerTabPill(
                label = if (isBn) "ট্রেন্ড" else if (isHi) "ट्रेंड" else "Trends",
                icon = Icons.Default.QueryStats,
                selected = selectedTab == AnalyticsTab.TRENDS,
                isDarkMode = isDarkMode,
                accentColor = accentCyan,
                onClick = { selectedTab = AnalyticsTab.TRENDS },
                modifier = Modifier.weight(1f),
                testTag = "analytics_tab_trends"
            )
            AnalyticsInnerTabPill(
                label = if (isBn) "ক্যাটাগরি" else if (isHi) "श्रेणी" else "Categories",
                icon = Icons.Default.PieChart,
                selected = selectedTab == AnalyticsTab.CATEGORIES,
                isDarkMode = isDarkMode,
                accentColor = TealSecondary,
                onClick = { selectedTab = AnalyticsTab.CATEGORIES },
                modifier = Modifier.weight(1f),
                testTag = "analytics_tab_categories"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Animated Inner Tab Content
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                val enterOffset: (Int) -> Int = { if (forward) it / 5 else -it / 5 }
                val exitOffset: (Int) -> Int = { if (forward) -it / 5 else it / 5 }
                (slideInHorizontally(
                    initialOffsetX = enterOffset,
                    animationSpec = tween(250, easing = AppSilkEase)
                ) + fadeIn(tween(210, easing = AppSilkEase))) togetherWith (slideOutHorizontally(
                    targetOffsetX = exitOffset,
                    animationSpec = tween(200, easing = AppExitEase)
                ) + fadeOut(tween(160, easing = AppExitEase)))
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "analytics_inner_tab_content"
        ) { activeTab ->
            val progressProvider = remember(chartReveal) { { chartReveal.value } }
            when (activeTab) {
                AnalyticsTab.OVERVIEW -> AnalyticsOverviewTab(
                    snapshot = snapshot,
                    progressProvider = progressProvider,
                    currencySymbol = currencySymbol,
                    isBn = isBn,
                    isHi = isHi,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    accentCyan = accentCyan,
                    accentEmerald = accentEmerald
                )
                AnalyticsTab.TRENDS -> AnalyticsTrendsTab(
                    snapshot = snapshot,
                    progressProvider = progressProvider,
                    selectedDayIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it },
                    currencySymbol = currencySymbol,
                    isBn = isBn,
                    isHi = isHi,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    accentCyan = accentCyan,
                    accentEmerald = accentEmerald
                )
                AnalyticsTab.CATEGORIES -> AnalyticsCategoriesTab(
                    snapshot = snapshot,
                    progressProvider = progressProvider,
                    currencySymbol = currencySymbol,
                    isBn = isBn,
                    isHi = isHi,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }
        }
    }
}

@Composable
private fun AnalyticsInnerTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) accentColor else if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
        animationSpec = tween(180),
        label = "analytics_tab_color"
    )
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = AnalyticsPillShape12,
                isSelected = selected,
                accentColor = accentColor
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnalyticsOverviewTab(
    snapshot: AnalyticsSnapshot,
    progressProvider: () -> Float,
    currencySymbol: String,
    isBn: Boolean,
    isHi: Boolean,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    accentCyan: Color,
    accentEmerald: Color
) {
    if (snapshot.txCount == 0 && snapshot.thisMonthTotal <= 0.0 && snapshot.lastMonthTotal <= 0.0) {
        AnalyticsEmptyView(isBn = isBn, isHi = isHi, textSecondary = textSecondary)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        item(key = "kpi_row_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalyticsKpiCard(
                    title = if (isBn) "মোট খরচ" else if (isHi) "कुल खर्च" else "Total Spend",
                    value = AppFormatters.formatAmount(snapshot.totalAmount, currencySymbol, false),
                    subtitle = if (isBn) "${snapshot.txCount}টি লেনদেন" else "${snapshot.txCount} transactions",
                    icon = Icons.Default.Payments,
                    accent = accentEmerald,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiCard(
                    title = if (isBn) "দৈনিক গড়" else if (isHi) "दैनिक औसत" else "Daily Average",
                    value = AppFormatters.formatAmount(snapshot.dailyAvgAmount, currencySymbol, false),
                    subtitle = if (isBn) "সক্রিয় দিন অনুযায়ী" else "Per active period day",
                    icon = Icons.Default.CalendarToday,
                    accent = accentCyan,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "kpi_row_2") {
            val topCat = snapshot.topCategory
            val peak = snapshot.peakDay
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalyticsKpiCard(
                    title = if (isBn) "শীর্ষ ক্যাটাগরি" else if (isHi) "शीर्ष श्रेणी" else "Top Category",
                    value = topCat?.name ?: "—",
                    subtitle = if (topCat != null) {
                        "${(topCat.shareFraction * 100f).roundToInt()}% · ${AppFormatters.formatAmount(topCat.amount, currencySymbol, false)}"
                    } else {
                        if (isBn) "ডেটা নেই" else "No data"
                    },
                    icon = Icons.Default.Category,
                    accent = topCat?.color ?: TealSecondary,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiCard(
                    title = if (isBn) "সর্বোচ্চ দিন" else if (isHi) "सबसे अधिक दिन" else "Peak Day",
                    value = if (peak != null) AppFormatters.formatAmount(peak.amount, currencySymbol, false) else "—",
                    subtitle = peak?.shortLabel ?: (if (isBn) "ডেটা নেই" else "No data"),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accent = RoseExpense,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "mom_comparison") {
            val isHigher = snapshot.monthDeltaPct > 0
            val deltaColor = if (isHigher) RoseExpense else accentEmerald
            val maxMonthVal = maxOf(snapshot.thisMonthTotal, snapshot.lastMonthTotal, 1.0)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsCardShape20)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "মাসিক তুলনা" else if (isHi) "मासिक तुलना" else "Month-over-Month Pulse",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .background(deltaColor.copy(alpha = 0.14f), AnalyticsFullPillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isHigher) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = deltaColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${if (snapshot.monthDeltaPct >= 0) "+" else ""}${snapshot.monthDeltaPct}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor
                        )
                    }
                }

                AnimatedRatioBarRow(
                    label = if (isBn) "চলতি মাস" else if (isHi) "इस महीने" else "This Month",
                    amountText = AppFormatters.formatAmount(snapshot.thisMonthTotal, currencySymbol, false),
                    targetFraction = (snapshot.thisMonthTotal / maxMonthVal).toFloat().coerceIn(0f, 1f),
                    progressProvider = progressProvider,
                    barColor = accentCyan,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
                AnimatedRatioBarRow(
                    label = if (isBn) "গত মাস" else if (isHi) "पिछले महीने" else "Last Month",
                    amountText = AppFormatters.formatAmount(snapshot.lastMonthTotal, currencySymbol, false),
                    targetFraction = (snapshot.lastMonthTotal / maxMonthVal).toFloat().coerceIn(0f, 1f),
                    progressProvider = progressProvider,
                    barColor = TealSecondary,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }
        }
    }
}

@Composable
private fun AnalyticsTrendsTab(
    snapshot: AnalyticsSnapshot,
    progressProvider: () -> Float,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    currencySymbol: String,
    isBn: Boolean,
    isHi: Boolean,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    accentCyan: Color,
    accentEmerald: Color
) {
    if (snapshot.txCount == 0 && snapshot.daySeries.isEmpty()) {
        AnalyticsEmptyView(isBn = isBn, isHi = isHi, textSecondary = textSecondary)
        return
    }

    val safeSelectedIdx = selectedDayIndex.coerceIn(0, (snapshot.daySeries.size - 1).coerceAtLeast(0))
    val activeDay = snapshot.daySeries.getOrNull(safeSelectedIdx)
    val maxDayAmt = remember(snapshot.daySeries) {
        (snapshot.daySeries.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        item(key = "daily_bar_chart") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsCardShape20)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "দৈনিক খরচের গ্রাফ" else if (isHi) "दैनिक खर्च ग्राफ" else "Daily Spend Bars",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    if (activeDay != null) {
                        Text(
                            text = "${activeDay.shortLabel} · ${AppFormatters.formatAmount(activeDay.amount, currencySymbol, false)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentCyan
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    items(snapshot.daySeries.size, key = { snapshot.daySeries[it].isoDate }) { index ->
                        val item = snapshot.daySeries[index]
                        val isSelected = index == safeSelectedIdx
                        val baseRatio = (item.amount / maxDayAmt).toFloat().coerceIn(0f, 1f)
                        val barColor = when {
                            isSelected -> accentCyan
                            item.amount > 0.0 -> accentEmerald.copy(alpha = 0.72f)
                            else -> textSecondary.copy(alpha = 0.22f)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .width(34.dp)
                                .fillMaxHeight()
                                .clickable { onSelectDay(index) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .fillMaxHeight()
                                ) {
                                    val ratio = baseRatio * progressProvider()
                                    val trackColor = if (isDarkMode) Color.White.copy(alpha = 0.06f) else Color(0xFFE2E8F0)
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset.Zero,
                                        size = size,
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                    val barHeight = (size.height * ratio).coerceAtLeast(if (item.amount > 0.0) 6.dp.toPx() else 2.dp.toPx())
                                    drawRoundRect(
                                        color = barColor,
                                        topLeft = Offset(0f, size.height - barHeight),
                                        size = Size(size.width, barHeight),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = item.shortLabel.take(6),
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentCyan else textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item(key = "payment_breakdown") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsCardShape20)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isBn) "পেমেন্ট মাধ্যম অনুযায়ী" else if (isHi) "भुगतान माध्यम" else "Payment Method Split",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                snapshot.paymentRows.forEach { pm ->
                    AnimatedRatioBarRow(
                        label = "${pm.method} (${pm.txCount})",
                        amountText = AppFormatters.formatAmount(pm.amount, currencySymbol, false),
                        targetFraction = pm.shareFraction,
                        progressProvider = progressProvider,
                        barColor = pm.color,
                        isDarkMode = isDarkMode,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsCategoriesTab(
    snapshot: AnalyticsSnapshot,
    progressProvider: () -> Float,
    currencySymbol: String,
    isBn: Boolean,
    isHi: Boolean,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color
) {
    if (snapshot.categorySlices.isEmpty()) {
        AnalyticsEmptyView(isBn = isBn, isHi = isHi, textSecondary = textSecondary)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        item(key = "donut_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsCardShape20)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 22.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                        var currentStart = -90f
                        val totalSweep = 360f * progressProvider()
                        var remainingSweep = totalSweep
                        for (slice in snapshot.categorySlices) {
                            if (remainingSweep <= 0f) break
                            val fullSliceSweep = (slice.shareFraction * 360f).coerceAtLeast(0f)
                            val sweep = minOf(fullSliceSweep, remainingSweep)
                            if (sweep > 0.4f) {
                                drawArc(
                                    color = slice.color,
                                    startAngle = currentStart,
                                    sweepAngle = (sweep - 1.5f).coerceAtLeast(0.4f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                            }
                            currentStart += fullSliceSweep
                            remainingSweep -= fullSliceSweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isBn) "মোট" else if (isHi) "कुल" else "Total",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                        Text(
                            text = AppFormatters.formatAmount(snapshot.totalAmount, currencySymbol, false),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textPrimary
                        )
                    }
                }
            }
        }

        items(snapshot.categorySlices, key = { it.categoryId }) { slice ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsInsetShape16)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Text(
                            text = slice.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${(slice.shareFraction * 100f).roundToInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = slice.color
                        )
                    }
                    Text(
                        text = AppFormatters.formatAmount(slice.amount, currencySymbol, false),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary
                    )
                }

                val catTrackColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .drawBehind {
                            val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                            drawRoundRect(color = catTrackColor, cornerRadius = r)
                            val fillW = size.width * (slice.shareFraction * progressProvider()).coerceIn(0f, 1f)
                            if (fillW > 0.5f) {
                                drawRoundRect(
                                    color = slice.color,
                                    size = Size(fillW, size.height),
                                    cornerRadius = r
                                )
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .liquidGlassCard(isDarkMode = isDarkMode, shape = AnalyticsInsetShape16, accentTint = accent)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .liquidGlassIconBox(isDarkMode, accent, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            fontSize = 10.5.sp,
            color = textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnimatedRatioBarRow(
    label: String,
    amountText: String,
    targetFraction: Float,
    progressProvider: () -> Float,
    barColor: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = amountText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
        }
        val trackColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .drawBehind {
                    val r = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                    drawRoundRect(color = trackColor, cornerRadius = r)
                    val fillW = size.width * (targetFraction * progressProvider()).coerceIn(0f, 1f)
                    if (fillW > 0.5f) {
                        drawRoundRect(
                            color = barColor,
                            size = Size(fillW, size.height),
                            cornerRadius = r
                        )
                    }
                }
        )
    }
}

@Composable
private fun AnalyticsEmptyView(
    isBn: Boolean,
    isHi: Boolean,
    textSecondary: Color
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when {
                isBn -> "এই সময়ে কোনো খরচের তথ্য পাওয়া যায়নি"
                isHi -> "इस अवधि में कोई खर्च नहीं मिला"
                else -> "No expenses recorded for this period"
            },
            fontSize = 13.sp,
            color = textSecondary
        )
    }
}

private fun computeAnalyticsSnapshot(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    periodKey: String,
    language: String
): AnalyticsSnapshot {
    val today = AppFormatters.getTodayDate()
    val thisMonthBounds = AppFormatters.getDateBounds("this_month")
    val lastMonthBounds = AppFormatters.getDateBounds("last_month")

    val (startIso, endIso, daySpan) = when (periodKey) {
        "7d" -> Triple(AppFormatters.minusDaysIso(today, 6), today, 7)
        "30d" -> Triple(AppFormatters.minusDaysIso(today, 29), today, 30)
        "90d" -> Triple(AppFormatters.minusDaysIso(today, 89), today, 90)
        "all_time" -> {
            val minDate = expenses.minOfOrNull { it.expenseDate } ?: today
            Triple(minDate, today, 30)
        }
        else -> Triple(thisMonthBounds.startDate, thisMonthBounds.endDate, AppFormatters.getPeriodDayCount("this_month").coerceAtLeast(1))
    }

    var thisMonthSum = 0.0
    var lastMonthSum = 0.0
    val filtered = ArrayList<ExpenseEntity>(expenses.size)
    for (exp in expenses) {
        if (exp.expenseDate in thisMonthBounds.startDate..thisMonthBounds.endDate) thisMonthSum += exp.amount
        if (exp.expenseDate in lastMonthBounds.startDate..lastMonthBounds.endDate) lastMonthSum += exp.amount
        if (periodKey == "all_time" || exp.expenseDate in startIso..endIso) {
            filtered.add(exp)
        }
    }

    val deltaPct = if (lastMonthSum > 0.0) {
        (((thisMonthSum - lastMonthSum) / lastMonthSum) * 100.0).roundToInt()
    } else if (thisMonthSum > 0.0) 100 else 0

    val totalAmount = filtered.sumOf { it.amount }
    val catMap = categories.associateBy { it.id }

    val byCat = filtered.groupBy { it.categoryId }
    val slices = byCat.entries.map { (catId, list) ->
        val cat = catMap[catId]
        val amt = list.sumOf { it.amount }
        val name = if (language == "bn") {
            cat?.nameBn?.takeIf { it.isNotBlank() } ?: cat?.name ?: "Other"
        } else {
            cat?.name?.takeIf { it.isNotBlank() } ?: "Other"
        }
        val color = AppFormatters.parseColorHexCached(cat?.colorHex ?: "#10B981", MintPrimary)
        AnalyticsCategorySlice(
            categoryId = catId,
            name = name,
            color = color,
            amount = amt,
            txCount = list.size,
            shareFraction = if (totalAmount > 0.0) (amt / totalAmount).toFloat() else 0f
        )
    }.sortedByDescending { it.amount }

    val byPayment = filtered.groupBy { AppFormatters.normalizePaymentMethodKey(it.paymentMethod) }
    val pmPalette = mapOf(
        "UPI" to Color(0xFF22D3EE),
        "Cash" to MintPrimary,
        "Card" to Color(0xFF818CF8),
        "Bank" to Color(0xFFF59E0B)
    )
    val paymentRows = byPayment.entries.map { (method, list) ->
        val amt = list.sumOf { it.amount }
        AnalyticsPaymentRow(
            method = method,
            amount = amt,
            txCount = list.size,
            shareFraction = if (totalAmount > 0.0) (amt / totalAmount).toFloat() else 0f,
            color = pmPalette[method] ?: TealSecondary
        )
    }.sortedByDescending { it.amount }

    val byDay = filtered.groupBy { it.expenseDate }
    val daySeries = if (periodKey == "7d" || periodKey == "30d") {
        val count = if (periodKey == "7d") 7 else 30
        (0 until count).map { offset ->
            val iso = AppFormatters.minusDaysIso(today, count - 1 - offset)
            val list = byDay[iso].orEmpty()
            AnalyticsDayPoint(
                isoDate = iso,
                shortLabel = AppFormatters.formatDateShort(iso),
                amount = list.sumOf { it.amount },
                txCount = list.size
            )
        }
    } else {
        byDay.entries
            .sortedBy { it.key }
            .takeLast(30)
            .map { (iso, list) ->
                AnalyticsDayPoint(
                    isoDate = iso,
                    shortLabel = AppFormatters.formatDateShort(iso),
                    amount = list.sumOf { it.amount },
                    txCount = list.size
                )
            }
    }

    val activeDays = if (periodKey == "all_time") daySeries.size.coerceAtLeast(1) else daySpan.coerceAtLeast(1)
    val peakDay = daySeries.filter { it.amount > 0.0 }.maxByOrNull { it.amount }

    return AnalyticsSnapshot(
        totalAmount = totalAmount,
        txCount = filtered.size,
        dailyAvgAmount = if (totalAmount > 0.0) totalAmount / activeDays else 0.0,
        peakDay = peakDay,
        topCategory = slices.firstOrNull(),
        thisMonthTotal = thisMonthSum,
        lastMonthTotal = lastMonthSum,
        monthDeltaPct = deltaPct,
        daySeries = daySeries,
        categorySlices = slices,
        paymentRows = paymentRows
    )
}
