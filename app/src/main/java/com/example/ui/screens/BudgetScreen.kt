package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Circle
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
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import com.example.util.AppFormatters
import java.util.Calendar
import kotlin.math.roundToInt

@Immutable
private data class BudgetCardUiState(
    val budget: BudgetEntity,
    val title: String,
    val subtitle: String,
    val spent: Double,
    val ceiling: Double,
    val remaining: Double,
    val percentage: Int,
    val dailyLimit: Double,
    val showWarning: Boolean,
    val warningText: String,
    val icon: ImageVector,
    val iconBgColor: Color,
    val progressColor: Color
)

@Composable
fun BudgetScreen(
    budgets: List<BudgetEntity>,
    categories: List<CategoryEntity>,
    expenses: List<ExpenseEntity>,
    currencySymbol: String = "₹",
    language: String = "en",
    onBack: () -> Unit = {},
    onOpenAddBudget: () -> Unit,
    onEditBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    var budgetPendingDelete by remember { mutableStateOf<BudgetEntity?>(null) }

    // Precalculate calendar days left for 120 FPS high performance
    val (currentDay, totalDaysInMonth) = remember {
        val cal = Calendar.getInstance()
        Pair(cal.get(Calendar.DAY_OF_MONTH), cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    }
    val daysRemaining = remember(currentDay, totalDaysInMonth) {
        // If start of month (e.g. day 1 of 31), days left = 30
        (totalDaysInMonth - currentDay).coerceAtLeast(1)
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    // Prepare memoized list of budget card UI states
    val budgetCards = remember(budgets, categories, expenses, daysRemaining, currencySymbol, language) {
        val sorted = budgets.sortedWith(
            compareBy<BudgetEntity> { if (it.budgetType == "monthly") 0 else 1 }.thenBy { it.id }
        )

        sorted.map { budget ->
            val relevantExpenses = expenses.filter { exp ->
                val inPeriod = if (budget.periodStart.isNotBlank() && budget.periodEnd.isNotBlank()) {
                    exp.expenseDate >= budget.periodStart && exp.expenseDate <= budget.periodEnd
                } else true
                val matchesCategory = budget.budgetType == "monthly" || exp.categoryId == budget.categoryId
                inPeriod && matchesCategory
            }

            val spent = relevantExpenses.sumOf { it.amount }
            val ceiling = budget.amount
            val remaining = ceiling - spent
            val pct = if (ceiling > 0) ((spent / ceiling) * 100).roundToInt() else 0
            val dailyLimit = if (remaining > 0) remaining / daysRemaining.toDouble() else 0.0

            val isMonthly = budget.budgetType == "monthly"
            val category = budget.categoryId?.let { categoryMap[it] }

            val title = if (isMonthly) {
                if (language == "bn") "সামগ্রিক মাসিক বাজেট" else "Overall Monthly Budget"
            } else {
                if (language == "bn") (category?.nameBn ?: category?.name ?: "ক্যাটাগরি বাজেট")
                else (category?.name ?: "Category Budget")
            }

            val subtitle = "This Month's Expenses (Days left: $daysRemaining)"

            val icon = if (isMonthly) {
                Icons.Default.MailOutline
            } else {
                resolveBudgetCategoryIcon(budget.categoryId, category?.icon)
            }

            val iconBgColor = if (isMonthly) {
                Color(0xFF0D9488) // Cyan / Teal
            } else {
                parseColorHex(category?.colorHex, default = Color(0xFF10B981))
            }

            val progressColor = when {
                pct >= 90 -> Color(0xFFEF4444) // Red alert
                pct >= 75 -> Color(0xFFF59E0B) // Amber warning
                else -> Color(0xFF10B981)      // Healthy emerald
            }

            val showWarning = pct >= budget.warningThreshold
            val warningText = when {
                pct > 100 -> "Budget limit exceeded ($pct% used)!"
                else -> "Note: Reached $pct% of budget (alert threshold ${budget.warningThreshold}%)."
            }

            BudgetCardUiState(
                budget = budget,
                title = title,
                subtitle = subtitle,
                spent = spent,
                ceiling = ceiling,
                remaining = remaining,
                percentage = pct,
                dailyLimit = dailyLimit,
                showWarning = showWarning,
                warningText = warningText,
                icon = icon,
                iconBgColor = iconBgColor,
                progressColor = progressColor
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070C18))
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Section matching the reference screenshot exactly
        item(key = "header_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 4.dp)
            ) {
                // Micro tag row: envelope icon + "BUDGET CONTROL & FINANCIAL DISCIPLINE"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MailOutline,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BUDGET CONTROL & FINANCIAL DISCIPLINE",
                        color = Color(0xFF10B981),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                // Main Title
                Text(
                    text = "Budget Management",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    fontSize = 28.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Subtitle
                Text(
                    text = "Set target spending ceilings and receive proactive warning alerts at 75%, 90%, and 100%",
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8),
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // "+ Set New Budget" Primary Action Button
                Button(
                    onClick = onOpenAddBudget,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("set_new_budget_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Set New Budget",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Empty State or Budget Cards List
        if (budgetCards.isEmpty()) {
            item(key = "empty_budgets") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                    border = BorderStroke(1.dp, Color(0xFF1E293B))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF132238),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No Budgets Configured",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap '+ Set New Budget' above to establish overall monthly or category spending limits.",
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(budgetCards, key = { it.budget.id }) { state ->
                BudgetCardItem(
                    state = state,
                    currencySymbol = currencySymbol,
                    onEdit = { onEditBudget(state.budget) },
                    onDelete = { budgetPendingDelete = state.budget }
                )
            }
        }

        // Bottom spacing for comfortable scrolling above bottom bar
        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(88.dp))
        }
    }

    // Confirmation dialog for deleting a budget
    budgetPendingDelete?.let { budget ->
        val isMonthly = budget.budgetType == "monthly"
        val categoryName = budget.categoryId?.let { categoryMap[it]?.name } ?: "Category"
        val targetName = if (isMonthly) "Overall Monthly Budget" else "$categoryName Budget"

        AlertDialog(
            onDismissRequest = { budgetPendingDelete = null },
            title = {
                Text(
                    text = "Delete Budget?",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete the spending ceiling for $targetName? Existing recorded transactions will not be removed.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 14.sp
                )
            },
            containerColor = Color(0xFF0F172A),
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBudget(budget.id)
                        budgetPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { budgetPendingDelete = null },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
private fun BudgetCardItem(
    state: BudgetCardUiState,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("budget_card_${state.budget.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row: Icon + Title & Subtitle + Edit & Delete Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Colored Icon Box (44dp rounded 14dp)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = state.iconBgColor,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = state.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Title + Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }

                // Edit pencil icon button
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_budget_${state.budget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Budget",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Delete trash icon button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_budget_${state.budget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Budget",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Metric Row: Spent on Left, Budget Ceiling on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Spent",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = AppFormatters.formatAmount(state.spent, currencySymbol),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Budget Ceiling",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = AppFormatters.formatAmount(state.ceiling, currencySymbol),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Linear Progress Bar
            val progressRatio = (state.percentage / 100f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = state.progressColor,
                trackColor = Color(0xFF1E293B)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Percentage Used & Remaining Amount Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.percentage}% Used",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = state.progressColor
                )

                Text(
                    text = if (state.remaining >= 0) {
                        "${AppFormatters.formatAmount(state.remaining, currencySymbol)} remaining"
                    } else {
                        "${AppFormatters.formatAmount(-state.remaining, currencySymbol)} over ceiling!"
                    },
                    fontSize = 12.sp,
                    color = if (state.remaining >= 0) Color(0xFF94A3B8) else Color(0xFFEF4444),
                    fontWeight = if (state.remaining >= 0) FontWeight.Normal else FontWeight.Bold
                )
            }

            // Warning Alert Box (shown when over 75% or configured threshold)
            if (state.showWarning) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF231808))
                        .border(BorderStroke(1.dp, Color(0xFF78350F)), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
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
                            color = Color(0xFFFCD34D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Safe Daily Spending Limit Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Safe daily spending limit:",
                    color = Color(0xFF64748B),
                    fontSize = 12.sp
                )

                Text(
                    text = "${AppFormatters.formatAmount(state.dailyLimit.coerceAtLeast(0.0), currencySymbol)} / day",
                    color = Color(0xFF10B981),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Icon helper function for categories
private fun resolveBudgetCategoryIcon(catId: String?, iconKey: String?): ImageVector {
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

// Color parser with fallback
private fun parseColorHex(hex: String?, default: Color): Color {
    if (hex.isNullOrBlank()) return default
    return try {
        val clean = hex.removePrefix("#")
        val colorInt = clean.toLong(16)
        if (clean.length == 6) {
            Color(colorInt or 0x00000000FF000000)
        } else {
            Color(colorInt)
        }
    } catch (_: Exception) {
        default
    }
}
