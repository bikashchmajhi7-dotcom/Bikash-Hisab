package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassListRow
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DecimalFormat

private val ReportHeroShape24 = RoundedCornerShape(24.dp)
private val ReportCardShape20 = RoundedCornerShape(20.dp)
private val ReportRowShape16 = RoundedCornerShape(16.dp)
private val ReportBtnShape14 = RoundedCornerShape(14.dp)
private val ReportFieldShape12 = RoundedCornerShape(12.dp)
private val ReportIconShape10 = RoundedCornerShape(10.dp)

private val REPORT_CUSTOM_PRESETS = listOf(
    "Last 7 Days" to 7,
    "Last 30 Days" to 30,
    "This Month" to 31,
    "All Time" to 365
)

@Immutable
private data class ReportLedgerRowUi(
    val expense: ExpenseEntity,
    val catName: String,
    val catColor: Color,
    val icon: ImageVector,
    val formattedAmount: String
)

@Immutable
private data class ReportLedgerSectionUi(
    val sectionKey: String,
    val title: String,
    val countLabel: String,
    val formattedTotal: String,
    val rows: List<ReportLedgerRowUi>
)

@Composable
fun ReportsScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = true,
    onEditExpense: (ExpenseEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textChip = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155)
    val accentEmerald = if (isDarkMode) Color(0xFF10B981) else Color(0xFF047857)
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    // Selected Report Tab: "daily", "monthly", "quarterly", "yearly", "custom"
    var selectedReportTab by remember { mutableStateOf("daily") }
    @OptIn(ExperimentalFoundationApi::class)
    val listState = rememberLazyListState(
        prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    )

    LaunchedEffect(selectedReportTab) {
        if (listState.firstVisibleItemIndex > 2) {
            listState.scrollToItem(0)
        }
    }

    // Custom range state & progressive row pagination for smooth rendering on large ledgers
    var customStartDate by remember { mutableStateOf(AppFormatters.getDateBounds("this_month").startDate) }
    var customEndDate by remember { mutableStateOf(AppFormatters.getTodayDate()) }
    var visibleRowLimit by remember { mutableIntStateOf(40) }

    LaunchedEffect(
        selectedReportTab,
        if (selectedReportTab == "custom") customStartDate else "",
        if (selectedReportTab == "custom") customEndDate else ""
    ) {
        visibleRowLimit = 40
    }

    val openDatePicker: (String, (String) -> Unit) -> Unit = remember(context) {
        { currentIso, onPicked ->
            val packed = AppFormatters.parseIsoYmdPacked(currentIso)
                .takeIf { it != 0 }
                ?: AppFormatters.parseIsoYmdPacked(AppFormatters.getTodayDate())
            val initY = AppFormatters.packedYear(packed)
            val initM = (AppFormatters.packedMonth(packed) - 1).coerceIn(0, 11)
            val initD = AppFormatters.packedDay(packed).coerceIn(1, 31)
            DatePickerDialog(
                context,
                { _, year, month0, day ->
                    onPicked(AppFormatters.formatIsoYmd(year, month0 + 1, day))
                },
                initY,
                initM,
                initD
            ).show()
        }
    }

    // Precompute formatted ledger row UI models + sections (sync fast-path <= 200 rows, Dispatchers.Default for large ledgers)
    val useSyncLedger = expenses.size <= 200
    val syncLedgerPair = remember(
        if (useSyncLedger) expenses else null,
        if (useSyncLedger) categoryMap else null,
        if (useSyncLedger) currencySymbol else "",
        if (useSyncLedger) selectedReportTab else "",
        if (useSyncLedger && selectedReportTab == "custom") customStartDate else "",
        if (useSyncLedger && selectedReportTab == "custom") customEndDate else ""
    ) {
        if (useSyncLedger) {
            computeReportLedgerSections(
                expenses = expenses,
                categoryMap = categoryMap,
                currencySymbol = currencySymbol,
                selectedReportTab = selectedReportTab,
                customStartDate = customStartDate,
                customEndDate = customEndDate
            )
        } else {
            null
        }
    }
    var asyncLedgerPair by remember {
        mutableStateOf<Pair<List<ReportLedgerRowUi>, List<ReportLedgerSectionUi>>?>(null)
    }
    LaunchedEffect(
        expenses, categoryMap, currencySymbol, selectedReportTab,
        if (selectedReportTab == "custom") customStartDate else "",
        if (selectedReportTab == "custom") customEndDate else ""
    ) {
        if (expenses.size > 200) {
            asyncLedgerPair = withContext(Dispatchers.Default) {
                computeReportLedgerSections(
                    expenses = expenses,
                    categoryMap = categoryMap,
                    currencySymbol = currencySymbol,
                    selectedReportTab = selectedReportTab,
                    customStartDate = customStartDate,
                    customEndDate = customEndDate
                )
            }
        }
    }
    val (filteredRows, groupedLedgerSections) = syncLedgerPair
        ?: asyncLedgerPair
        ?: (emptyList<ReportLedgerRowUi>() to emptyList())

    val periodTotalFormatted = remember(filteredRows, currencySymbol) {
        var sum = 0.0
        for (row in filteredRows) sum += row.expense.amount
        "$currencySymbol${AppFormatters.formatInteger(sum)}"
    }
    val displaySections = remember(groupedLedgerSections, visibleRowLimit) {
        var remaining = visibleRowLimit
        val out = ArrayList<ReportLedgerSectionUi>(groupedLedgerSections.size)
        for (section in groupedLedgerSections) {
            if (remaining <= 0) break
            if (section.rows.size <= remaining) {
                out.add(section)
                remaining -= section.rows.size
            } else {
                out.add(section.copy(rows = section.rows.take(remaining)))
                remaining = 0
            }
        }
        out
    }
    val hiddenRowCount = (filteredRows.size - visibleRowLimit).coerceAtLeast(0)

    val ioScope = rememberCoroutineScope()
    var activePrintWebView by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            activePrintWebView?.stopLoading()
            activePrintWebView?.destroy()
            activePrintWebView = null
        }
    }

    val latestFilteredRows by rememberUpdatedState(filteredRows)
    val latestCategoryMap by rememberUpdatedState(categoryMap)

    // Function to export CSV of the report (offloaded to Dispatchers.Default)
    val handleExportCsv: () -> Unit = remember(context, ioScope, currencySymbol) {
        {
            val snapshotRows = latestFilteredRows
            if (snapshotRows.isEmpty()) {
                Toast.makeText(context, "No transactions to export", Toast.LENGTH_SHORT).show()
            } else {
                val catSnapshot = latestCategoryMap
                Toast.makeText(context, "Exporting CSV Report...", Toast.LENGTH_SHORT).show()
                ioScope.launch {
                    try {
                        val csvPayload = withContext(Dispatchers.Default) {
                            val sb = StringBuilder(snapshotRows.size * 110 + 128)
                            sb.append("\uFEFF") // UTF-8 BOM
                            sb.append("Date,Time,Description,Category,Subcategory,Payment Method,Amount,Currency,Notes\n")
                            var totalAmount = 0.0
                            for (row in snapshotRows) {
                                val exp = row.expense
                                totalAmount += exp.amount
                                val catName = AppFormatters.escapeCsv(catSnapshot[exp.categoryId]?.name ?: "Uncategorized")
                                val subName = AppFormatters.escapeCsv(exp.subcategoryId ?: "")
                                val desc = AppFormatters.escapeCsv(exp.description)
                                val pm = AppFormatters.escapeCsv(exp.paymentMethod)
                                val notes = AppFormatters.escapeCsv(exp.notes ?: "")
                                sb.append("\"${AppFormatters.formatDateDisplay(exp.expenseDate)}\",\"${exp.expenseTime}\",\"$desc\",\"$catName\",\"$subName\",\"$pm\",${exp.amount},\"${AppFormatters.escapeCsv(exp.currency)}\",\"$notes\"\n")
                            }
                            sb.append("TOTAL,,,,,,$totalAmount,\"$currencySymbol\",\"Total ${snapshotRows.size} transactions\"\n")
                            sb.toString()
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_SUBJECT, "Bikash Hisab Accounting & Audit Ledger")
                            putExtra(Intent.EXTRA_TEXT, csvPayload)
                            type = "text/csv"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Export CSV Report")
                        context.startActivity(shareIntent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "CSV export error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Function to Print / Save as PDF (builds HTML on Dispatchers.Default and prevents WebView leaks)
    val handlePrintOrPdf: () -> Unit = remember(context, ioScope, currencySymbol) {
        {
            val snapshotRows = latestFilteredRows
            if (snapshotRows.isEmpty()) {
                Toast.makeText(context, "No transactions to print", Toast.LENGTH_SHORT).show()
            } else {
                val catSnapshot = latestCategoryMap
                ioScope.launch {
                    try {
                        val (totalAmount, htmlContent) = withContext(Dispatchers.Default) {
                            val localFmt = DecimalFormat("#,##0")
                            var sum = 0.0
                            for (row in snapshotRows) sum += row.expense.amount
                            val htmlBuilder = StringBuilder(snapshotRows.size * 180 + 1600)
                            htmlBuilder.append("""
                                <!DOCTYPE html>
                                <html>
                                <head>
                                    <meta charset="utf-8">
                                    <title>Accounting & Audit Ledger - Bikash Hisab</title>
                                    <style>
                                        body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; margin: 24px; color: #1e293b; }
                                        h1 { font-size: 20px; margin: 0 0 4px 0; color: #0f172a; }
                                        p.subtitle { font-size: 13px; color: #64748b; margin: 0 0 16px 0; }
                                        .summary-box { background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 8px; padding: 12px 16px; margin-bottom: 20px; }
                                        .summary-title { font-size: 12px; font-weight: bold; color: #059669; text-transform: uppercase; letter-spacing: 0.5px; }
                                        .summary-amount { font-size: 24px; font-weight: bold; color: #0f172a; margin: 4px 0; }
                                        table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 12px; }
                                        th { background: #f1f5f9; text-align: left; padding: 8px 10px; border-bottom: 2px solid #cbd5e1; color: #475569; }
                                        td { padding: 8px 10px; border-bottom: 1px solid #e2e8f0; }
                                        tr:nth-child(even) { background: #f8fafc; }
                                        .amount { text-align: right; font-weight: bold; color: #e11d48; }
                                        .date-row { background: #e2e8f0; font-weight: bold; }
                                    </style>
                                </head>
                                <body>
                                    <div class="summary-box">
                                        <div class="summary-title">Bikash Hisab - Comprehensive Financial Reporting</div>
                                        <h1>Accounting & Audit Ledger</h1>
                                        <div class="summary-amount">$currencySymbol ${localFmt.format(sum)}</div>
                                        <div>Total Records: ${snapshotRows.size} transactions</div>
                                    </div>
                                    <table>
                                        <thead>
                                            <tr>
                                                <th>Date</th>
                                                <th>Description</th>
                                                <th>Category</th>
                                                <th>Payment</th>
                                                <th style="text-align:right">Amount</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                            """.trimIndent())

                            val safeCurrency = AppFormatters.escapeHtml(currencySymbol)
                            for (row in snapshotRows) {
                                val exp = row.expense
                                val catName = AppFormatters.escapeHtml(catSnapshot[exp.categoryId]?.name ?: "Uncategorized")
                                val dateStr = AppFormatters.escapeHtml(AppFormatters.formatDateDisplay(exp.expenseDate))
                                val desc = AppFormatters.escapeHtml(exp.description)
                                val pm = AppFormatters.escapeHtml(exp.paymentMethod)
                                htmlBuilder.append("""
                                    <tr>
                                        <td>$dateStr</td>
                                        <td><strong>$desc</strong></td>
                                        <td>$catName</td>
                                        <td>$pm</td>
                                        <td class="amount">$safeCurrency ${localFmt.format(exp.amount)}</td>
                                    </tr>
                                """.trimIndent())
                            }

                            htmlBuilder.append("""
                                        </tbody>
                                    </table>
                                </body>
                                </html>
                            """.trimIndent())
                            sum to htmlBuilder.toString()
                        }

                        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        if (printManager != null) {
                            activePrintWebView?.stopLoading()
                            activePrintWebView?.destroy()
                            val webView = WebView(context)
                            activePrintWebView = webView
                            webView.webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val printAdapter = webView.createPrintDocumentAdapter("Bikash_Hisab_Report")
                                    val printAttributes = PrintAttributes.Builder()
                                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                        .build()
                                    printManager.print("Bikash Hisab Ledger Report", printAdapter, printAttributes)
                                }
                            }
                            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
                            Toast.makeText(context, "Opening Print / Save as PDF...", Toast.LENGTH_SHORT).show()
                        } else {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_SUBJECT, "Bikash Hisab Financial Audit Ledger")
                                putExtra(Intent.EXTRA_TEXT, "Total Spend: $currencySymbol ${AppFormatters.formatInteger(totalAmount)}\nTransactions: ${snapshotRows.size}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Ledger Report"))
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error launching Print: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TOP HERO CARD: Accounting & Audit Ledger (Liquid Glass)
        item(key = "reports_hero", contentType = "reports_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .liquidGlassHeroCard(isDarkMode = isDarkMode, shape = ReportHeroShape24)
                    .padding(18.dp)
                    .testTag("reports_hero_card")
            ) {
                // Green small uppercase badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = accentEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = AppStrings.pick(language, "COMPREHENSIVE FINANCIAL REPORTING", "সম্পূর্ণ আর্থিক রিপোর্ট", "संपूर्ण वित्तीय रिपोर्ट"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentEmerald,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Title
                Text(
                    text = AppStrings.pick(language, "Accounting & Audit Ledger", "হিসাব ও অডিট লেজার", "लेखा और ऑडिट लेजर"),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons: [ Export CSV ] and [ Print / PDF ] (Liquid Glass)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = ReportBtnShape14,
                                isSelected = false
                            )
                            .clickable(onClick = handleExportCsv)
                            .padding(horizontal = 10.dp)
                            .testTag("btn_export_csv"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TableChart,
                                contentDescription = null,
                                tint = accentEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.t("export_csv", language),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .liquidGlassButton(
                                isDarkMode = isDarkMode,
                                shape = ReportBtnShape14,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = handlePrintOrPdf)
                            .padding(horizontal = 10.dp)
                            .testTag("btn_print_pdf_report"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = Color(0xFF062322),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = AppStrings.pick(language, "Print / PDF", "প্রিন্ট / PDF", "प्रिंट / PDF"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF062322),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. REPORT PERIOD TABS CARD (Liquid Glass)
        item(key = "reports_period_tabs", contentType = "reports_period_tabs") {
            val onDailyTab = remember { { selectedReportTab = "daily" } }
            val onMonthlyTab = remember { { selectedReportTab = "monthly" } }
            val onQuarterlyTab = remember { { selectedReportTab = "quarterly" } }
            val onYearlyTab = remember { { selectedReportTab = "yearly" } }
            val onCustomTab = remember { { selectedReportTab = "custom" } }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = ReportCardShape20)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("report_period_selector_card")
            ) {
                    // Row 1: Daily Report | Monthly Report | Quarterly Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportTabPill(
                            label = "Daily Report",
                            isSelected = selectedReportTab == "daily",
                            isDarkMode = isDarkMode,
                            onClick = onDailyTab,
                            modifier = Modifier.weight(1f)
                        )
                        ReportTabPill(
                            label = "Monthly Report",
                            isSelected = selectedReportTab == "monthly",
                            isDarkMode = isDarkMode,
                            onClick = onMonthlyTab,
                            modifier = Modifier.weight(1.1f)
                        )
                        ReportTabPill(
                            label = "Quarterly Report",
                            isSelected = selectedReportTab == "quarterly",
                            isDarkMode = isDarkMode,
                            onClick = onQuarterlyTab,
                            modifier = Modifier.weight(1.15f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Row 2: Yearly Report | Custom Date Range
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportTabPill(
                            label = "Yearly Report",
                            isSelected = selectedReportTab == "yearly",
                            isDarkMode = isDarkMode,
                            onClick = onYearlyTab,
                            modifier = Modifier.weight(1f)
                        )
                        ReportTabPill(
                            label = "Custom Date Range",
                            isSelected = selectedReportTab == "custom",
                            isDarkMode = isDarkMode,
                            onClick = onCustomTab,
                            modifier = Modifier.weight(1.35f)
                        )
                    }

                    // Expandable Custom Date Range Controls (Liquid Glass Inset)
                    AnimatedVisibility(
                        visible = selectedReportTab == "custom",
                        enter = appExpandPanelEnter(),
                        exit = appExpandPanelExit()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .liquidGlassInset(isDarkMode, ReportBtnShape14)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = AppStrings.pick(language, "Select Audit Boundaries", "রিপোর্টের তারিখ বেছে নিন", "रिपोर्ट की तारीख चुनें"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentEmerald
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReportDatePickerButton(
                                    label = AppStrings.pick(language, "From", "শুরু", "से"),
                                    displayDate = AppFormatters.formatIsoYmdToDdMmYyyy(customStartDate),
                                    accentColor = accentEmerald,
                                    isDarkMode = isDarkMode,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    onClick = {
                                        openDatePicker(customStartDate) { picked ->
                                            customStartDate = picked
                                            if (picked > customEndDate) {
                                                customEndDate = picked
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_custom_date_from")
                                )
                                ReportDatePickerButton(
                                    label = AppStrings.pick(language, "To", "শেষ", "तक"),
                                    displayDate = AppFormatters.formatIsoYmdToDdMmYyyy(customEndDate),
                                    accentColor = accentEmerald,
                                    isDarkMode = isDarkMode,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    onClick = {
                                        openDatePicker(customEndDate) { picked ->
                                            customEndDate = picked
                                            if (picked < customStartDate) {
                                                customStartDate = picked
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_custom_date_to")
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Quick Range Preset Chips (Lightweight Frosted Pills)
                            val presetRowState = rememberLazyListState()
                            val presetBg = remember(isDarkMode) {
                                if (isDarkMode) Color(0xFF141A26).copy(alpha = 0.80f) else Color(0xFFF6F8FB)
                            }
                            val presetBorder = remember(isDarkMode) {
                                if (isDarkMode) Color.White.copy(alpha = 0.18f) else Color(0xFFD5DFEA)
                            }
                            LazyRow(
                                state = presetRowState,
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                items(REPORT_CUSTOM_PRESETS, key = { it.first }, contentType = { "preset_chip" }) { (name, days) ->
                                    Box(
                                        modifier = Modifier
                                            .fastGlassBadge(presetBg, presetBorder, cornerRadius = 9.dp, borderWidth = 0.85.dp)
                                            .clickable {
                                                val today = AppFormatters.getTodayDate()
                                                customEndDate = today
                                                customStartDate = when {
                                                    days >= 365 -> "2000-01-01"
                                                    days == 31 -> AppFormatters.getDateBounds("this_month").startDate
                                                    else -> AppFormatters.minusDaysIso(today, days - 1)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(text = name, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = textChip)
                                    }
                                }
                            }
                        }
                    }
            }
        }

        // 3. GROUPED TRANSACTIONS LEDGER (pre-grouped, pre-summed & paginated for smooth scrolling)
        if (displaySections.isEmpty()) {
            item(key = "empty_ledger", contentType = "empty_ledger") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyMsg = when (selectedReportTab) {
                        "daily", "custom" -> AppStrings.pick(language, "No recorded transactions for this period", "এই সময়ে কোনো লেনদেন নেই", "इस अवधि में कोई लेनदेन नहीं है")
                        "monthly" -> AppStrings.pick(language, "No monthly data recorded", "কোনো মাসিক হিসাব নেই", "कोई मासिक डेटा नहीं है")
                        "quarterly" -> AppStrings.pick(language, "No quarterly data recorded", "কোনো ত্রৈমাসিক হিসাব নেই", "कोई त्रैमासिक डेटा नहीं है")
                        else -> AppStrings.pick(language, "No yearly data recorded", "কোনো বাৎসরিক হিসাব নেই", "कोई वार्षिक डेटा नहीं है")
                    }
                    Text(
                        text = emptyMsg,
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                }
            }
        } else {
            item(key = "ledger_period_summary", contentType = "ledger_period_summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${minOf(filteredRows.size, visibleRowLimit)} / ${filteredRows.size} ${AppStrings.pick(language, "transactions", "টি লেনদেন", "लेनदेन")}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textSecondary
                    )
                    Text(
                        text = "${AppStrings.pick(language, "Total", "মোট", "कुल")}: $periodTotalFormatted",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentEmerald
                    )
                }
            }

            displaySections.forEach { section ->
                item(
                    key = "${selectedReportTab}_header_${section.sectionKey}",
                    contentType = "ledger_group_header"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = section.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = section.countLabel,
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }

                        Text(
                            text = section.formattedTotal,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseExpense
                        )
                    }
                }

                items(
                    items = section.rows,
                    key = { "${selectedReportTab}_item_${it.expense.id}" },
                    contentType = { "ledger_expense_row" }
                ) { row ->
                    LedgerExpenseRowCard(
                        row = row,
                        isDarkMode = isDarkMode,
                        onEdit = onEditExpense
                    )
                }
            }

            if (hiddenRowCount > 0) {
                item(key = "reports_load_more", contentType = "reports_load_more") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val nextBatch = minOf(40, hiddenRowCount)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = ReportBtnShape14,
                                    isSelected = true
                                )
                                .clickable { visibleRowLimit += 40 }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("btn_reports_show_more"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = accentEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = AppStrings.pick(
                                        language,
                                        "Show $nextBatch more ($hiddenRowCount left)",
                                        "আরও ${nextBatch}টি দেখুন (বাকি $hiddenRowCount)",
                                        "और $nextBatch देखें ($hiddenRowCount बाकी)"
                                    ),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = ReportBtnShape14,
                                    isSelected = false
                                )
                                .clickable { visibleRowLimit = filteredRows.size }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("btn_reports_show_all"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = AppStrings.pick(language, "All", "সব", "सभी"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentEmerald,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun ReportDatePickerButton(
    label: String,
    displayDate: String,
    accentColor: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .minimumInteractiveComponentSize()
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = ReportFieldShape12,
                isSelected = false
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                maxLines = 1
            )
            Text(
                text = displayDate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = "$label $displayDate",
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Filter Tab Pill component matching the uploaded screenshot:
 * - Active: Dark green tinted pill background + Mint green text
 * - Inactive: Transparent background + Slate gray text
 */
@Composable
private fun ReportTabPill(
    label: String,
    isSelected: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeText = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val inactiveText = if (isDarkMode) Color(0xFFA5B4C6) else Color(0xFF475569)
    val selectionAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = AppSilkEase),
        label = "report_tab_pill_alpha"
    )

    Box(
        modifier = modifier
            .drawWithCache {
                val radiusPx = 11.dp.toPx()
                val cornerRadius = CornerRadius(radiusPx, radiusPx)
                val fillBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(
                            MintPrimary.copy(alpha = 0.28f),
                            MintPrimary.copy(alpha = 0.14f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.94f),
                            MintPrimary.copy(alpha = 0.16f)
                        )
                    }
                )
                val borderBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(
                            Color.White.copy(alpha = 0.44f),
                            MintPrimary.copy(alpha = 0.45f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            MintPrimary.copy(alpha = 0.35f)
                        )
                    }
                )
                val borderStroke = Stroke(width = 1.dp.toPx())
                onDrawBehind {
                    val alpha = selectionAlphaState.value
                    if (alpha > 0.01f) {
                        drawRoundRect(
                            brush = fillBrush,
                            cornerRadius = cornerRadius,
                            alpha = alpha
                        )
                        drawRoundRect(
                            brush = borderBrush,
                            cornerRadius = cornerRadius,
                            style = borderStroke,
                            alpha = alpha
                        )
                    }
                }
            }
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) activeText else inactiveText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Single ledger transaction row card (Liquid Glass):
 */
@Composable
private fun LedgerExpenseRowCard(
    row: ReportLedgerRowUi,
    isDarkMode: Boolean,
    onEdit: (ExpenseEntity) -> Unit
) {
    val exp = row.expense
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassListRow(isDarkMode = isDarkMode, shape = ReportRowShape16)
            .clickable { onEdit(exp) }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("ledger_item_${exp.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Icon + Description
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Category icon box (Liquid Glass)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .liquidGlassIconBox(isDarkMode, row.catColor, ReportIconShape10),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = row.icon,
                    contentDescription = row.catName,
                    tint = row.catColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            // Description
            Text(
                text = exp.description,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Right: Amount in bold primary text
        Text(
            text = row.formattedAmount,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
    }
}

/**
 * Resolves category icon matching the screenshot visuals
 */
private fun resolveReportCategoryIcon(catId: String, iconKey: String?): ImageVector {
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

private fun formatMonthKey(monthKey: String): String {
    return try {
        val parts = monthKey.split("-")
        val year = parts[0]
        val monthNum = parts.getOrNull(1) ?: "01"
        val monthName = when (monthNum) {
            "01" -> "January"
            "02" -> "February"
            "03" -> "March"
            "04" -> "April"
            "05" -> "May"
            "06" -> "June"
            "07" -> "July"
            "08" -> "August"
            "09" -> "September"
            "10" -> "October"
            "11" -> "November"
            "12" -> "December"
            else -> monthKey
        }
        "$monthName $year"
    } catch (_: Exception) {
        monthKey
    }
}

private fun getQuarterKey(dateStr: String): String {
    if (dateStr.length < 7) return "Quarter"
    return try {
        val year = dateStr.take(4)
        val month = dateStr.substring(5, 7)
        when (month) {
            "01", "02", "03" -> "Q1 $year (Jan - Mar)"
            "04", "05", "06" -> "Q2 $year (Apr - Jun)"
            "07", "08", "09" -> "Q3 $year (Jul - Sep)"
            "10", "11", "12" -> "Q4 $year (Oct - Dec)"
            else -> "Q4 $year"
        }
    } catch (_: Exception) {
        "Quarter"
    }
}

private fun computeReportLedgerSections(
    expenses: List<ExpenseEntity>,
    categoryMap: Map<String, CategoryEntity>,
    currencySymbol: String,
    selectedReportTab: String,
    customStartDate: String,
    customEndDate: String
): Pair<List<ReportLedgerRowUi>, List<ReportLedgerSectionUi>> {
    val isCustom = selectedReportTab == "custom"
    val start = if (isCustom) minOf(customStartDate.trim(), customEndDate.trim()) else ""
    val end = if (isCustom) maxOf(customStartDate.trim(), customEndDate.trim()) else ""

    val filteredRows = ArrayList<ReportLedgerRowUi>(expenses.size)
    val grouped = HashMap<String, MutableList<ReportLedgerRowUi>>()
    val totals = HashMap<String, Double>()

    for (exp in expenses) {
        if (isCustom && exp.expenseDate !in start..end) continue
        val cat = categoryMap[exp.categoryId]
        val rowUi = ReportLedgerRowUi(
            expense = exp,
            catName = cat?.name ?: "Category",
            catColor = AppFormatters.parseColorHexCached(cat?.colorHex ?: "#10B981", MintPrimary),
            icon = resolveReportCategoryIcon(exp.categoryId, cat?.icon),
            formattedAmount = "$currencySymbol${AppFormatters.formatInteger(exp.amount)}"
        )
        filteredRows.add(rowUi)
        val key = when (selectedReportTab) {
            "daily", "custom" -> exp.expenseDate
            "monthly" -> exp.expenseDate.take(7)
            "quarterly" -> getQuarterKey(exp.expenseDate)
            else -> exp.expenseDate.take(4)
        }
        grouped.getOrPut(key) { ArrayList() }.add(rowUi)
        totals[key] = (totals[key] ?: 0.0) + exp.amount
    }

    val sections = grouped.entries
        .sortedByDescending { it.key }
        .map { (key, list) ->
            val title = when (selectedReportTab) {
                "daily", "custom" -> AppFormatters.formatDateDisplay(key)
                "monthly" -> formatMonthKey(key)
                "quarterly" -> key
                else -> "Year $key"
            }
            val countLabel = when (selectedReportTab) {
                "daily", "custom" -> "(${list.size} ${if (list.size == 1) "transaction" else "transactions"})"
                else -> "(${list.size} transactions)"
            }
            ReportLedgerSectionUi(
                sectionKey = key,
                title = title,
                countLabel = countLabel,
                formattedTotal = "$currencySymbol${AppFormatters.formatInteger(totals[key] ?: 0.0)}",
                rows = list
            )
        }

    return filteredRows to sections
}
