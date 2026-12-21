package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassListRow
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import com.example.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val TxHeroShape = RoundedCornerShape(24.dp)
private val TxBtnPillShape22 = RoundedCornerShape(22.dp)
private val TxCardShape20 = RoundedCornerShape(20.dp)
private val TxFilterPanelShape = RoundedCornerShape(18.dp)
private val TxSearchShape = RoundedCornerShape(16.dp)
private val TxPillShape13 = RoundedCornerShape(13.dp)
private val TxPillShape12 = RoundedCornerShape(12.dp)
private val TxSmallIconShape7 = RoundedCornerShape(7.dp)

private val TX_PAYMENT_METHODS = listOf("all", "Cash", "UPI", "Debit Card", "Credit Card", "Bank Transfer", "Other")

@Immutable
private data class TransactionRowUi(
    val expense: ExpenseEntity,
    val catName: String,
    val catColor: Color,
    val catIcon: ImageVector,
    val formattedAmount: String,
    val subtitleText: String,
    val formattedDateTime: String,
    val paymentDisplay: String
)

@Immutable
private data class GroupedDaySectionUi(
    val date: String,
    val formattedDate: String,
    val formattedTotal: String,
    val rows: List<TransactionRowUi>
)

@Immutable
private data class TxRowThemePalette(
    val textPrimary: Color,
    val textSecondary: Color,
    val textChip: Color,
    val photoTint: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val photoBg: Color,
    val photoBorder: Color,
    val deleteBg: Color,
    val deleteBorder: Color
)

@Immutable
private data class TxFilteredBundle(
    val filteredExpenses: List<ExpenseEntity>,
    val totalFilteredFormatted: String
)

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
    onViewPhoto: (String) -> Unit = {},
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textChip = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155)
    val accentEmerald = if (isDarkMode) Color(0xFF10B981) else Color(0xFF047857)
    val accentMintText = if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
    val rowPalette = remember(isDarkMode) {
        TxRowThemePalette(
            textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A),
            textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
            textChip = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155),
            photoTint = if (isDarkMode) MintPrimary else Color(0xFF047857),
            pillBg = if (isDarkMode) Color(0x22FFFFFF) else Color(0xB8FFFFFF),
            pillBorder = if (isDarkMode) Color(0x38FFFFFF) else Color(0x440F172A),
            photoBg = if (isDarkMode) MintPrimary.copy(alpha = 0.18f) else MintPrimary.copy(alpha = 0.14f),
            photoBorder = MintPrimary.copy(alpha = if (isDarkMode) 0.55f else 0.45f),
            deleteBg = if (isDarkMode) RoseExpense.copy(alpha = 0.14f) else RoseExpense.copy(alpha = 0.10f),
            deleteBorder = RoseExpense.copy(alpha = if (isDarkMode) 0.42f else 0.34f)
        )
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }

    var showFilters by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    val pageSize = 15

    val useSyncCompute = expenses.size <= 200
    val syncFilteredBundle = remember(
        if (useSyncCompute) expenses else null,
        if (useSyncCompute) searchQuery else "",
        if (useSyncCompute) selectedCategoryFilter else "",
        if (useSyncCompute) selectedPaymentFilter else "",
        if (useSyncCompute) categoryMap else null,
        if (useSyncCompute) currencySymbol else ""
    ) {
        if (useSyncCompute) {
            computeFilteredTransactions(
                expenses = expenses,
                searchQuery = searchQuery,
                selectedCategoryFilter = selectedCategoryFilter,
                selectedPaymentFilter = selectedPaymentFilter,
                categoryMap = categoryMap,
                currencySymbol = currencySymbol
            )
        } else {
            null
        }
    }
    var asyncFilteredBundle by remember { mutableStateOf<TxFilteredBundle?>(null) }
    LaunchedEffect(expenses, searchQuery, selectedCategoryFilter, selectedPaymentFilter, categoryMap, currencySymbol) {
        if (expenses.size > 200) {
            asyncFilteredBundle = withContext(Dispatchers.Default) {
                computeFilteredTransactions(
                    expenses = expenses,
                    searchQuery = searchQuery,
                    selectedCategoryFilter = selectedCategoryFilter,
                    selectedPaymentFilter = selectedPaymentFilter,
                    categoryMap = categoryMap,
                    currencySymbol = currencySymbol
                )
            }
        }
    }
    val emptyFilteredBundle = remember(currencySymbol) {
        TxFilteredBundle(emptyList(), "${currencySymbol}0")
    }
    val filteredBundle = syncFilteredBundle ?: asyncFilteredBundle ?: emptyFilteredBundle
    val filteredExpenses = filteredBundle.filteredExpenses
    val totalFilteredFormatted = filteredBundle.totalFilteredFormatted

    @OptIn(ExperimentalFoundationApi::class)
    val listState = rememberLazyListState(
        prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    )

    // Reset pagination to page 1 whenever filters or search query change
    LaunchedEffect(searchQuery, selectedCategoryFilter, selectedPaymentFilter, filteredExpenses.size) {
        currentPage = 1
    }

    LaunchedEffect(currentPage, groupByDay) {
        if (listState.firstVisibleItemIndex > 1) {
            listState.scrollToItem(0)
        }
    }

    val totalRecords = filteredExpenses.size
    val totalPages = maxOf(1, (totalRecords + pageSize - 1) / pageSize)

    val pagedExpenses = remember(filteredExpenses, currentPage, pageSize, groupByDay) {
        if (groupByDay || filteredExpenses.isEmpty()) {
            filteredExpenses
        } else {
            val start = ((currentPage - 1) * pageSize).coerceIn(0, filteredExpenses.size)
            val end = (start + pageSize).coerceAtMost(filteredExpenses.size)
            filteredExpenses.subList(start, end)
        }
    }

    // Precompute formatted row UI models & grouped day sections (offloaded to Dispatchers.Default for large grouped lists)
    val useSyncRows = pagedExpenses.size <= 200
    val syncRowsAndSections = remember(
        if (useSyncRows) pagedExpenses else null,
        if (useSyncRows) categoryMap else null,
        if (useSyncRows) currencySymbol else "",
        if (useSyncRows) groupByDay else false
    ) {
        if (useSyncRows) {
            computeTxRowsAndSections(pagedExpenses, categoryMap, currencySymbol, groupByDay)
        } else {
            null
        }
    }
    var asyncRowsAndSections by remember {
        mutableStateOf<Pair<List<TransactionRowUi>, List<GroupedDaySectionUi>>?>(null)
    }
    LaunchedEffect(pagedExpenses, categoryMap, currencySymbol, groupByDay) {
        if (pagedExpenses.size > 200) {
            asyncRowsAndSections = withContext(Dispatchers.Default) {
                computeTxRowsAndSections(pagedExpenses, categoryMap, currencySymbol, groupByDay)
            }
        }
    }
    val (pagedRowModels, groupedSections) = syncRowsAndSections
        ?: asyncRowsAndSections
        ?: (emptyList<TransactionRowUi>() to emptyList())

    val isFilterActive = selectedCategoryFilter != "all" || selectedPaymentFilter != "all"
    val handlePaymentTap = remember(onPaymentFilterChange, context) {
        { pm: String ->
            onPaymentFilterChange(pm)
            Toast.makeText(context, "Filtered by $pm", Toast.LENGTH_SHORT).show()
        }
    }
    val handleDuplicateTap = remember(onDuplicateExpense, context) {
        { exp: ExpenseEntity ->
            onDuplicateExpense(exp)
            Toast.makeText(context, "Expense duplicated", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP TOTAL & ACTIONS HERO CARD (Liquid Glass)
        item(key = "tx_hero_card", contentType = "tx_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .liquidGlassHeroCard(isDarkMode = isDarkMode, shape = TxHeroShape)
                    .padding(18.dp)
                    .testTag("filtered_expenses_hero_card")
            ) {
                // Small Header: [$] FILTERED EXPENSES TOTAL
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .liquidGlassIconBox(isDarkMode, MintPrimary, TxSmallIconShape7),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            tint = accentEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = AppStrings.pick(language, "FILTERED EXPENSES TOTAL", "মোট খরচ (ফিল্টার)", "कुल खर्च (फ़िल्टर)"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentMintText,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Big amount: ₹1,42,384  (28 transactions)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = totalFilteredFormatted,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = textPrimary
                    )
                    Text(
                        text = AppStrings.pick(language, "($totalRecords transactions)", "($totalRecords টি লেনদেন)", "($totalRecords लेन-देन)"),
                        fontSize = 13.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action buttons: [ Group by Day ]  [ + Add Expense ] (Liquid Glass)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = TxPillShape13,
                                isSelected = groupByDay,
                                accentColor = MintPrimary
                            )
                            .clickable { onToggleGroupByDay() }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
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
                                tint = if (groupByDay) accentMintText else textPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = AppStrings.t("group_by_day", language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (groupByDay) accentMintText else textPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .liquidGlassButton(
                                isDarkMode = isDarkMode,
                                shape = TxBtnPillShape22,
                                accentColor = MintPrimary
                            )
                            .clickable { onOpenAddExpense() }
                            .padding(horizontal = 20.dp, vertical = 11.dp)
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
                                tint = Color(0xFF062322),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = AppStrings.t("add_expense", language),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF062322)
                            )
                        }
                    }
                }
            }
        }

        // SEARCH BAR & FILTER BUTTON
        item(key = "tx_search_bar", contentType = "tx_search") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
            ) {
                // Search Input Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = AppStrings.t("search_hint", language),
                            fontSize = 13.sp,
                            color = textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = TxSearchShape,
                    colors = liquidGlassTextFieldColors(isDarkMode, accentEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filters Button Row (Liquid Glass Pill)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = TxPillShape12,
                                isSelected = showFilters || isFilterActive,
                                accentColor = MintPrimary
                            )
                            .clickable { showFilters = !showFilters }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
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
                                tint = if (isFilterActive || showFilters) accentMintText else textChip,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isFilterActive) "Filters (Active)" else "Filters",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFilterActive || showFilters) accentMintText else textChip
                            )
                        }
                    }
                }

                // Expandable Filters Panel (Liquid Glass Card)
                AnimatedVisibility(
                    visible = showFilters,
                    enter = appExpandPanelEnter(),
                    exit = appExpandPanelExit()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .liquidGlassCard(isDarkMode = isDarkMode, shape = TxFilterPanelShape)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Filter by Category", "ক্যাটাগরি অনুযায়ী ফিল্টার", "श्रेणी से फ़िल्टर करें"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val catFilterRowState = rememberLazyListState()
                        val payFilterRowState = rememberLazyListState()
                        val chipSelectedBg = remember(isDarkMode) {
                            MintPrimary.copy(alpha = if (isDarkMode) 0.24f else 0.16f)
                        }
                        val chipSelectedBorder = remember(isDarkMode) {
                            MintPrimary.copy(alpha = if (isDarkMode) 0.72f else 0.58f)
                        }
                        val chipUnselectedBg = remember(isDarkMode) {
                            if (isDarkMode) Color(0xFF141A26).copy(alpha = 0.80f) else Color(0xFFF6F8FB)
                        }
                        val chipUnselectedBorder = remember(isDarkMode) {
                            if (isDarkMode) Color.White.copy(alpha = 0.18f) else Color(0xFFD5DFEA)
                        }
                        val onSelectAllCategories = remember(onCategoryFilterChange) { { onCategoryFilterChange("all") } }

                        // Category Chips (Lightweight Frosted Pills for silky 120Hz horizontal scroll)
                        LazyRow(
                            state = catFilterRowState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            item(key = "cat_all", contentType = "filter_chip") {
                                TransactionFilterChip(
                                    label = AppStrings.pick(language, "All Categories", "সব ক্যাটাগরি", "सभी श्रेणियां"),
                                    isSelected = selectedCategoryFilter == "all",
                                    selectedBg = chipSelectedBg,
                                    selectedBorder = chipSelectedBorder,
                                    unselectedBg = chipUnselectedBg,
                                    unselectedBorder = chipUnselectedBorder,
                                    selectedTextColor = accentMintText,
                                    unselectedTextColor = textChip,
                                    onClick = onSelectAllCategories
                                )
                            }
                            items(activeCategories, key = { it.id }, contentType = { "filter_chip" }) { cat ->
                                val onCatClick = remember(onCategoryFilterChange, cat.id) {
                                    { onCategoryFilterChange(cat.id) }
                                }
                                TransactionFilterChip(
                                    label = cat.name,
                                    isSelected = selectedCategoryFilter == cat.id,
                                    selectedBg = chipSelectedBg,
                                    selectedBorder = chipSelectedBorder,
                                    unselectedBg = chipUnselectedBg,
                                    unselectedBorder = chipUnselectedBorder,
                                    selectedTextColor = accentMintText,
                                    unselectedTextColor = textChip,
                                    onClick = onCatClick
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = AppStrings.pick(language, "Filter by Payment Method", "পেমেন্ট মাধ্যম অনুযায়ী ফিল্টার", "भुगतान माध्यम से फ़िल्टर करें"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Payment Chips (Lightweight Frosted Pills for silky 120Hz horizontal scroll)
                        LazyRow(
                            state = payFilterRowState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            items(TX_PAYMENT_METHODS, key = { it }, contentType = { "filter_chip" }) { pm ->
                                val onPayClick = remember(onPaymentFilterChange, pm) {
                                    { onPaymentFilterChange(pm) }
                                }
                                TransactionFilterChip(
                                    label = if (pm == "all") AppStrings.pick(language, "All Methods", "সব মাধ্যম", "सभी माध्यम") else pm,
                                    isSelected = selectedPaymentFilter == pm,
                                    selectedBg = chipSelectedBg,
                                    selectedBorder = chipSelectedBorder,
                                    unselectedBg = chipUnselectedBg,
                                    unselectedBorder = chipUnselectedBorder,
                                    selectedTextColor = accentMintText,
                                    unselectedTextColor = textChip,
                                    onClick = onPayClick
                                )
                            }
                        }

                        if (isFilterActive) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = AppStrings.pick(language, "Clear all filters", "সব ফিল্টার মুছুন", "सभी फ़िल्टर हटाएं"),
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
            item(key = "tx_empty_state", contentType = "tx_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AppStrings.t("no_expenses", language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSecondary
                    )
                }
            }
        } else if (groupByDay) {
            groupedSections.forEach { section ->
                item(key = "day_header_${section.date}", contentType = "day_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = section.formattedDate,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = section.formattedTotal,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseExpense
                        )
                    }
                }
                items(section.rows, key = { it.expense.id }, contentType = { "expense_card" }) { row ->
                    TransactionRowCard(
                        row = row,
                        isDarkMode = isDarkMode,
                        palette = rowPalette,
                        onPaymentFilter = handlePaymentTap,
                        onDuplicate = handleDuplicateTap,
                        onEdit = onEditExpense,
                        onDelete = onDeleteExpense,
                        onViewPhoto = onViewPhoto
                    )
                }
            }
        } else {
            items(pagedRowModels, key = { it.expense.id }, contentType = { "expense_card" }) { row ->
                TransactionRowCard(
                    row = row,
                    isDarkMode = isDarkMode,
                    palette = rowPalette,
                    onPaymentFilter = handlePaymentTap,
                    onDuplicate = handleDuplicateTap,
                    onEdit = onEditExpense,
                    onDelete = onDeleteExpense,
                    onViewPhoto = onViewPhoto
                )
            }
        }

        // BOTTOM PAGINATION FOOTER (Only when not grouped by day)
        if (!groupByDay && totalRecords > 0) {
            item(key = "tx_pagination_footer", contentType = "tx_pagination") {
                val startIndex = (currentPage - 1) * pageSize + 1
                val endIndex = minOf(currentPage * pageSize, totalRecords)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // "Showing 1 to 15 of 28 records"
                    Text(
                        text = buildAnnotatedString {
                            append("Showing ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textPrimary)) {
                                append("$startIndex")
                            }
                            append(" to ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textPrimary)) {
                                append("$endIndex")
                            }
                            append(" of ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textPrimary)) {
                                append("$totalRecords")
                            }
                            append(" records")
                        },
                        fontSize = 13.sp,
                        color = textSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Controls: [ < ]  Page 1 of 2  [ > ]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Previous Page Button (Liquid Glass)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = TxPillShape12,
                                    isSelected = currentPage > 1,
                                    accentColor = MintPrimary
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
                                tint = if (currentPage > 1) textPrimary else textSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = "Page $currentPage of $totalPages",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )

                        // Next Page Button (Liquid Glass)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = TxPillShape12,
                                    isSelected = currentPage < totalPages,
                                    accentColor = MintPrimary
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
                                tint = if (currentPage < totalPages) textPrimary else textSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    row: TransactionRowUi,
    isDarkMode: Boolean,
    palette: TxRowThemePalette,
    onDuplicate: (ExpenseEntity) -> Unit,
    onEdit: (ExpenseEntity) -> Unit,
    onDelete: (ExpenseEntity) -> Unit,
    onPaymentFilter: (String) -> Unit,
    onViewPhoto: (String) -> Unit
) {
    val exp = row.expense
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary
    val textChip = palette.textChip
    val photoTint = palette.photoTint

    val pillBg = palette.pillBg
    val pillBorder = palette.pillBorder
    val photoBg = palette.photoBg
    val photoBorder = palette.photoBorder
    val deleteBg = palette.deleteBg
    val deleteBorder = palette.deleteBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassListRow(isDarkMode = isDarkMode, shape = TxCardShape20)
            .clickable { onEdit(exp) }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("expense_item_${exp.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlassIconBox(isDarkMode, row.catColor, TxPillShape13),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = row.catIcon,
                    contentDescription = row.catName,
                    tint = row.catColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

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
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Text(
                        text = row.formattedAmount,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoseExpense,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = row.subtitleText,
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.formattedDateTime,
                fontSize = 12.sp,
                color = textSecondary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!exp.photoPath.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fastGlassBadge(photoBg, photoBorder, cornerRadius = 8.dp, borderWidth = 0.8.dp)
                            .clickable { exp.photoPath?.let(onViewPhoto) }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .testTag("photo_pill_${exp.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Photo,
                            contentDescription = "View Receipt Photo",
                            tint = photoTint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fastGlassBadge(pillBg, pillBorder, cornerRadius = 8.dp, borderWidth = 0.8.dp)
                        .clickable { onPaymentFilter(row.paymentDisplay) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("payment_pill_${exp.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = row.paymentDisplay,
                        fontSize = 11.sp,
                        color = textChip,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .fastGlassBadge(pillBg, pillBorder, cornerRadius = 9.dp, borderWidth = 0.8.dp)
                        .clickable { onDuplicate(exp) }
                        .testTag("duplicate_expense_${exp.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate",
                        tint = textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .fastGlassBadge(pillBg, pillBorder, cornerRadius = 9.dp, borderWidth = 0.8.dp)
                        .clickable { onEdit(exp) }
                        .testTag("edit_expense_${exp.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .fastGlassBadge(deleteBg, deleteBorder, cornerRadius = 9.dp, borderWidth = 0.8.dp)
                        .clickable { onDelete(exp) }
                        .testTag("delete_expense_${exp.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = RoseExpense.copy(alpha = 0.88f),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionFilterChip(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedBorder: Color,
    unselectedBg: Color,
    unselectedBorder: Color,
    selectedTextColor: Color,
    unselectedTextColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fastGlassBadge(
                backgroundColor = if (isSelected) selectedBg else unselectedBg,
                borderColor = if (isSelected) selectedBorder else unselectedBorder,
                cornerRadius = 11.dp,
                borderWidth = 0.9.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) selectedTextColor else unselectedTextColor
        )
    }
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
        "cat_dokan" -> Icons.Default.Store
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
            "store", "shop", "dokan", "storefront" -> Icons.Default.Store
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

private fun computeFilteredTransactions(
    expenses: List<ExpenseEntity>,
    searchQuery: String,
    selectedCategoryFilter: String,
    selectedPaymentFilter: String,
    categoryMap: Map<String, CategoryEntity>,
    currencySymbol: String
): TxFilteredBundle {
    val q = searchQuery.trim().lowercase()
    val normalizedFilterPayment = if (selectedPaymentFilter == "all") "" else AppFormatters.normalizePaymentMethodKey(selectedPaymentFilter)
    val hasQuery = q.isNotEmpty()
    val hasDigitQuery = hasQuery && q.any { it.isDigit() }
    val result = ArrayList<ExpenseEntity>(if (hasQuery || selectedCategoryFilter != "all" || selectedPaymentFilter != "all") 32 else expenses.size)
    var sum = 0.0
    for (exp in expenses) {
        val matchesCategory = selectedCategoryFilter == "all" || exp.categoryId == selectedCategoryFilter
        if (!matchesCategory) continue
        val matchesPayment = selectedPaymentFilter == "all" ||
            AppFormatters.normalizePaymentMethodKey(exp.paymentMethod) == normalizedFilterPayment
        if (!matchesPayment) continue
        val matchesSearch = !hasQuery ||
            exp.description.contains(q, ignoreCase = true) ||
            (exp.notes?.contains(q, ignoreCase = true) == true) ||
            (categoryMap[exp.categoryId]?.name?.contains(q, ignoreCase = true) == true) ||
            (exp.subcategoryId?.contains(q, ignoreCase = true) == true) ||
            (hasDigitQuery && exp.amount.toString().contains(q))
        if (matchesSearch) {
            result.add(exp)
            sum += exp.amount
        }
    }
    return TxFilteredBundle(
        filteredExpenses = result,
        totalFilteredFormatted = "${currencySymbol}${AppFormatters.formatInteger(sum)}"
    )
}

private fun computeTxRowsAndSections(
    pagedExpenses: List<ExpenseEntity>,
    categoryMap: Map<String, CategoryEntity>,
    currencySymbol: String,
    groupByDay: Boolean
): Pair<List<TransactionRowUi>, List<GroupedDaySectionUi>> {
    val rows = pagedExpenses.map { exp ->
        val cat = categoryMap[exp.categoryId]
        val catName = cat?.name ?: "Other Expenses"
        val catColor = AppFormatters.parseColorHexCached(cat?.colorHex ?: "#10B981", Color(0xFF10B981))
        val catIcon = resolveCategoryIcon(exp.categoryId, cat?.icon)
        val subtitle = if (!exp.subcategoryId.isNullOrBlank()) "$catName • ${exp.subcategoryId}" else catName
        TransactionRowUi(
            expense = exp,
            catName = catName,
            catColor = catColor,
            catIcon = catIcon,
            formattedAmount = "-${currencySymbol}${AppFormatters.formatInteger(exp.amount)}",
            subtitleText = subtitle,
            formattedDateTime = AppFormatters.formatExpenseDateTime(exp.expenseDate, exp.expenseTime),
            paymentDisplay = AppFormatters.normalizePaymentMethodKey(exp.paymentMethod)
        )
    }
    val sections = if (!groupByDay) {
        emptyList()
    } else {
        val map = LinkedHashMap<String, MutableList<TransactionRowUi>>()
        val sums = HashMap<String, Double>()
        for (row in rows) {
            val date = row.expense.expenseDate
            map.getOrPut(date) { ArrayList() }.add(row)
            sums[date] = (sums[date] ?: 0.0) + row.expense.amount
        }
        map.entries.map { (date, list) ->
            GroupedDaySectionUi(
                date = date,
                formattedDate = AppFormatters.formatDateDisplay(date),
                formattedTotal = "Total: ${currencySymbol}${AppFormatters.formatInteger(sums[date] ?: 0.0)}",
                rows = list
            )
        }
    }
    return rows to sections
}
