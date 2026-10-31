package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.RoseExpense
import com.example.util.AppFormatters
import com.example.util.AppStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class WeeklyTrendBucket(
    val label: String,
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
    onPeriodSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onNavigateToTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    var periodMenuExpanded by remember { mutableStateOf(false) }

    val periods = listOf(
        "today" to "Today",
        "yesterday" to "Yesterday",
        "this_week" to "This Week",
        "this_month" to "This Month",
        "last_month" to "Last Month",
        "this_quarter" to "This Quarter",
        "this_year" to "This Year",
        "all_time" to "All Time"
    )

    // Date range bounds
    val todayBounds = remember { AppFormatters.getDateBounds("today") }
    val thisWeekBounds = remember { AppFormatters.getDateBounds("this_week") }
    val thisMonthBounds = remember { AppFormatters.getDateBounds("this_month") }
    val thisQuarterBounds = remember { AppFormatters.getDateBounds("this_quarter") }
    val thisYearBounds = remember { AppFormatters.getDateBounds("this_year") }
    val selectedBounds = remember(dateRangeMode) { AppFormatters.getDateBounds(dateRangeMode) }

    // 8 Main Summary Totals
    val todayTotal = remember(expenses, todayBounds) {
        expenses.filter { it.expenseDate == todayBounds.startDate }.sumOf { it.amount }
    }
    val thisWeekTotal = remember(expenses, thisWeekBounds) {
        expenses.filter { it.expenseDate >= thisWeekBounds.startDate && it.expenseDate <= thisWeekBounds.endDate }.sumOf { it.amount }
    }
    val thisMonthTotal = remember(expenses, thisMonthBounds) {
        expenses.filter { it.expenseDate >= thisMonthBounds.startDate && it.expenseDate <= thisMonthBounds.endDate }.sumOf { it.amount }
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

    // Selected Period Total
    val periodExpenses = remember(expenses, selectedBounds) {
        expenses.filter { it.expenseDate >= selectedBounds.startDate && it.expenseDate <= selectedBounds.endDate }
    }
    val periodTotal = remember(periodExpenses) {
        periodExpenses.sumOf { it.amount }
    }

    // Top Category in selected period
    val categoryTotals = remember(periodExpenses) {
        val map = mutableMapOf<String, Double>()
        periodExpenses.forEach { exp ->
            map[exp.categoryId] = (map[exp.categoryId] ?: 0.0) + exp.amount
        }
        map.entries.sortedByDescending { it.value }
    }
    val topCategory = categoryTotals.firstOrNull()
    val topCategoryObj = topCategory?.let { categoryMap[it.key] }

    // Average Daily Spend (for selected period)
    val dailyAverage = remember(periodTotal, selectedBounds) {
        if (periodTotal == 0.0) 0.0 else (periodTotal / 30.0).coerceAtLeast(0.0)
    }

    // Overall Monthly Budget
    val monthlyBudget = budgets.find { it.budgetType == "monthly" }
    val monthlyBudgetAmount = monthlyBudget?.amount ?: 0.0
    val budgetPercent = if (monthlyBudgetAmount > 0) (thisMonthTotal / monthlyBudgetAmount * 100).toInt() else 0
    val budgetRemaining = (monthlyBudgetAmount - thisMonthTotal).coerceAtLeast(0.0)

    // 7-Day Spaced Intervals for the Trend Chart
    val trendBuckets = remember(expenses) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displaySdf = SimpleDateFormat("dd MMM", Locale.US)
        val buckets = mutableListOf<WeeklyTrendBucket>()

        // 5 intervals of 7 days apart (35 days backwards to today)
        for (i in 4 downTo 0) {
            val endCal = Calendar.getInstance()
            endCal.add(Calendar.DAY_OF_YEAR, -i * 7)
            val startCal = Calendar.getInstance()
            startCal.add(Calendar.DAY_OF_YEAR, -(i * 7 + 6))

            val startStr = sdf.format(startCal.time)
            val endStr = sdf.format(endCal.time)
            val label = displaySdf.format(endCal.time) // Date marker spaced 7 days apart

            val total = expenses.filter { it.expenseDate in startStr..endStr }.sumOf { it.amount }
            buckets.add(WeeklyTrendBucket(label = label, amount = total))
        }
        buckets
    }
    val maxBucketAmount = remember(trendBuckets) {
        (trendBuckets.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            // Big Hero Spending Banner with Period Dropdown moved inside
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldDark)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (dateRangeMode) {
                                "today" -> "Today's Total Spend"
                                "yesterday" -> "Yesterday's Spend"
                                "this_week" -> "This Week's Total Spend"
                                "this_month" -> "This Month's Total Spend"
                                "last_month" -> "Last Month's Total Spend"
                                "this_quarter" -> "This Quarter's Total Spend"
                                "this_year" -> "This Year's Total Spend"
                                else -> "All-Time Total Spend"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldContainer,
                            fontWeight = FontWeight.Bold
                        )

                        // Period Selector Dropdown right in the empty space of this box as requested
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .clickable { periodMenuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Select Period",
                                    modifier = Modifier.size(14.dp),
                                    tint = Color.White
                                )
                                Text(
                                    text = when (dateRangeMode) {
                                        "today" -> "Today"
                                        "yesterday" -> "Yesterday"
                                        "this_week" -> "This Week"
                                        "this_month" -> "This Month"
                                        "last_month" -> "Last Month"
                                        "this_quarter" -> "This Quarter"
                                        "this_year" -> "This Year"
                                        else -> "All Time"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = periodMenuExpanded,
                                onDismissRequest = { periodMenuExpanded = false }
                            ) {
                                periods.forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            onPeriodSelected(key)
                                            periodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = AppFormatters.formatAmount(periodTotal, currencySymbol, showDecimals = true),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${periodExpenses.size} Transactions",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = onOpenAddExpense,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("hero_add_expense_button")
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Expense", color = Color.Black, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onNavigateToTab("reports") },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("View Reports", color = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Monthly Budget Status Bar
        if (monthlyBudgetAmount > 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Category, contentDescription = null, tint = OnEmeraldContainer, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "Monthly Budget Status",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$budgetPercent% used",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = if (budgetPercent >= 100) RoseExpense else if (budgetPercent >= 80) AmberAccent else EmeraldPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val progress = (budgetPercent / 100f).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (budgetPercent >= 100) RoseExpense else if (budgetPercent >= 80) AmberAccent else EmeraldPrimary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Remaining: ${AppFormatters.formatAmount(budgetRemaining, currencySymbol)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Budget: ${AppFormatters.formatAmount(monthlyBudgetAmount, currencySymbol)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section Title: 8 Core Financial Figures
        item {
            Text(
                text = "Financial Summary Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // 8 Grid Cards: 4 rows of 2 columns
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryMetricCard(
                        title = "Today's Spent",
                        amount = AppFormatters.formatAmount(todayTotal, currencySymbol),
                        subtitle = "Current day",
                        icon = Icons.Default.Today,
                        iconTint = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "This Week",
                        amount = AppFormatters.formatAmount(thisWeekTotal, currencySymbol),
                        subtitle = "Current week",
                        icon = Icons.Default.DateRange,
                        iconTint = Color(0xFF0D9488),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryMetricCard(
                        title = "This Month",
                        amount = AppFormatters.formatAmount(thisMonthTotal, currencySymbol),
                        subtitle = "Current month",
                        icon = Icons.Default.CalendarMonth,
                        iconTint = Color(0xFF3B82F6),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "This Quarter",
                        amount = AppFormatters.formatAmount(thisQuarterTotal, currencySymbol),
                        subtitle = "3-month quarter",
                        icon = Icons.Default.ShowChart,
                        iconTint = AmberAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryMetricCard(
                        title = "This Year",
                        amount = AppFormatters.formatAmount(thisYearTotal, currencySymbol),
                        subtitle = "Year 2026",
                        icon = Icons.Default.Timeline,
                        iconTint = Color(0xFF8B5CF6),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "All-Time Total",
                        amount = AppFormatters.formatAmount(allTimeTotal, currencySymbol),
                        subtitle = "${expenses.size} records",
                        icon = Icons.Default.Payment,
                        iconTint = Color(0xFF64748B),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val topName = topCategoryObj?.name ?: "None"
                    val topAmt = topCategory?.value ?: 0.0
                    SummaryMetricCard(
                        title = "Top Category",
                        amount = topName,
                        subtitle = AppFormatters.formatAmount(topAmt, currencySymbol),
                        icon = Icons.Default.Category,
                        iconTint = RoseExpense,
                        isTextAmount = true,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricCard(
                        title = "Daily Average",
                        amount = AppFormatters.formatAmount(dailyAverage, currencySymbol),
                        subtitle = "Per day average",
                        icon = Icons.Default.Today,
                        iconTint = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Daily Spending Trend with 7-Day Intervals (সাতদিন অন্তর অন্তর)
        if (trendBuckets.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Spending Trend",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "7-day intervals",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(125.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            trendBuckets.forEach { bucket ->
                                val barHeightRatio = (bucket.amount / maxBucketAmount).toFloat().coerceIn(0.08f, 1f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${bucket.amount.toInt()}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .height((barHeightRatio * 80).dp)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(EmeraldPrimary)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bucket.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Categories Breakdown List
        if (categoryTotals.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Top Categories Share",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Share %",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        categoryTotals.take(4).forEach { (catId, amt) ->
                            val cat = categoryMap[catId]
                            val catName = cat?.name ?: "Other"
                            val catColor = try { Color(android.graphics.Color.parseColor(cat?.colorHex ?: "#10B981")) } catch (_: Exception) { EmeraldPrimary }
                            val pct = if (periodTotal > 0) ((amt / periodTotal) * 100).toInt() else 0

                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = catName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${AppFormatters.formatAmount(amt, currencySymbol)} ($pct%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = catColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Expenses List Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToTab("transactions") }
                )
            }
        }

        // Recent Expense Items (up to 6)
        if (expenses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No expenses recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(expenses.take(6), key = { it.id }) { exp ->
                val cat = categoryMap[exp.categoryId]
                val catName = cat?.name ?: "Other"
                val catColor = try { Color(android.graphics.Color.parseColor(cat?.colorHex ?: "#10B981")) } catch (_: Exception) { EmeraldPrimary }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(catColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = catName.take(1),
                                    color = catColor,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp
                                )
                            }
                            Column {
                                Text(
                                    text = exp.description,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$catName • ${exp.expenseDate} • ${exp.paymentMethod}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Right Amount & Quick Actions
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "-${AppFormatters.formatAmount(exp.amount, currencySymbol)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = RoseExpense
                            )
                            IconButton(onClick = { onDuplicateExpense(exp) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onEditExpense(exp) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteExpense(exp) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp), tint = RoseExpense)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun SummaryMetricCard(
    title: String,
    amount: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isTextAmount: Boolean = false,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = amount,
                style = if (isTextAmount) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
