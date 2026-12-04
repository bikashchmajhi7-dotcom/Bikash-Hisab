package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.util.AppFormatters
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun TransactionsScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    searchQuery: String,
    selectedCategoryFilter: String,
    selectedPaymentFilter: String,
    groupByDay: Boolean,
    currencySymbol: String,
    language: String,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (String) -> Unit,
    onPaymentFilterChange: (String) -> Unit,
    onToggleGroupByDay: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenAiVoice: () -> Unit = {},
    onViewPhoto: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val integerFormat = remember { DecimalFormat("#,##0") }

    var showFilters by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    val pageSize = 15

    val filteredExpenses = remember(expenses, searchQuery, selectedCategoryFilter, selectedPaymentFilter) {
        val q = searchQuery.trim().lowercase()
        expenses.filter { exp ->
            val matchesCategory = selectedCategoryFilter == "all" || exp.categoryId == selectedCategoryFilter
            val matchesPayment = selectedPaymentFilter == "all" ||
                AppFormatters.normalizePaymentMethodKey(exp.paymentMethod) == AppFormatters.normalizePaymentMethodKey(selectedPaymentFilter)
            val matchesSearch = q.isEmpty() ||
                    exp.description.lowercase().contains(q) ||
                    (exp.notes?.lowercase()?.contains(q) == true) ||
                    (categoryMap[exp.categoryId]?.name?.lowercase()?.contains(q) == true) ||
                    (exp.subcategoryId?.lowercase()?.contains(q) == true) ||
                    exp.amount.toString().contains(q)
            matchesCategory && matchesPayment && matchesSearch
        }
    }

    // Reset pagination to page 1 whenever filters or search query change
    LaunchedEffect(searchQuery, selectedCategoryFilter, selectedPaymentFilter, filteredExpenses.size) {
        currentPage = 1
    }

    val totalFiltered = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val totalRecords = filteredExpenses.size
    val totalPages = remember(totalRecords, pageSize) { maxOf(1, (totalRecords + pageSize - 1) / pageSize) }

    val pagedExpenses = remember(filteredExpenses, currentPage, pageSize, groupByDay) {
        if (groupByDay) {
            filteredExpenses
        } else {
            val start = (currentPage - 1) * pageSize
            filteredExpenses.drop(start).take(pageSize)
        }
    }

    val groupedExpenses = remember(pagedExpenses, groupByDay) {
        if (!groupByDay) null
        else pagedExpenses.groupBy { it.expenseDate }
    }

    val isFilterActive = selectedCategoryFilter != "all" || selectedPaymentFilter != "all"
    val paymentMethods = listOf("all", "Cash", "UPI", "Debit Card", "Credit Card", "Bank Transfer", "Other")

    // CSV Export function
    val handleExportCsv: () -> Unit = {
        try {
            if (filteredExpenses.isEmpty()) {
                Toast.makeText(context, "No transactions to export", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Preparing CSV export (${filteredExpenses.size} records)...", Toast.LENGTH_SHORT).show()
                val sb = java.lang.StringBuilder()
                sb.append("Date,Time,Description,Category,Subcategory,Amount,Payment Method,Notes\n")
                filteredExpenses.forEach { exp ->
                    val cat = AppFormatters.escapeCsv(categoryMap[exp.categoryId]?.name ?: exp.categoryId)
                    val sub = AppFormatters.escapeCsv(exp.subcategoryId ?: "")
                    val desc = AppFormatters.escapeCsv(exp.description)
                    val pm = AppFormatters.escapeCsv(exp.paymentMethod)
                    val notes = AppFormatters.escapeCsv(exp.notes ?: "")
                    sb.append("\"${exp.expenseDate}\",\"${exp.expenseTime}\",\"$desc\",\"$cat\",\"$sub\",${exp.amount},\"$pm\",\"$notes\"\n")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Bikash Hisab Expenses Export")
                    putExtra(Intent.EXTRA_TEXT, sb.toString())
                }
                context.startActivity(Intent.createChooser(intent, "Export Expenses CSV"))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP TOTAL & ACTIONS HERO CARD (Matches screenshot exactly)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("filtered_expenses_hero_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1826)),
                border = BorderStroke(1.dp, Color(0xFF1E293B)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    // Small Header: [$] FILTERED EXPENSES TOTAL
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF062A24)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "FILTERED EXPENSES TOTAL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34D399),
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Big amount: ₹1,42,384  (28 transactions)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${currencySymbol}${integerFormat.format(totalFiltered)}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "($totalRecords transactions)",
                            fontSize = 13.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action buttons Row 1: [ ▤ Group by Day ]  [ 📄 Export CSV ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Group by Day button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (groupByDay) Color(0xFF064E3B) else Color(0xFF132235))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (groupByDay) Color(0xFF10B981) else Color(0xFF26354A)
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggleGroupByDay() }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("group_by_day_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ViewAgenda,
                                    contentDescription = null,
                                    tint = if (groupByDay) Color(0xFF34D399) else Color(0xFFE2E8F0),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Group by Day",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (groupByDay) Color(0xFF34D399) else Color(0xFFE2E8F0)
                                )
                            }
                        }

                        // Export CSV button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF132235))
                                .border(
                                    BorderStroke(1.dp, Color(0xFF26354A)),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { handleExportCsv() }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("export_csv_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Export CSV",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action buttons Row 2: [ + Add Expense ] [ AI Voice ]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF00D09C))
                                .clickable { onOpenAddExpense() }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .testTag("hero_add_expense_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF060D17),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Add Expense",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF060D17)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF06B6D4))
                                .clickable { onOpenAiVoice() }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("transactions_ai_voice_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "AI Voice Expense",
                                    tint = Color(0xFF060D17),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "AI Voice",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF060D17)
                                )
                            }
                        }
                    }
                }
            }
        }

        // SEARCH BAR & FILTER BUTTON
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Search Input Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Search by description, notes, category...",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0C1826),
                        unfocusedContainerColor = Color(0xFF0C1826),
                        focusedBorderColor = Color(0xFF10B981),
                        unfocusedBorderColor = Color(0xFF1E293B),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filters Button Row (Right aligned matching screenshot)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showFilters || isFilterActive) Color(0xFF1E293B) else Color(0xFF132235))
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isFilterActive) Color(0xFF10B981) else Color(0xFF26354A)
                                ),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { showFilters = !showFilters }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("filters_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = if (isFilterActive) Color(0xFF10B981) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isFilterActive) "Filters (Active)" else "Filters",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFilterActive) Color(0xFF10B981) else Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                // Expandable Filters Panel
                AnimatedVisibility(
                    visible = showFilters,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0C1826))
                            .border(BorderStroke(1.dp, Color(0xFF1E293B)), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Filter by Category",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Category Chips
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                val isSelected = selectedCategoryFilter == "all"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MintPrimary else Color(0xFF132235))
                                        .clickable { onCategoryFilterChange("all") }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "All Categories",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFF060D17) else Color(0xFFCBD5E1)
                                    )
                                }
                            }
                            items(categories.filter { !it.isArchived }) { cat ->
                                val isSelected = selectedCategoryFilter == cat.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MintPrimary else Color(0xFF132235))
                                        .clickable { onCategoryFilterChange(cat.id) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = cat.name,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color(0xFF060D17) else Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Filter by Payment Method",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Payment Chips
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(paymentMethods) { pm ->
                                val isSelected = selectedPaymentFilter == pm
                                val label = if (pm == "all") "All Methods" else pm
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(0xFF10B981) else Color(0xFF132235))
                                        .clickable { onPaymentFilterChange(pm) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) Color.White else Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }

                        if (isFilterActive) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Clear all filters",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense,
                                modifier = Modifier
                                    .clickable {
                                        onCategoryFilterChange("all")
                                        onPaymentFilterChange("all")
                                    }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // TRANSACTION CARDS LIST
        if (filteredExpenses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No transactions found matching your criteria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        } else if (groupByDay && groupedExpenses != null) {
            groupedExpenses.forEach { (date, dayExpenses) ->
                val dayTotal = dayExpenses.sumOf { it.amount }
                item(key = "day_header_$date") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppFormatters.formatDateDisplay(date),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Total: ${currencySymbol}${integerFormat.format(dayTotal)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseExpense
                        )
                    }
                }
                items(dayExpenses, key = { it.id }) { exp ->
                    ScreenshotExpenseCardItem(
                        exp = exp,
                        categoryMap = categoryMap,
                        currencySymbol = currencySymbol,
                        integerFormat = integerFormat,
                        onPaymentFilter = { pm ->
                            onPaymentFilterChange(pm)
                            Toast.makeText(context, "Filtered by $pm", Toast.LENGTH_SHORT).show()
                        },
                        onDuplicate = {
                            onDuplicateExpense(exp)
                            Toast.makeText(context, "Expense duplicated", Toast.LENGTH_SHORT).show()
                        },
                        onEdit = { onEditExpense(exp) },
                        onDelete = { onDeleteExpense(exp) },
                        onViewPhoto = onViewPhoto
                    )
                }
            }
        } else {
            items(pagedExpenses, key = { it.id }) { exp ->
                ScreenshotExpenseCardItem(
                    exp = exp,
                    categoryMap = categoryMap,
                    currencySymbol = currencySymbol,
                    integerFormat = integerFormat,
                    onPaymentFilter = { pm ->
                        onPaymentFilterChange(pm)
                        Toast.makeText(context, "Filtered by $pm", Toast.LENGTH_SHORT).show()
                    },
                    onDuplicate = {
                        onDuplicateExpense(exp)
                        Toast.makeText(context, "Expense duplicated", Toast.LENGTH_SHORT).show()
                    },
                    onEdit = { onEditExpense(exp) },
                    onDelete = { onDeleteExpense(exp) },
                    onViewPhoto = onViewPhoto
                )
            }
        }

        // BOTTOM PAGINATION FOOTER (Only when not grouped by day)
        if (!groupByDay && totalRecords > 0) {
            item {
                val startIndex = (currentPage - 1) * pageSize + 1
                val endIndex = minOf(currentPage * pageSize, totalRecords)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // "Showing 1 to 15 of 28 records"
                    Text(
                        text = buildAnnotatedString {
                            append("Showing ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                append("$startIndex")
                            }
                            append(" to ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                append("$endIndex")
                            }
                            append(" of ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                append("$totalRecords")
                            }
                            append(" records")
                        },
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Controls: [ < ]  Page 1 of 2  [ > ]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Previous Page Button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (currentPage > 1) Color(0xFF132235) else Color(0xFF0F1A28))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (currentPage > 1) Color(0xFF26354A) else Color(0xFF162338)
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = currentPage > 1) {
                                    if (currentPage > 1) currentPage--
                                }
                                .testTag("pagination_prev_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Page",
                                tint = if (currentPage > 1) Color.White else Color(0xFF475569),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = "Page $currentPage of $totalPages",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )

                        // Next Page Button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (currentPage < totalPages) Color(0xFF132235) else Color(0xFF0F1A28))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (currentPage < totalPages) Color(0xFF26354A) else Color(0xFF162338)
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = currentPage < totalPages) {
                                    if (currentPage < totalPages) currentPage++
                                }
                                .testTag("pagination_next_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Page",
                                tint = if (currentPage < totalPages) Color.White else Color(0xFF475569),
                                modifier = Modifier.size(22.dp)
                            )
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

/**
 * Transaction Card Item meticulously matching the uploaded screenshot:
 * - Left: Category icon inside a tinted rounded container
 * - Middle: Description, Category • Subcategory subtitle
 * - Top-Right: Amount in bold pink-red (-₹XXX)
 * - Bottom Row: Date/Time on left, and Payment Pill + [Copy] [Edit] [Delete] icons on right
 */
@Composable
fun ScreenshotExpenseCardItem(
    exp: ExpenseEntity,
    categoryMap: Map<String, CategoryEntity>,
    currencySymbol: String,
    integerFormat: DecimalFormat,
    onDuplicate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPaymentFilter: (String) -> Unit = {},
    onViewPhoto: (String) -> Unit = {}
) {
    val cat = categoryMap[exp.categoryId]
    val catName = cat?.name ?: "Other Expenses"
    val catColor = try {
        Color(android.graphics.Color.parseColor(cat?.colorHex ?: "#10B981"))
    } catch (_: Exception) {
        EmeraldPrimary
    }

    val catIcon = resolveCategoryIcon(exp.categoryId, cat?.icon)
    val formattedDateTime = formatExpenseDateTime(exp.expenseDate, exp.expenseTime)

    // Format subcategory subtitle: e.g. "Groceries & Household • Vegetables"
    val subcategoryText = if (!exp.subcategoryId.isNullOrBlank()) {
        "$catName • ${exp.subcategoryId}"
    } else {
        catName
    }

    // Clean payment method display: simplify "bKash / Nagad / UPI" or "UPI (GPay/PhonePe...)" to "UPI"
    val paymentDisplay = AppFormatters.normalizePaymentMethodKey(exp.paymentMethod)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onEdit() }
            .testTag("expense_item_${exp.id}"),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1826)),
        border = BorderStroke(1.dp, Color(0xFF162338)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            // TOP ROW: Category Icon + Description + Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon Box
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(catColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = catIcon,
                        contentDescription = catName,
                        tint = catColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Middle: Title & Category Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = exp.description,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        // Amount (Top Right in vivid red-pink, e.g. -₹280)
                        Text(
                            text = "-${currencySymbol}${integerFormat.format(exp.amount)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF43F5E),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = subcategoryText,
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // BOTTOM ROW: Date/Time on left, Payment Pill & Actions on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Date & Time: "29 Oct 2026 • 09:00 AM"
                Text(
                    text = formattedDateTime,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )

                // Right: [ Payment Pill ] [ Copy ] [ Edit ] [ Delete ]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Photo Receipt Pill if attached
                    if (!exp.photoPath.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF062A24))
                                .border(BorderStroke(1.dp, MintPrimary.copy(alpha = 0.5f)), RoundedCornerShape(6.dp))
                                .clickable { onViewPhoto(exp.photoPath) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("photo_pill_${exp.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Photo,
                                contentDescription = "View Receipt Photo",
                                tint = MintPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Payment Method Pill (Tap to filter by this method)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF132235))
                            .border(BorderStroke(1.dp, Color(0xFF26354A)), RoundedCornerShape(6.dp))
                            .clickable { onPaymentFilter(paymentDisplay) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("payment_pill_${exp.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = paymentDisplay,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Copy / Duplicate Icon
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF132235))
                            .clickable { onDuplicate() }
                            .testTag("duplicate_expense_${exp.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Duplicate",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // Edit Icon
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF132235))
                            .clickable { onEdit() }
                            .testTag("edit_expense_${exp.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // Delete Icon
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF132235))
                            .clickable { onDelete() }
                            .testTag("delete_expense_${exp.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Formats YYYY-MM-DD and HH:mm to "29 Oct 2026 • 09:00 AM" matching the screenshot
 */
private fun formatExpenseDateTime(dateStr: String, timeStr: String): String {
    val datePart = try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val d = parser.parse(dateStr)
        if (d != null) {
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(d)
        } else dateStr
    } catch (_: Exception) {
        dateStr
    }

    val timePart = try {
        val tParser = SimpleDateFormat("HH:mm", Locale.US)
        val t = tParser.parse(timeStr)
        if (t != null) {
            SimpleDateFormat("hh:mm a", Locale.US).format(t)
        } else timeStr
    } catch (_: Exception) {
        timeStr
    }

    return "$datePart • $timePart"
}

/**
 * Resolves category icon matching the screenshot visuals
 */
private fun resolveCategoryIcon(catId: String, iconKey: String?): ImageVector {
    return when (catId) {
        "cat_groceries" -> Icons.Default.ShoppingCart
        "cat_food" -> Icons.Default.Restaurant
        "cat_dairy" -> Icons.Default.LocalDrink
        "cat_fuel" -> Icons.Default.LocalGasStation
        "cat_bills" -> Icons.Default.FlashOn
        "cat_shopping" -> Icons.Default.ShoppingBag
        "cat_healthcare" -> Icons.Default.Favorite
        "cat_entertainment" -> Icons.Default.Movie
        "cat_education" -> Icons.Default.School
        "cat_home" -> Icons.Default.Home
        "cat_travel" -> Icons.Default.Flight
        "cat_family" -> Icons.Default.People
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
            "milk", "localdrink" -> Icons.Default.LocalDrink
            "utensilscrossed", "restaurant", "food" -> Icons.Default.Restaurant
            "fuel", "gas" -> Icons.Default.LocalGasStation
            "zap", "bolt", "flash" -> Icons.Default.FlashOn
            "shoppingbag" -> Icons.Default.ShoppingBag
            "heartpulse", "favorite", "medical" -> Icons.Default.Favorite
            "graduationcap", "school" -> Icons.Default.School
            "film", "movie" -> Icons.Default.Movie
            "home" -> Icons.Default.Home
            "plane", "flight" -> Icons.Default.Flight
            "users", "people" -> Icons.Default.People
            else -> Icons.Default.Payments
        }
    }
}
