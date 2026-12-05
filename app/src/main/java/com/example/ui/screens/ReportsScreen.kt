package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.util.AppFormatters
import java.text.DecimalFormat

@Composable
fun ReportsScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    modifier: Modifier = Modifier,
    onEditExpense: (ExpenseEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val integerFormat = remember { DecimalFormat("#,##0") }

    // Selected Report Tab: "daily", "monthly", "quarterly", "yearly", "custom"
    var selectedReportTab by remember { mutableStateOf("daily") }

    // Custom range state
    var customStartDate by remember { mutableStateOf(AppFormatters.getDateBounds("this_month").startDate) }
    var customEndDate by remember { mutableStateOf(AppFormatters.getTodayDate()) }

    // Filtered expenses based on active report tab
    val filteredExpenses = remember(expenses, selectedReportTab, customStartDate, customEndDate) {
        when (selectedReportTab) {
            "custom" -> {
                val start = minOf(customStartDate.trim(), customEndDate.trim())
                val end = maxOf(customStartDate.trim(), customEndDate.trim())
                expenses.filter { it.expenseDate in start..end }
            }
            else -> expenses
        }
    }

    // Function to export CSV of the report
    fun handleExportCsv() {
        if (filteredExpenses.isEmpty()) {
            Toast.makeText(context, "No transactions to export", Toast.LENGTH_SHORT).show()
            return
        }
        val sb = StringBuilder()
        sb.append("\uFEFF") // UTF-8 BOM
        sb.append("Date,Time,Description,Category,Subcategory,Payment Method,Amount,Currency,Notes\n")
        filteredExpenses.forEach { exp ->
            val catName = AppFormatters.escapeCsv(categoryMap[exp.categoryId]?.name ?: "Uncategorized")
            val subName = AppFormatters.escapeCsv(exp.subcategoryId ?: "")
            val desc = AppFormatters.escapeCsv(exp.description)
            val pm = AppFormatters.escapeCsv(exp.paymentMethod)
            val notes = AppFormatters.escapeCsv(exp.notes ?: "")
            sb.append("\"${exp.expenseDate}\",\"${exp.expenseTime}\",\"$desc\",\"$catName\",\"$subName\",\"$pm\",${exp.amount},\"${AppFormatters.escapeCsv(exp.currency)}\",\"$notes\"\n")
        }
        val totalAmount = filteredExpenses.sumOf { it.amount }
        sb.append("TOTAL,,,,,,$totalAmount,\"$currencySymbol\",\"Total ${filteredExpenses.size} transactions\"\n")

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, "Bikash Hisab Accounting & Audit Ledger")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            type = "text/csv"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Export CSV Report")
        context.startActivity(shareIntent)
        Toast.makeText(context, "Exporting CSV Report...", Toast.LENGTH_SHORT).show()
    }

    // Function to Print / Save as PDF
    fun handlePrintOrPdf() {
        if (filteredExpenses.isEmpty()) {
            Toast.makeText(context, "No transactions to print", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val totalAmount = filteredExpenses.sumOf { it.amount }
            val htmlBuilder = StringBuilder()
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
                        <p class="subtitle">Structured calendar periods with exact date boundaries</p>
                        <div class="summary-amount">$currencySymbol ${integerFormat.format(totalAmount)}</div>
                        <div>Total Records: ${filteredExpenses.size} transactions</div>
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
            filteredExpenses.forEach { exp ->
                val catName = AppFormatters.escapeHtml(categoryMap[exp.categoryId]?.name ?: "Uncategorized")
                val dateStr = AppFormatters.escapeHtml(AppFormatters.formatDateDisplay(exp.expenseDate))
                val desc = AppFormatters.escapeHtml(exp.description)
                val pm = AppFormatters.escapeHtml(exp.paymentMethod)
                htmlBuilder.append("""
                    <tr>
                        <td>$dateStr</td>
                        <td><strong>$desc</strong></td>
                        <td>$catName</td>
                        <td>$pm</td>
                        <td class="amount">$safeCurrency ${integerFormat.format(exp.amount)}</td>
                    </tr>
                """.trimIndent())
            }

            htmlBuilder.append("""
                        </tbody>
                    </table>
                </body>
                </html>
            """.trimIndent())

            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager != null) {
                val webView = WebView(context)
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
                webView.loadDataWithBaseURL(null, htmlBuilder.toString(), "text/html", "UTF-8", null)
                Toast.makeText(context, "Opening Print / Save as PDF...", Toast.LENGTH_SHORT).show()
            } else {
                // Fallback to sharing formatted report
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_SUBJECT, "Bikash Hisab Financial Audit Ledger")
                    putExtra(Intent.EXTRA_TEXT, "Total Spend: $currencySymbol ${integerFormat.format(totalAmount)}\nTransactions: ${filteredExpenses.size}")
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Ledger Report"))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error launching Print: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
        }

        // 1. TOP HERO CARD: Accounting & Audit Ledger matching uploaded screenshot
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reports_hero_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                border = BorderStroke(1.dp, DarkCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    // Green small uppercase badge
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
                            text = "COMPREHENSIVE FINANCIAL REPORTING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF10B981),
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Title
                    Text(
                        text = "Accounting & Audit Ledger",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // Subtitle
                    Text(
                        text = "Structured calendar periods with exact date boundaries",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action buttons: [ Export CSV ] and [ Print / PDF Report ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Export CSV Button (Outlined dark button with subtle border)
                        OutlinedButton(
                            onClick = { handleExportCsv() },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_export_csv"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF26354A)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF132235),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.TableChart,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export CSV",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Print / PDF Report Button (Filled mint green button)
                        Button(
                            onClick = { handlePrintOrPdf() },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_print_pdf_report"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color(0xFF062322)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = null,
                                tint = Color(0xFF062322),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Print / PDF",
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

        // 2. REPORT PERIOD TABS CARD (2 Rows matching the screenshot)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_period_selector_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                border = BorderStroke(1.dp, DarkCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    // Row 1: Daily Report | Monthly Report | Quarterly Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportTabPill(
                            label = "Daily Report",
                            isSelected = selectedReportTab == "daily",
                            onClick = { selectedReportTab = "daily" },
                            modifier = Modifier.weight(1f)
                        )
                        ReportTabPill(
                            label = "Monthly Report",
                            isSelected = selectedReportTab == "monthly",
                            onClick = { selectedReportTab = "monthly" },
                            modifier = Modifier.weight(1.1f)
                        )
                        ReportTabPill(
                            label = "Quarterly Report",
                            isSelected = selectedReportTab == "quarterly",
                            onClick = { selectedReportTab = "quarterly" },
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
                            onClick = { selectedReportTab = "yearly" },
                            modifier = Modifier.weight(1f)
                        )
                        ReportTabPill(
                            label = "Custom Date Range",
                            isSelected = selectedReportTab == "custom",
                            onClick = { selectedReportTab = "custom" },
                            modifier = Modifier.weight(1.35f)
                        )
                    }

                    // Expandable Custom Date Range Controls
                    if (selectedReportTab == "custom") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0C1322))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Select Audit Boundaries",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customStartDate,
                                    onValueChange = { customStartDate = it },
                                    label = { Text("From (YYYY-MM-DD)", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = TextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color(0xFF131D30),
                                        unfocusedContainerColor = Color(0xFF131D30)
                                    )
                                )
                                OutlinedTextField(
                                    value = customEndDate,
                                    onValueChange = { customEndDate = it },
                                    label = { Text("To (YYYY-MM-DD)", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = TextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color(0xFF131D30),
                                        unfocusedContainerColor = Color(0xFF131D30)
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Quick Range Preset Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val presets = listOf(
                                    "Last 7 Days" to 7,
                                    "Last 30 Days" to 30,
                                    "This Month" to 31,
                                    "All Time" to 365
                                )
                                items(presets) { (name, days) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1E293B))
                                            .clickable {
                                                val today = AppFormatters.getTodayDate()
                                                customEndDate = today
                                                customStartDate = when {
                                                    days >= 365 -> "2000-01-01"
                                                    days == 31 -> AppFormatters.getDateBounds("this_month").startDate
                                                    else -> {
                                                        val cal = java.util.Calendar.getInstance()
                                                        cal.add(java.util.Calendar.DAY_OF_YEAR, -(days - 1))
                                                        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(text = name, fontSize = 10.sp, color = Color(0xFFCBD5E1))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. SECTION HEADER CARD: "Daily Ledger & Category Breakdown" matching screenshot
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_section_header_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                border = BorderStroke(1.dp, DarkCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = when (selectedReportTab) {
                            "daily" -> "Daily Ledger & Category Breakdown"
                            "monthly" -> "Monthly Ledger & Category Breakdown"
                            "quarterly" -> "Quarterly Ledger Breakdown"
                            "yearly" -> "Yearly Ledger Breakdown"
                            else -> "Custom Ledger & Category Breakdown"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when (selectedReportTab) {
                            "daily" -> "Listing expenditures day-by-day with transaction count and category breakdown"
                            "monthly" -> "Listing expenditures month-by-month with transaction count and category breakdown"
                            "quarterly" -> "Listing quarterly financial performance and expenditure summary"
                            "yearly" -> "Listing calendar year expenditures with audit totals"
                            else -> "Listing expenditures within the specified date boundaries"
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // 4. GROUPED TRANSACTIONS LEDGER (Categorized by date or period, matching screenshot)
        if (selectedReportTab == "daily" || selectedReportTab == "custom") {
            val groupedByDay = filteredExpenses.groupBy { it.expenseDate }.entries.sortedByDescending { it.key }
            if (groupedByDay.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No recorded transactions for this period",
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            } else {
                groupedByDay.forEach { (date, dayExpenses) ->
                    val dayTotal = dayExpenses.sumOf { it.amount }
                    val dateFormatted = AppFormatters.formatDateDisplay(date)
                    val transactionCount = dayExpenses.size

                    // Date Header: "29 Oct 2026 (3 transactions)" and right: "₹406"
                    item(key = "header_$date") {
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
                                    text = dateFormatted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "($transactionCount ${if (transactionCount == 1) "transaction" else "transactions"})",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            Text(
                                text = "$currencySymbol${integerFormat.format(dayTotal)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense
                            )
                        }
                    }

                    // Individual transaction items for this day
                    items(dayExpenses, key = { it.id }) { exp ->
                        LedgerExpenseRowCard(
                            exp = exp,
                            categoryMap = categoryMap,
                            currencySymbol = currencySymbol,
                            integerFormat = integerFormat,
                            onClick = { onEditExpense(exp) }
                        )
                    }
                }
            }
        } else if (selectedReportTab == "monthly") {
            // Group by Month (YYYY-MM)
            val groupedByMonth = filteredExpenses.groupBy { it.expenseDate.take(7) }.entries.sortedByDescending { it.key }
            if (groupedByMonth.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No monthly data recorded", fontSize = 13.sp, color = Color(0xFF64748B))
                    }
                }
            } else {
                groupedByMonth.forEach { (monthKey, monthExpenses) ->
                    val monthTotal = monthExpenses.sumOf { it.amount }
                    val monthLabel = formatMonthKey(monthKey)

                    item(key = "month_header_$monthKey") {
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
                                    text = monthLabel,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "(${monthExpenses.size} transactions)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            Text(
                                text = "$currencySymbol${integerFormat.format(monthTotal)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense
                            )
                        }
                    }

                    items(monthExpenses, key = { it.id }) { exp ->
                        LedgerExpenseRowCard(
                            exp = exp,
                            categoryMap = categoryMap,
                            currencySymbol = currencySymbol,
                            integerFormat = integerFormat,
                            onClick = { onEditExpense(exp) }
                        )
                    }
                }
            }
        } else if (selectedReportTab == "quarterly") {
            // Group by Quarter
            val groupedByQuarter = filteredExpenses.groupBy { getQuarterKey(it.expenseDate) }.entries.sortedByDescending { it.key }
            if (groupedByQuarter.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No quarterly data recorded", fontSize = 13.sp, color = Color(0xFF64748B))
                    }
                }
            } else {
                groupedByQuarter.forEach { (quarterKey, qExpenses) ->
                    val qTotal = qExpenses.sumOf { it.amount }
                    item(key = "quarter_header_$quarterKey") {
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
                                    text = quarterKey,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "(${qExpenses.size} transactions)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            Text(
                                text = "$currencySymbol${integerFormat.format(qTotal)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense
                            )
                        }
                    }

                    items(qExpenses, key = { it.id }) { exp ->
                        LedgerExpenseRowCard(
                            exp = exp,
                            categoryMap = categoryMap,
                            currencySymbol = currencySymbol,
                            integerFormat = integerFormat,
                            onClick = { onEditExpense(exp) }
                        )
                    }
                }
            }
        } else if (selectedReportTab == "yearly") {
            // Group by Year
            val groupedByYear = filteredExpenses.groupBy { it.expenseDate.take(4) }.entries.sortedByDescending { it.key }
            if (groupedByYear.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No yearly data recorded", fontSize = 13.sp, color = Color(0xFF64748B))
                    }
                }
            } else {
                groupedByYear.forEach { (yearKey, yrExpenses) ->
                    val yrTotal = yrExpenses.sumOf { it.amount }
                    item(key = "year_header_$yearKey") {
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
                                    text = "Year $yearKey",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "(${yrExpenses.size} transactions)",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }

                            Text(
                                text = "$currencySymbol${integerFormat.format(yrTotal)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense
                            )
                        }
                    }

                    items(yrExpenses, key = { it.id }) { exp ->
                        LedgerExpenseRowCard(
                            exp = exp,
                            categoryMap = categoryMap,
                            currencySymbol = currencySymbol,
                            integerFormat = integerFormat,
                            onClick = { onEditExpense(exp) }
                        )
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
 * Filter Tab Pill component matching the uploaded screenshot:
 * - Active: Dark green tinted pill background + Mint green text
 * - Inactive: Transparent background + Slate gray text
 */
@Composable
private fun ReportTabPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color(0xFF0C2B22) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) Color(0xFF10B981) else Color(0xFF94A3B8),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Single ledger transaction row card matching the screenshot:
 * - Left: Category icon in square tinted container
 * - Middle: Description text in white
 * - Right: Amount in bold white (e.g. ₹280)
 */
@Composable
private fun LedgerExpenseRowCard(
    exp: ExpenseEntity,
    categoryMap: Map<String, CategoryEntity>,
    currencySymbol: String,
    integerFormat: DecimalFormat,
    onClick: () -> Unit
) {
    val cat = categoryMap[exp.categoryId]
    val catColor = try {
        Color(android.graphics.Color.parseColor(cat?.colorHex ?: "#10B981"))
    } catch (_: Exception) {
        MintPrimary
    }
    val icon = resolveReportCategoryIcon(exp.categoryId, cat?.icon)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("ledger_item_${exp.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkCardBg),
        border = BorderStroke(1.dp, DarkCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Icon + Description
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category icon box (tinted background + icon)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(catColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = cat?.name ?: "Category",
                        tint = catColor,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Description
                Text(
                    text = exp.description,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Amount in bold white
            Text(
                text = "$currencySymbol${integerFormat.format(exp.amount)}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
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
