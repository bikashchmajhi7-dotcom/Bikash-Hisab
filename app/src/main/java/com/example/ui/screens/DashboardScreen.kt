package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Circle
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.DarkChipBg
import com.example.ui.theme.MintBadgeBg
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseBadgeBg
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.util.AppFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyTrendItem(
    val dateLabel: String,
    val amount: Double
)

@Composable
fun DashboardScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    budgets: List<BudgetEntity>,
    dateRangeMode: String,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean = true,
    onPeriodSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenAiVoice: () -> Unit = {},
    onViewPhoto: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var periodMenuExpanded by remember { mutableStateOf(false) }

    val periods = listOf(
        "today" to "Today's Expenses",
        "yesterday" to "Yesterday's Expenses",
        "this_week" to "This Week's Expenses",
        "this_month" to "This Month's Expenses",
        "last_month" to "Last Month's Expenses",
        "this_quarter" to "This Quarter's Expenses",
        "this_year" to "This Year's Expenses",
        "all_time" to "All-Time Expenses"
    )

    val currentPeriodBadgeText = periods.find { it.first == dateRangeMode }?.second?.uppercase() ?: "THIS MONTH'S EXPENSES"

    val screenBg = if (isDarkMode) DarkBackground else MaterialTheme.colorScheme.background
    val cardBg = if (isDarkMode) DarkCardBg else Color.White
    val cardBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Slate400 else Color(0xFF64748B)

    val todayBounds = remember(expenses) { AppFormatters.getDateBounds("today") }
    val thisWeekBounds = remember(expenses) { AppFormatters.getDateBounds("this_week") }
    val thisMonthBounds = remember(expenses) { AppFormatters.getDateBounds("this_month") }
    val lastMonthBounds = remember(expenses) { AppFormatters.getDateBounds("last_month") }
    val thisQuarterBounds = remember(expenses) { AppFormatters.getDateBounds("this_quarter") }
    val thisYearBounds = remember(expenses) { AppFormatters.getDateBounds("this_year") }
    val selectedBounds = remember(dateRangeMode, expenses) { AppFormatters.getDateBounds(dateRangeMode) }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    // Totals
    val todayTotal = remember(expenses, todayBounds) {
        expenses.filter { it.expenseDate == todayBounds.startDate }.sumOf { it.amount }
    }
    val thisWeekTotal = remember(expenses, thisWeekBounds) {
        expenses.filter { it.expenseDate >= thisWeekBounds.startDate && it.expenseDate <= thisWeekBounds.endDate }.sumOf { it.amount }
    }
    val thisMonthTotal = remember(expenses, thisMonthBounds) {
        expenses.filter { it.expenseDate >= thisMonthBounds.startDate && it.expenseDate <= thisMonthBounds.endDate }.sumOf { it.amount }
    }
    val lastMonthTotal = remember(expenses, lastMonthBounds) {
        expenses.filter { it.expenseDate >= lastMonthBounds.startDate && it.expenseDate <= lastMonthBounds.endDate }.sumOf { it.amount }
    }
    val thisQuarterTotal = remember(expenses, thisQuarterBounds) {
        expenses.filter { it.expenseDate >= thisQuarterBounds.startDate && it.expenseDate <= thisQuarterBounds.endDate }.sumOf { it.amount }
    }
    val thisYearTotal = remember(expenses, thisYearBounds) {
        expenses.filter { it.expenseDate >= thisYearBounds.startDate && it.expenseDate <= thisYearBounds.endDate }.sumOf { it.amount }
    }
    val allTimeTotal = remember(expenses) {
        expenses.sumOf { it.amount }
    }

    val periodExpenses = remember(expenses, selectedBounds) {
        expenses.filter { it.expenseDate >= selectedBounds.startDate && it.expenseDate <= selectedBounds.endDate }
    }
    val periodTotal = remember(periodExpenses, thisMonthTotal, dateRangeMode) {
        if (dateRangeMode == "this_month") thisMonthTotal else periodExpenses.sumOf { it.amount }
    }

    val monthDeltaPercent = remember(thisMonthTotal, lastMonthTotal) {
        when {
            lastMonthTotal == 0.0 && thisMonthTotal == 0.0 -> 0
            lastMonthTotal == 0.0 -> 100
            else -> (((thisMonthTotal - lastMonthTotal) / lastMonthTotal) * 100).toInt()
        }
    }

    val earliestExpenseDate = remember(expenses) {
        expenses.minByOrNull { it.expenseDate }?.expenseDate
    }
    val periodDaysCount = remember(dateRangeMode, earliestExpenseDate) {
        AppFormatters.getPeriodDayCount(dateRangeMode, earliestExpenseDate)
    }
    val dailyAverage = remember(periodTotal, periodDaysCount) {
        if (periodTotal <= 0.0) 0.0 else (periodTotal / periodDaysCount.toDouble()).coerceAtLeast(0.0)
    }

    // Highest spending category computed dynamically
    val highestCategoryEntry = remember(periodExpenses) {
        periodExpenses.groupBy { it.categoryId }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .maxByOrNull { it.value }
    }
    val highestCategoryName = highestCategoryEntry?.let { categoryMap[it.key]?.name ?: "Other" } ?: "None"
    val highestCategoryAmount = highestCategoryEntry?.value ?: 0.0
    val highestCategoryPct = if (periodTotal > 0.0 && highestCategoryAmount > 0.0) {
        ((highestCategoryAmount / periodTotal) * 100).toInt()
    } else {
        0
    }
    val highestCategoryIcon = resolveDashboardCategoryIcon(
        highestCategoryEntry?.key,
        highestCategoryEntry?.let { categoryMap[it.key]?.icon }
    )

    // Budget
    val monthlyBudget = budgets.find { it.budgetType == "monthly" }
    val monthlyBudgetAmount = monthlyBudget?.amount ?: 0.0
    val budgetPercent = if (monthlyBudgetAmount > 0.0) ((thisMonthTotal / monthlyBudgetAmount) * 100).toInt() else 0
    val budgetRemaining = (monthlyBudgetAmount - thisMonthTotal).coerceAtLeast(0.0)

    val currentMonthName = remember(expenses) {
        val cal = Calendar.getInstance()
        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }
    val currentQuarterStr = remember(expenses) {
        val cal = Calendar.getInstance()
        when ((cal.get(Calendar.MONTH) / 3) + 1) {
            1 -> "Q1 (Jan - Mar)"
            2 -> "Q2 (Apr - Jun)"
            3 -> "Q3 (Jul - Sep)"
            else -> "Q4 (Oct - Dec)"
        }
    }
    val currentYearStr = remember(expenses) {
        val cal = Calendar.getInstance()
        "Year ${cal.get(Calendar.YEAR)}"
    }

    // Trend chart with 7-day intervals (real expenses only, zero when empty)
    val dailyTrendData = remember(expenses) {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = String.format(Locale.US, "%02d", cal.get(Calendar.MONTH) + 1)
        val monthShort = SimpleDateFormat("MMM", Locale.US).format(cal.time)

        val datePoints = listOf("01", "07", "14", "21", "28")
        datePoints.map { day ->
            val dateStr = "$year-$month-$day"
            val dayInt = day.toInt()
            val label = "$dayInt $monthShort"
            val amt = expenses.filter { it.expenseDate == dateStr }.sumOf { it.amount }
            DailyTrendItem(label, amt)
        }
    }
    val maxTrendAmount = remember(dailyTrendData) {
        dailyTrendData.maxOfOrNull { it.amount } ?: 0.0
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Hero Card: Interactive Dropdown Pill inside THIS MONTH'S EXPENSES badge
            val heroBorder = if (isDarkMode) Color(0xFF0F3D38) else Color(0xFFA7F3D0)
            val heroGradient = if (isDarkMode) {
                Brush.verticalGradient(listOf(Color(0xFF062522), Color(0xFF0A1626)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFECFDF5), Color(0xFFF0FDF4)))
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, heroBorder, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroGradient)
                        .padding(20.dp)
                ) {
                    Column {
                        // Badge Pill: THIS MONTH'S EXPENSES with dropdown menu inside
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isDarkMode) MintBadgeBg else Color(0xFFD1FAE5))
                                    .border(1.dp, MintPrimary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                                    .clickable { periodMenuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("hero_period_selector"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = currentPeriodBadgeText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    letterSpacing = 0.5.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Period",
                                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = periodMenuExpanded,
                                onDismissRequest = { periodMenuExpanded = false }
                            ) {
                                periods.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (key == dateRangeMode) FontWeight.Bold else FontWeight.Normal,
                                                color = if (key == dateRangeMode) MintPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onPeriodSelected(key)
                                            periodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Total Spending",
                            fontSize = 13.sp,
                            color = textSecondary,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = AppFormatters.formatAmount(periodTotal, currencySymbol, showDecimals = false),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = textPrimary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Row: delta pill + vs Last Month
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val deltaLabel = when {
                                monthDeltaPercent > 0 -> "↗ +$monthDeltaPercent%"
                                monthDeltaPercent < 0 -> "↘ $monthDeltaPercent%"
                                else -> "→ 0%"
                            }
                            val deltaTint = if (monthDeltaPercent > 0) RoseExpense else MintPrimary
                            val deltaBg = if (monthDeltaPercent > 0) RoseBadgeBg else MintBadgeBg

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(deltaBg)
                                    .border(1.dp, deltaTint.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = deltaLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = deltaTint
                                )
                            }

                            Text(
                                text = "vs Last Month (${AppFormatters.formatAmount(lastMonthTotal, currencySymbol, showDecimals = false)})",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Action Buttons: ⊕ Record Expense, AI Voice & Full Report ➔
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenAddExpense,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintPrimary,
                                    contentColor = Color(0xFF062322)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(44.dp)
                                    .testTag("hero_record_expense_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = Color(0xFF062322)
                                    )
                                    Text(
                                        text = "Record",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF062322)
                                    )
                                }
                            }

                            Button(
                                onClick = onOpenAiVoice,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF06B6D4),
                                    contentColor = Color(0xFF062322)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(44.dp)
                                    .testTag("hero_ai_voice_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "AI Voice Expense",
                                        modifier = Modifier.size(15.dp),
                                        tint = Color(0xFF062322)
                                    )
                                    Text(
                                        text = "AI Voice",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF062322)
                                    )
                                }
                            }

                            Button(
                                onClick = { onNavigateToTab("reports") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDarkMode) DarkChipBg else Color(0xFFF1F5F9),
                                    contentColor = textPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(44.dp)
                                    .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Report",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = textPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Section Header: FINANCIAL SUMMARY OVERVIEW
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FINANCIAL SUMMARY OVERVIEW",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "Calculated in real-time",
                    fontSize = 11.sp,
                    color = if (isDarkMode) Slate500 else Color(0xFF94A3B8)
                )
            }
        }

        // 3. 8 Summary Cards Grid (2 columns x 4 rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Row 1: Today's Expenses & This Week's Expenses
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenshotMetricCard(
                        title = "Today's Expenses",
                        amount = AppFormatters.formatAmount(todayTotal, currencySymbol, showDecimals = false),
                        subtitle = "Current calendar day",
                        icon = Icons.Default.Schedule,
                        iconTint = MintPrimary,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ScreenshotMetricCard(
                        title = "This Week's Expenses",
                        amount = AppFormatters.formatAmount(thisWeekTotal, currencySymbol, showDecimals = false),
                        subtitle = "Mon to Sun this week",
                        icon = Icons.Default.CalendarToday,
                        iconTint = Color(0xFF06B6D4),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: This Month's Expenses & This Quarter's Expenses
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenshotMetricCard(
                        title = "This Month's Expenses",
                        amount = AppFormatters.formatAmount(thisMonthTotal, currencySymbol, showDecimals = false),
                        subtitle = currentMonthName,
                        icon = Icons.Default.LocalAtm,
                        iconTint = Color(0xFF3B82F6),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ScreenshotMetricCard(
                        title = "This Quarter's Expenses",
                        amount = AppFormatters.formatAmount(thisQuarterTotal, currencySymbol, showDecimals = false),
                        subtitle = currentQuarterStr,
                        icon = Icons.Default.LocalFireDepartment,
                        iconTint = Color(0xFFF97316),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: This Year's Expenses & All-Time Expenses
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenshotMetricCard(
                        title = "This Year's Expenses",
                        amount = AppFormatters.formatAmount(thisYearTotal, currencySymbol, showDecimals = false),
                        subtitle = currentYearStr,
                        icon = Icons.Default.DateRange,
                        iconTint = Color(0xFFA855F7),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ScreenshotMetricCard(
                        title = "All-Time Expenses",
                        amount = AppFormatters.formatAmount(allTimeTotal, currencySymbol, showDecimals = false),
                        subtitle = "${expenses.size} Total records",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = Color(0xFF64748B),
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: Highest Spending Category & Average Daily Spending
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenshotMetricCard(
                        title = "Highest Spending Category",
                        amount = highestCategoryName,
                        subtitle = "${AppFormatters.formatAmount(highestCategoryAmount, currencySymbol, showDecimals = false)} ($highestCategoryPct%)",
                        icon = highestCategoryIcon,
                        iconTint = Color(0xFFF43F5E),
                        isTextAmount = true,
                        subtitleColor = if (highestCategoryAmount > 0.0) RoseExpense else textSecondary,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                    ScreenshotMetricCard(
                        title = "Average Daily Spending",
                        amount = AppFormatters.formatAmount(dailyAverage, currencySymbol, showDecimals = false),
                        subtitle = "Per day in this period",
                        icon = Icons.Default.CurrencyRupee,
                        iconTint = MintPrimary,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Monthly Budget Status Card (Neatly Arranged as requested)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Header row: Wallet icon + Title and Manage link button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDarkMode) MintBadgeBg else Color(0xFFD1FAE5)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Monthly Budget Status",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "$currentMonthName Spending Limit",
                                    fontSize = 11.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        // Manage Budgets Button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isDarkMode) DarkChipBg else Color(0xFFF1F5F9))
                                .clickable { onNavigateToTab("budgets") }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Manage",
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

                    // Neat Summary Stat Boxes: Target & Spent
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Target Box
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDarkMode) DarkChipBg else Color(0xFFF8FAFC))
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Target Limit",
                                    fontSize = 10.5.sp,
                                    color = textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = AppFormatters.formatAmount(monthlyBudgetAmount, currencySymbol, showDecimals = false),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }
                        }

                        // Spent Box
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isDarkMode) DarkChipBg else Color(0xFFF8FAFC))
                                .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Total Spent",
                                    fontSize = 10.5.sp,
                                    color = textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = AppFormatters.formatAmount(thisMonthTotal, currencySymbol, showDecimals = false),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (budgetPercent > 90) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Progress Label & Percent Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Budget Utilization",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (budgetPercent > 90) RoseBadgeBg else if (isDarkMode) MintBadgeBg else Color(0xFFD1FAE5))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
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
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (budgetPercent > 90) RoseExpense else MintPrimary,
                        trackColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Remaining & Status Note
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
                                text = "Remaining:",
                                fontSize = 11.5.sp,
                                color = textSecondary
                            )
                            Text(
                                text = AppFormatters.formatAmount(budgetRemaining, currencySymbol, showDecimals = false),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Text(
                            text = when {
                                monthlyBudgetAmount <= 0.0 -> "○ No budget limit set"
                                budgetPercent <= 80 -> "● On track for the month"
                                budgetPercent <= 100 -> "▲ Approaching limit"
                                else -> "⚠ Limit exceeded"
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
        }

        // 5. Daily Spending Trend Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Daily Spending Trend",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Expenditure at 7-day intervals across this period",
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { onNavigateToTab("analytics") }
                        ) {
                            Text(
                                text = "View\nAnalytics",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) MintPrimary else Color(0xFF00966D),
                                lineHeight = 13.sp
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = if (isDarkMode) MintPrimary else Color(0xFF00966D),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Rounded Green Bars with Dates
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        dailyTrendData.forEach { item ->
                            val hasAmount = item.amount > 0.0 && maxTrendAmount > 0.0
                            val barHeight = if (hasAmount) {
                                ((item.amount / maxTrendAmount).toFloat().coerceIn(0.08f, 1f) * 90).dp
                            } else {
                                3.dp
                            }
                            val barColor = if (hasAmount) {
                                MintPrimary
                            } else {
                                if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(barHeight)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.dateLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Top Categories Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Top Categories",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .testTag("all_categories_button")
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateToTab("categories") }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "All Categories",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) MintPrimary else Color(0xFF00966D)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = if (isDarkMode) MintPrimary else Color(0xFF00966D),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val topCategoriesList = remember(periodExpenses, categoryMap, periodTotal) {
                        periodExpenses.groupBy { it.categoryId }
                            .mapValues { entry -> entry.value.sumOf { it.amount } }
                            .entries
                            .sortedByDescending { it.value }
                            .take(5)
                            .map { (catId, amt) ->
                                val cat = categoryMap[catId]
                                val pct = if (periodTotal > 0.0) ((amt / periodTotal) * 100).toInt() else 0
                                val col = parseDashColorHex(cat?.colorHex, MintPrimary)
                                val ico = resolveDashboardCategoryIcon(catId, cat?.icon)
                                CategoryRowData(cat?.name ?: "Other", amt, pct, col, ico)
                            }
                    }

                    val mostUsedMethod = remember(periodExpenses) {
                        periodExpenses.groupingBy { it.paymentMethod }
                            .eachCount()
                            .maxByOrNull { it.value }
                            ?.key ?: "None"
                    }

                    val weekendSpendPct = remember(periodExpenses, periodTotal) {
                        if (periodTotal <= 0.0) {
                            0
                        } else {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            val cal = Calendar.getInstance()
                            val weekendSum = periodExpenses.filter { exp ->
                                try {
                                    val d = sdf.parse(exp.expenseDate)
                                    if (d != null) {
                                        cal.time = d
                                        val dow = cal.get(Calendar.DAY_OF_WEEK)
                                        dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
                                    } else false
                                } catch (_: Exception) {
                                    false
                                }
                            }.sumOf { it.amount }
                            ((weekendSum / periodTotal) * 100).toInt()
                        }
                    }

                    if (topCategoriesList.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "No category spending yet",
                                    fontSize = 12.5.sp,
                                    color = textSecondary
                                )
                                Text(
                                    text = "${AppFormatters.formatAmount(0.0, currencySymbol, showDecimals = false)} (0%)",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = MintPrimary,
                                trackColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
                            )
                        }
                    } else {
                        topCategoriesList.forEach { cat ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(cat.color.copy(alpha = 0.2f)),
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
                                            color = textPrimary
                                        )
                                    }

                                    Text(
                                        text = "${AppFormatters.formatAmount(cat.amount, currencySymbol, showDecimals = false)} (${cat.pct}%)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LinearProgressIndicator(
                                    progress = { cat.pct / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = cat.color,
                                    trackColor = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Most used method: $mostUsedMethod",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                        Text(
                            text = "Weekend spend: $weekendSpendPct%",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                    }
                }
            }
        }

        // 7. Recent Transactions Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Recent Transactions",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Latest recorded expenditures",
                                fontSize = 11.sp,
                                color = textSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { onNavigateToTab("transactions") }
                        ) {
                            Text(
                                text = "View All (${expenses.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) MintPrimary else Color(0xFF00966D)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = if (isDarkMode) MintPrimary else Color(0xFF00966D),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val recentExpenses = remember(expenses) {
                        expenses.sortedWith(
                            compareByDescending<ExpenseEntity> { it.expenseDate }
                                .thenByDescending { it.expenseTime }
                                .thenByDescending { it.id }
                        ).take(6)
                    }

                    if (recentExpenses.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "No transactions recorded yet",
                                fontSize = 12.5.sp,
                                color = textSecondary
                            )
                            Text(
                                text = AppFormatters.formatAmount(0.0, currencySymbol, showDecimals = false),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                    } else {
                        recentExpenses.forEach { exp ->
                            val cat = categoryMap[exp.categoryId]
                            val catColor = parseDashColorHex(cat?.colorHex, MintPrimary)
                            val catIcon = resolveDashboardCategoryIcon(exp.categoryId, cat?.icon)
                            val catName = cat?.name ?: "Other"
                            val formattedDate = AppFormatters.formatDateDisplay(exp.expenseDate)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onEditExpense(exp) }
                                    .padding(vertical = 8.dp),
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
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(catColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = catIcon,
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = exp.description,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "$catName • $formattedDate",
                                                fontSize = 10.sp,
                                                color = textSecondary,
                                                maxLines = 1
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (isDarkMode) DarkChipBg else Color(0xFFF1F5F9))
                                                    .border(0.5.dp, cardBorder, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = exp.paymentMethod,
                                                    fontSize = 9.sp,
                                                    color = textSecondary
                                                )
                                            }
                                            if (!exp.photoPath.isNullOrBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(MintBadgeBg)
                                                        .clickable { onViewPhoto(exp.photoPath) }
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Photo,
                                                        contentDescription = "Receipt Photo",
                                                        tint = MintPrimary,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "-${AppFormatters.formatAmount(exp.amount, currencySymbol, showDecimals = false)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoseExpense
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(108.dp))
        }
    }
}

private data class CategoryRowData(
    val name: String,
    val amount: Double,
    val pct: Int,
    val color: Color,
    val icon: ImageVector
)

private fun parseDashColorHex(hex: String?, default: Color): Color {
    if (hex.isNullOrBlank()) return default
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        default
    }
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
        "cat_other" -> Icons.Default.AttachMoney
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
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
    val cardBg = if (isDarkMode) DarkCardBg else Color.White
    val cardBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Slate400 else Color(0xFF64748B)

    Card(
        modifier = modifier.border(1.dp, cardBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    color = textSecondary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = amount,
                fontSize = if (isTextAmount) 15.sp else 18.sp,
                fontWeight = FontWeight.Black,
                color = textPrimary,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = subtitleColor ?: if (isDarkMode) Slate500 else Color(0xFF94A3B8),
                maxLines = 1
            )
        }
    }
}
