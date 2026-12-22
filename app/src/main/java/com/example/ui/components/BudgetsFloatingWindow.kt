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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.appFloatingWindowEnter
import com.example.ui.theme.appFloatingWindowExit
import com.example.ui.theme.appScrimEnter
import com.example.ui.theme.appScrimExit
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.AppStrings
import kotlin.math.roundToInt

private val BudgetsWindowShape28 = RoundedCornerShape(28.dp)
private val BudgetsCardShape20 = RoundedCornerShape(20.dp)
private val BudgetsInsetShape16 = RoundedCornerShape(16.dp)
private val BudgetsIconShape12 = RoundedCornerShape(12.dp)
private val BudgetsPillShape12 = RoundedCornerShape(12.dp)
private val BudgetsBtnShape22 = RoundedCornerShape(22.dp)

private enum class BudgetFilterTab(val index: Int) {
    ALL(0),
    MONTHLY(1),
    CATEGORY(2)
}

@Immutable
private data class FloatingBudgetCardState(
    val budget: BudgetEntity,
    val title: String,
    val subtitle: String,
    val spentText: String,
    val ceilingText: String,
    val remainingText: String,
    val isOverCeiling: Boolean,
    val percentage: Int,
    val progressRatio: Float,
    val dailyLimitText: String,
    val showWarning: Boolean,
    val warningText: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val progressColor: Color,
    val hasSplit: Boolean,
    val upiSpentText: String,
    val upiCeilingText: String,
    val upiRemainingText: String,
    val upiProgressRatio: Float,
    val upiProgressColor: Color,
    val upiIsOver: Boolean,
    val cashSpentText: String,
    val cashCeilingText: String,
    val cashRemainingText: String,
    val cashProgressRatio: Float,
    val cashProgressColor: Color,
    val cashIsOver: Boolean,
    val isCustomPeriod: Boolean = false,
    val customRangeShort: String = "",
    val daysRemainingValue: Int = 1,
    val isPeriodEnded: Boolean = false
)

@Composable
fun BudgetsFloatingWindow(
    isOpen: Boolean,
    budgets: List<BudgetEntity>,
    categories: List<CategoryEntity>,
    expenses: List<ExpenseEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onOpenAddBudget: () -> Unit,
    onEditBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (Long) -> Unit,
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

        // 2. Animated Floating Budgets Window (Silky Spring)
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
            BudgetsFloatingWindowContent(
                budgets = budgets,
                categories = categories,
                expenses = expenses,
                currencySymbol = currencySymbol,
                language = language,
                isDarkMode = isDarkMode,
                onDismiss = onDismiss,
                onOpenAddBudget = onOpenAddBudget,
                onEditBudget = onEditBudget,
                onDeleteBudget = onDeleteBudget
            )
        }
    }
}

@Composable
private fun BudgetsFloatingWindowContent(
    budgets: List<BudgetEntity>,
    categories: List<CategoryEntity>,
    expenses: List<ExpenseEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onOpenAddBudget: () -> Unit,
    onEditBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (Long) -> Unit
) {
    val isBn = language == "bn"
    val isHi = language == "hi"
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val accentEmerald = if (isDarkMode) MintPrimary else Color(0xFF047857)

    var selectedTab by remember { mutableStateOf(BudgetFilterTab.ALL) }
    var budgetPendingDelete by remember { mutableStateOf<BudgetEntity?>(null) }

    val daysRemaining = remember {
        val todayPacked = AppFormatters.parseIsoYmdPacked(AppFormatters.getTodayDate())
        if (todayPacked != 0) {
            val y = AppFormatters.packedYear(todayPacked)
            val m = AppFormatters.packedMonth(todayPacked)
            val d = AppFormatters.packedDay(todayPacked)
            (AppFormatters.daysInMonth(y, m) - d).coerceAtLeast(1)
        } else {
            15
        }
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val allBudgetCards = remember(budgets, categoryMap, expenses, daysRemaining, currencySymbol, language) {
        budgets.sortedWith(
            compareBy<BudgetEntity> { if (it.budgetType == "monthly") 0 else 1 }.thenBy { it.id }
        ).map { budget ->
            val hasPeriod = budget.periodStart.isNotBlank() && budget.periodEnd.isNotBlank()
            val isMonthly = budget.budgetType == "monthly"
            var spent = 0.0
            var upiSpent = 0.0
            var cashSpent = 0.0
            for (exp in expenses) {
                if (hasPeriod && (exp.expenseDate < budget.periodStart || exp.expenseDate > budget.periodEnd)) {
                    continue
                }
                if (isMonthly || exp.categoryId == budget.categoryId) {
                    spent += exp.amount
                    val methodKey = AppFormatters.normalizePaymentMethodKey(exp.paymentMethod)
                    when {
                        methodKey == "UPI" -> upiSpent += exp.amount
                        methodKey.equals("Cash", ignoreCase = true) -> cashSpent += exp.amount
                    }
                }
            }

            val ceiling = budget.amount
            val remaining = ceiling - spent
            val pct = if (ceiling > 0) ((spent / ceiling) * 100).roundToInt() else 0
            val monthBounds = AppFormatters.getDateBounds("this_month")
            val isCustomPeriod = hasPeriod &&
                (budget.periodStart != monthBounds.startDate || budget.periodEnd != monthBounds.endDate)
            val rawDaysToEnd = if (hasPeriod) {
                AppFormatters.daysBetweenIsoDates(AppFormatters.getTodayDate(), budget.periodEnd)
            } else null
            val budgetDaysRemaining = when {
                isCustomPeriod && rawDaysToEnd != null -> rawDaysToEnd.coerceAtLeast(1)
                else -> daysRemaining
            }
            val dailyLimit = if (remaining > 0) remaining / budgetDaysRemaining.toDouble() else 0.0
            val category = budget.categoryId?.let { categoryMap[it] }

            val hasSplit = budget.upiAmount > 0.0 || budget.cashAmount > 0.0
            val upiCeiling = budget.upiAmount.coerceAtLeast(0.0)
            val cashCeiling = budget.cashAmount.coerceAtLeast(0.0)
            val upiRemaining = upiCeiling - upiSpent
            val cashRemaining = cashCeiling - cashSpent
            val upiPct = when {
                upiCeiling > 0.0 -> ((upiSpent / upiCeiling) * 100).roundToInt()
                upiSpent > 0.0 -> 100
                else -> 0
            }
            val cashPct = when {
                cashCeiling > 0.0 -> ((cashSpent / cashCeiling) * 100).roundToInt()
                cashSpent > 0.0 -> 100
                else -> 0
            }
            val upiColor = when {
                upiCeiling <= 0.0 && upiSpent > 0.0 -> Color(0xFFEF4444)
                upiPct >= 90 -> Color(0xFFEF4444)
                upiPct >= 75 -> Color(0xFFF59E0B)
                else -> Color(0xFF0EA5E9)
            }
            val cashColor = when {
                cashCeiling <= 0.0 && cashSpent > 0.0 -> Color(0xFFEF4444)
                cashPct >= 90 -> Color(0xFFEF4444)
                cashPct >= 75 -> Color(0xFFF59E0B)
                else -> Color(0xFF10B981)
            }

            val leftSuffix = AppStrings.pick(language, "left", "বাকি", "शेष")
            val overSuffix = AppStrings.pick(language, "over", "বেশি", "अधिक")

            val upiRemainingText = if (upiRemaining >= 0.0) {
                "${AppFormatters.formatAmount(upiRemaining, currencySymbol, showDecimals = false)} $leftSuffix"
            } else {
                "${AppFormatters.formatAmount(-upiRemaining, currencySymbol, showDecimals = false)} $overSuffix"
            }
            val cashRemainingText = if (cashRemaining >= 0.0) {
                "${AppFormatters.formatAmount(cashRemaining, currencySymbol, showDecimals = false)} $leftSuffix"
            } else {
                "${AppFormatters.formatAmount(-cashRemaining, currencySymbol, showDecimals = false)} $overSuffix"
            }

            val title = if (isMonthly) {
                if (isCustomPeriod) {
                    AppStrings.pick(language, "Overall Custom Budget", "সামগ্রিক কাস্টম বাজেট", "कस्टम कुल बजट")
                } else {
                    if (isBn) "সামগ্রিক মাসিক বাজেট" else if (isHi) "मासिक कुल बजट" else "Overall Monthly Budget"
                }
            } else {
                if (isBn) (category?.nameBn ?: category?.name ?: "ক্যাটাগরি বাজেট")
                else (category?.name ?: "Category Budget")
            }

            val isPeriodEnded = isCustomPeriod && rawDaysToEnd != null && rawDaysToEnd < 0
            val rangeLabel = if (hasPeriod) {
                "${AppFormatters.formatDateDisplay(budget.periodStart)} → ${AppFormatters.formatDateDisplay(budget.periodEnd)}"
            } else ""

            val subtitle = if (isCustomPeriod) {
                if (isPeriodEnded) {
                    AppStrings.pick(
                        language,
                        "$rangeLabel (Ended)",
                        "$rangeLabel (সময় শেষ)",
                        "$rangeLabel (समाप्त)"
                    )
                } else {
                    AppStrings.pick(
                        language,
                        "$rangeLabel ($budgetDaysRemaining days left)",
                        "$rangeLabel ($budgetDaysRemaining দিন বাকি)",
                        "$rangeLabel ($budgetDaysRemaining दिन शेष)"
                    )
                }
            } else {
                AppStrings.pick(
                    language,
                    "This Month's Expenses (Days left: $daysRemaining)",
                    "চলতি মাসের খরচ ($daysRemaining দিন বাকি)",
                    "इस माह का खर्च ($daysRemaining दिन शेष)"
                )
            }

            val icon = if (isMonthly) {
                Icons.Default.MailOutline
            } else {
                resolveFloatingBudgetCategoryIcon(budget.categoryId, category?.icon)
            }

            val iconBgColor = if (isMonthly) {
                Color(0xFF0D9488)
            } else {
                AppFormatters.parseColorHexCached(category?.colorHex ?: "", Color(0xFF10B981))
            }

            val progressColor = when {
                pct >= 90 -> Color(0xFFEF4444)
                pct >= 75 -> Color(0xFFF59E0B)
                else -> Color(0xFF10B981)
            }

            val showWarning = pct >= budget.warningThreshold
            val warningText = when {
                pct > 100 -> AppStrings.pick(
                    language,
                    "Budget limit exceeded ($pct% used)!",
                    "বাজেট সীমা অতিক্রম করেছে ($pct% খরচ)!",
                    "बजट सीमा पार हो गई ($pct% उपयोग)!"
                )
                else -> AppStrings.pick(
                    language,
                    "Note: Reached $pct% of budget (alert threshold ${budget.warningThreshold}%).",
                    "নোট: বাজেটের $pct% খরচ হয়েছে (সতর্কবার্তা ${budget.warningThreshold}%)।",
                    "नोट: बजट का $pct% उपयोग हुआ (अलर्ट सीमा ${budget.warningThreshold}%)।"
                )
            }

            val remainingText = if (remaining >= 0) {
                "${AppFormatters.formatAmount(remaining, currencySymbol)} ${AppStrings.pick(language, "remaining", "বাকি", "शेष")}"
            } else {
                "${AppFormatters.formatAmount(-remaining, currencySymbol)} ${AppStrings.pick(language, "over ceiling!", "সীমার বেশি!", "सीमा से अधिक!")}"
            }

            FloatingBudgetCardState(
                budget = budget,
                title = title,
                subtitle = subtitle,
                spentText = AppFormatters.formatAmount(spent, currencySymbol),
                ceilingText = AppFormatters.formatAmount(ceiling, currencySymbol),
                remainingText = remainingText,
                isOverCeiling = remaining < 0,
                percentage = pct,
                progressRatio = (pct / 100f).coerceIn(0f, 1f),
                dailyLimitText = "${AppFormatters.formatAmount(dailyLimit.coerceAtLeast(0.0), currencySymbol)} / ${AppStrings.pick(language, "day", "দিন", "दिन")}",
                showWarning = showWarning,
                warningText = warningText,
                icon = icon,
                iconBgColor = iconBgColor,
                progressColor = progressColor,
                hasSplit = hasSplit,
                upiSpentText = AppFormatters.formatAmount(upiSpent, currencySymbol, showDecimals = false),
                upiCeilingText = AppFormatters.formatAmount(upiCeiling, currencySymbol, showDecimals = false),
                upiRemainingText = upiRemainingText,
                upiProgressRatio = (upiPct / 100f).coerceIn(0f, 1f),
                upiProgressColor = upiColor,
                upiIsOver = upiRemaining < 0.0,
                cashSpentText = AppFormatters.formatAmount(cashSpent, currencySymbol, showDecimals = false),
                cashCeilingText = AppFormatters.formatAmount(cashCeiling, currencySymbol, showDecimals = false),
                cashRemainingText = cashRemainingText,
                cashProgressRatio = (cashPct / 100f).coerceIn(0f, 1f),
                cashProgressColor = cashColor,
                cashIsOver = cashRemaining < 0.0,
                isCustomPeriod = isCustomPeriod,
                customRangeShort = rangeLabel,
                daysRemainingValue = if (isPeriodEnded) 0 else budgetDaysRemaining,
                isPeriodEnded = isPeriodEnded
            )
        }
    }

    val customCards = remember(allBudgetCards) { allBudgetCards.filter { it.isCustomPeriod } }
    val hasCustomTab = remember(allBudgetCards, customCards) {
        val overallCustom = allBudgetCards.any { it.budget.budgetType == "monthly" && it.isCustomPeriod }
        val noOverall = allBudgetCards.none { it.budget.budgetType == "monthly" }
        overallCustom || (noOverall && customCards.isNotEmpty())
    }

    val filteredCards = remember(allBudgetCards, selectedTab, hasCustomTab) {
        when (selectedTab) {
            BudgetFilterTab.ALL -> allBudgetCards
            BudgetFilterTab.MONTHLY -> if (hasCustomTab) {
                allBudgetCards.filter { it.isCustomPeriod }
            } else {
                allBudgetCards.filter { it.budget.budgetType == "monthly" }
            }
            BudgetFilterTab.CATEGORY -> allBudgetCards.filter { it.budget.budgetType != "monthly" }
        }
    }

    val barProgress = remember { Animatable(0f) }
    LaunchedEffect(selectedTab, allBudgetCards.size, budgets.hashCode()) {
        barProgress.snapTo(0f)
        barProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 460, easing = AppSilkEase)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .fillMaxHeight(0.86f)
            .liquidGlassDialog(
                isDarkMode = isDarkMode,
                shape = BudgetsWindowShape28,
                accentTint = MintPrimary
            )
            .pointerInput(Unit) {}
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("budgets_floating_window")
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
                        .liquidGlassIconBox(isDarkMode, MintPrimary, BudgetsIconShape12),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = accentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = when {
                            isBn -> "বাজেট ম্যানেজমেন্ট"
                            isHi -> "बजट प्रबंधन"
                            else -> "Budget Management"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val headerSubtext = remember(budgets.size, allBudgetCards, customCards, daysRemaining, language) {
                        val overallCustom = allBudgetCards.firstOrNull { it.budget.budgetType == "monthly" && it.isCustomPeriod }
                        val singleOrAllCustom = customCards.firstOrNull()?.takeIf { customCards.size == allBudgetCards.size }
                        val focusCustom = overallCustom ?: singleOrAllCustom
                        when {
                            focusCustom != null -> {
                                val tail = if (focusCustom.isPeriodEnded) {
                                    AppStrings.pick(language, "Ended", "সময় শেষ", "समाप्त")
                                } else {
                                    AppStrings.pick(
                                        language,
                                        "${focusCustom.daysRemainingValue}d left",
                                        "${focusCustom.daysRemainingValue} দিন বাকি",
                                        "${focusCustom.daysRemainingValue} दिन शेष"
                                    )
                                }
                                AppStrings.pick(
                                    language,
                                    "${budgets.size} active · ${focusCustom.customRangeShort} ($tail)",
                                    "${budgets.size}টি বাজেট · ${focusCustom.customRangeShort} ($tail)",
                                    "${budgets.size} बजट · ${focusCustom.customRangeShort} ($tail)"
                                )
                            }
                            customCards.isNotEmpty() -> {
                                AppStrings.pick(
                                    language,
                                    "${budgets.size} active · ${customCards.size} custom",
                                    "${budgets.size}টি বাজেট · ${customCards.size}টি কাস্টম",
                                    "${budgets.size} बजट · ${customCards.size} कस्टम"
                                )
                            }
                            else -> when {
                                isBn -> "${budgets.size}টি বাজেট · $daysRemaining দিন বাকি"
                                isHi -> "${budgets.size} बजट · $daysRemaining दिन शेष"
                                else -> "${budgets.size} active · $daysRemaining days left"
                            }
                        }
                    }
                    Text(
                        text = headerSubtext,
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
                modifier = Modifier.testTag("budgets_window_close_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (isBn) "বন্ধ করুন" else "Close Budgets",
                    tint = textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Inner Animated Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassInset(isDarkMode = isDarkMode, shape = BudgetsInsetShape16)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BudgetTabPill(
                label = if (isBn) "সবগুলো" else if (isHi) "सभी" else "All",
                icon = Icons.Default.AccountBalanceWallet,
                selected = selectedTab == BudgetFilterTab.ALL,
                isDarkMode = isDarkMode,
                accentColor = accentEmerald,
                onClick = { selectedTab = BudgetFilterTab.ALL },
                modifier = Modifier.weight(1f),
                testTag = "budgets_tab_all"
            )
            BudgetTabPill(
                label = if (hasCustomTab) {
                    AppStrings.pick(language, "Custom", "কাস্টম", "कस्टम")
                } else {
                    if (isBn) "মাসিক" else if (isHi) "मासिक" else "Monthly"
                },
                icon = Icons.Default.CalendarMonth,
                selected = selectedTab == BudgetFilterTab.MONTHLY,
                isDarkMode = isDarkMode,
                accentColor = TealSecondary,
                onClick = { selectedTab = BudgetFilterTab.MONTHLY },
                modifier = Modifier.weight(1f),
                testTag = "budgets_tab_monthly"
            )
            BudgetTabPill(
                label = if (isBn) "ক্যাটাগরি" else if (isHi) "श्रेणी" else "Category",
                icon = Icons.Default.Category,
                selected = selectedTab == BudgetFilterTab.CATEGORY,
                isDarkMode = isDarkMode,
                accentColor = accentEmerald,
                onClick = { selectedTab = BudgetFilterTab.CATEGORY },
                modifier = Modifier.weight(1f),
                testTag = "budgets_tab_category"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // "+ Set New Budget" Primary Liquid Glass Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .liquidGlassButton(isDarkMode, BudgetsBtnShape22, MintPrimary)
                .clickable(onClick = onOpenAddBudget)
                .testTag("set_new_budget_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = Color(0xFF062322),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBn) "নতুন বাজেট সেট করুন" else if (isHi) "नया बजट सेट करें" else "Set New Budget",
                    color = Color(0xFF062322),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Animated Tab List Content
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                val enterOffset: (Int) -> Int = { if (forward) it / 4 else -it / 4 }
                val exitOffset: (Int) -> Int = { if (forward) -it / 4 else it / 4 }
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
            label = "budgets_floating_tab_content"
        ) { _ ->
            if (filteredCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassCard(isDarkMode, BudgetsCardShape20)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = accentEmerald,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isBn) "কোনো বাজেট সেট করা নেই" else "No Budgets Configured",
                            color = textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) {
                                "উপরের 'নতুন বাজেট সেট করুন' বাটনে ট্যাপ করে মাসিক বা ক্যাটাগরি বাজেট যোগ করুন।"
                            } else {
                                "Tap 'Set New Budget' above to establish monthly or category spending limits."
                            },
                            color = textSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val progressProvider = remember(barProgress) { { barProgress.value } }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(filteredCards, key = { it.budget.id }) { state ->
                        FloatingBudgetCardItem(
                            state = state,
                            language = language,
                            progressMultiplierProvider = progressProvider,
                            isDarkMode = isDarkMode,
                            onEdit = onEditBudget,
                            onDelete = { budget -> budgetPendingDelete = budget }
                        )
                    }
                }
            }
        }
    }

    budgetPendingDelete?.let { budget ->
        val isMonthly = budget.budgetType == "monthly"
        val monthBounds = AppFormatters.getDateBounds("this_month")
        val isCustom = budget.periodStart.isNotBlank() && budget.periodEnd.isNotBlank() &&
            (budget.periodStart != monthBounds.startDate || budget.periodEnd != monthBounds.endDate)
        val categoryName = budget.categoryId?.let { categoryMap[it]?.name } ?: "Category"
        val targetName = when {
            isMonthly && isCustom -> "Overall Custom Budget"
            isMonthly -> "Overall Monthly Budget"
            else -> "$categoryName Budget"
        }

        Dialog(onDismissRequest = { budgetPendingDelete = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassDialog(isDarkMode, BudgetsWindowShape28, Color(0xFFEF4444))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isBn) "বাজেট মুছে ফেলবেন?" else "Delete Budget?",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    fontSize = 18.sp
                )
                Text(
                    text = "Are you sure you want to delete the spending ceiling for $targetName? Existing recorded transactions will not be removed.",
                    color = textSecondary,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassPill(isDarkMode, BudgetsPillShape12)
                            .clickable { budgetPendingDelete = null }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isBn) "বাতিল" else "Cancel", color = textSecondary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassButton(isDarkMode, BudgetsPillShape12, Color(0xFFEF4444), Color(0xFFB91C1C))
                            .clickable {
                                onDeleteBudget(budget.id)
                                budgetPendingDelete = null
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isBn) "মুছুন" else "Delete", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetTabPill(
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
        label = "budget_tab_color"
    )
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = BudgetsPillShape12,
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
            modifier = Modifier.size(14.dp)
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
private fun FloatingBudgetCardItem(
    state: FloatingBudgetCardState,
    language: String,
    progressMultiplierProvider: () -> Float,
    isDarkMode: Boolean,
    onEdit: (BudgetEntity) -> Unit,
    onDelete: (BudgetEntity) -> Unit
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textMuted = if (isDarkMode) Color(0xFF64748B) else Color(0xFF94A3B8)
    val trackColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val warningText = if (isDarkMode) Color(0xFFFCD34D) else Color(0xFF92400E)
    val safeLimitColor = if (isDarkMode) Color(0xFF10B981) else Color(0xFF047857)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassCard(isDarkMode, BudgetsCardShape20, accentTint = state.iconBgColor)
            .padding(16.dp)
            .testTag("budget_card_${state.budget.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlassIconBox(isDarkMode, state.iconBgColor, BudgetsIconShape12),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = state.icon,
                    contentDescription = null,
                    tint = state.iconBgColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (state.isCustomPeriod) {
                        Box(
                            modifier = Modifier
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = RoundedCornerShape(6.dp),
                                    isSelected = true,
                                    accentColor = MintPrimary
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = AppStrings.pick(language, "Custom", "কাস্টম", "कस्टम"),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val actionBg = remember(isDarkMode) { if (isDarkMode) Color(0x22FFFFFF) else Color(0xB8FFFFFF) }
            val actionBorder = remember(isDarkMode) { if (isDarkMode) Color(0x38FFFFFF) else Color(0x440F172A) }
            val deleteBg = remember(isDarkMode) { Color(0xFFEF4444).copy(alpha = if (isDarkMode) 0.16f else 0.11f) }
            val deleteBorder = remember(isDarkMode) { Color(0xFFEF4444).copy(alpha = if (isDarkMode) 0.42f else 0.34f) }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .fastGlassBadge(actionBg, actionBorder, cornerRadius = 10.dp, borderWidth = 0.8.dp)
                    .clickable { onEdit(state.budget) }
                    .testTag("edit_budget_${state.budget.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Budget",
                    tint = textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .fastGlassBadge(deleteBg, deleteBorder, cornerRadius = 10.dp, borderWidth = 0.8.dp)
                    .clickable { onDelete(state.budget) }
                    .testTag("delete_budget_${state.budget.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Budget",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = AppStrings.pick(language, "Spent", "খরচ", "खर्च"),
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.spentText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = textPrimary,
                    fontSize = 18.sp
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = AppStrings.pick(language, "Budget Ceiling", "বাজেট সীমা", "बजट सीमा"),
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = state.ceilingText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = textPrimary,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .drawBehind {
                    val animatedFill = (state.progressRatio * progressMultiplierProvider()).coerceIn(0f, 1f)
                    val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    drawRoundRect(color = trackColor, cornerRadius = r)
                    if (animatedFill > 0f) {
                        drawRoundRect(
                            color = state.progressColor,
                            size = Size(size.width * animatedFill, size.height),
                            cornerRadius = r
                        )
                    }
                }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${state.percentage}% ${AppStrings.pick(language, "Used", "ব্যবহৃত", "उपयोग")}",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = state.progressColor
            )
            Text(
                text = state.remainingText,
                fontSize = 11.5.sp,
                color = if (!state.isOverCeiling) textSecondary else Color(0xFFEF4444),
                fontWeight = if (!state.isOverCeiling) FontWeight.Normal else FontWeight.Bold
            )
        }

        if (state.hasSplit) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FloatingBudgetSplitMiniCard(
                    label = "UPI",
                    icon = Icons.Default.QrCode2,
                    accentColor = Color(0xFF0EA5E9),
                    spentText = state.upiSpentText,
                    ceilingText = state.upiCeilingText,
                    remainingText = state.upiRemainingText,
                    progressRatio = state.upiProgressRatio,
                    progressColor = state.upiProgressColor,
                    isOver = state.upiIsOver,
                    progressMultiplierProvider = progressMultiplierProvider,
                    isDarkMode = isDarkMode,
                    trackColor = trackColor,
                    modifier = Modifier.weight(1f)
                )
                FloatingBudgetSplitMiniCard(
                    label = AppStrings.pick(language, "Cash", "ক্যাশ", "नकद"),
                    icon = Icons.Default.Payments,
                    accentColor = Color(0xFF10B981),
                    spentText = state.cashSpentText,
                    ceilingText = state.cashCeilingText,
                    remainingText = state.cashRemainingText,
                    progressRatio = state.cashProgressRatio,
                    progressColor = state.cashProgressColor,
                    isOver = state.cashIsOver,
                    progressMultiplierProvider = progressMultiplierProvider,
                    isDarkMode = isDarkMode,
                    trackColor = trackColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.showWarning) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInset(isDarkMode, BudgetsPillShape12, Color(0xFFF59E0B))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.warningText,
                        color = warningText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = AppStrings.pick(language, "Safe daily spending limit:", "দৈনিক নিরাপদ খরচের সীমা:", "दैनिक सुरक्षित खर्च सीमा:"),
                color = textMuted,
                fontSize = 11.5.sp
            )
            Text(
                text = state.dailyLimitText,
                color = safeLimitColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FloatingBudgetSplitMiniCard(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    spentText: String,
    ceilingText: String,
    remainingText: String,
    progressRatio: Float,
    progressColor: Color,
    isOver: Boolean,
    progressMultiplierProvider: () -> Float,
    isDarkMode: Boolean,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val labelTint = if (isDarkMode) accentColor else when (accentColor) {
        Color(0xFF0EA5E9) -> Color(0xFF0284C7)
        else -> Color(0xFF047857)
    }

    Column(
        modifier = modifier
            .liquidGlassInset(isDarkMode, BudgetsPillShape12, accentColor)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = labelTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = labelTint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "$spentText / $ceilingText",
            color = textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .drawBehind {
                    val animatedFill = (progressRatio * progressMultiplierProvider()).coerceIn(0f, 1f)
                    val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    drawRoundRect(color = trackColor, cornerRadius = r)
                    if (animatedFill > 0f) {
                        drawRoundRect(
                            color = progressColor,
                            size = Size(size.width * animatedFill, size.height),
                            cornerRadius = r
                        )
                    }
                }
        )

        Text(
            text = remainingText,
            color = if (isOver) Color(0xFFEF4444) else textSecondary,
            fontSize = 10.sp,
            fontWeight = if (isOver) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun resolveFloatingBudgetCategoryIcon(catId: String?, iconKey: String?): ImageVector {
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
            "utensilscrossed", "restaurant", "food" -> Icons.Default.Restaurant
            "milk", "localdrink" -> Icons.Default.LocalDrink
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
