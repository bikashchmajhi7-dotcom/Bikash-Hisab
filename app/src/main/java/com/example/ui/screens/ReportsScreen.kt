package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseExpense
import com.example.util.AppFormatters
import com.example.util.AppStrings

@Composable
fun ReportsScreen(
    expenses: List<ExpenseEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    var reportTab by remember { mutableStateOf("monthly") } // daily, monthly, quarterly, yearly, custom
    var selectedYear by remember { mutableStateOf(2026) }
    var customStartDate by remember { mutableStateOf("2026-10-01") }
    var customEndDate by remember { mutableStateOf(AppFormatters.getTodayDate()) }

    val reportTabs = listOf(
        "daily" to "Daily",
        "monthly" to "Monthly",
        "quarterly" to "Quarterly",
        "yearly" to "Yearly",
        "custom" to "Custom Range"
    )

    fun shareReportCSV() {
        val sb = StringBuilder()
        sb.append("Date,Time,Description,Category,Subcategory,PaymentMethod,Amount,Currency,Notes\n")
        expenses.forEach { exp ->
            val catName = categoryMap[exp.categoryId]?.name ?: "Uncategorized"
            sb.append("\"${exp.expenseDate}\",\"${exp.expenseTime}\",\"${exp.description}\",\"$catName\",\"${exp.subcategoryId ?: ""}\",\"${exp.paymentMethod}\",${exp.amount},\"${exp.currency}\",\"${exp.notes ?: ""}\"\n")
        }
        val total = expenses.sumOf { it.amount }
        sb.append("TOTAL,,,,,,$total,\"${currencySymbol}\",\"Total ${expenses.size} expenses\"\n")

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, sb.toString())
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "Share Bikash Hisab CSV")
        context.startActivity(shareIntent)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            // Header Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Financial Reports & Ledger",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Calendar breakdown for daily, monthly, and quarterly audit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { shareReportCSV() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Mode Switcher Chips
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(reportTabs) { (key, label) ->
                            val isSelected = reportTab == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { reportTab = key }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1. DAILY REPORT
        if (reportTab == "daily") {
            val dailyGrouped = expenses.groupBy { it.expenseDate }.entries.sortedByDescending { it.key }
            items(dailyGrouped) { (date, items) ->
                val dayTotal = items.sumOf { it.amount }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppFormatters.formatDateDisplay(date),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppFormatters.formatAmount(dayTotal, currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = RoseExpense
                            )
                        }
                        Text(
                            text = "${items.size} transactions recorded",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        items.forEach { exp ->
                            val cat = categoryMap[exp.categoryId]
                            val catName = cat?.name ?: "Other"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${exp.description} ($catName)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = AppFormatters.formatAmount(exp.amount, currencySymbol),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. MONTHLY REPORT (12 Calendar Months)
        if (reportTab == "monthly") {
            val months = listOf(
                "01" to "January",
                "02" to "February",
                "03" to "March",
                "04" to "April",
                "05" to "May",
                "06" to "June",
                "07" to "July",
                "08" to "August",
                "09" to "September",
                "10" to "October",
                "11" to "November",
                "12" to "December"
            )
            val monthTotals = months.map { (num, name) ->
                val prefix = "$selectedYear-$num"
                val monthExps = expenses.filter { it.expenseDate.startsWith(prefix) }
                Triple(name, monthExps.sumOf { it.amount }, monthExps.size)
            }
            val maxMonth = monthTotals.maxOfOrNull { it.second } ?: 1.0

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "All 12 Calendar Months of $selectedYear",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        monthTotals.forEach { (mName, total, count) ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = mName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = AppFormatters.formatAmount(total, currencySymbol),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Black,
                                        color = if (total > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val progress = if (maxMonth > 0) (total / maxMonth).toFloat().coerceIn(0f, 1f) else 0f
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = EmeraldPrimary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Text(
                                    text = "$count transactions recorded",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. QUARTERLY REPORT (Q1, Q2, Q3, Q4)
        if (reportTab == "quarterly") {
            val quarters = listOf(
                "Q1 (Jan - Mar)" to listOf("01", "02", "03"),
                "Q2 (Apr - Jun)" to listOf("04", "05", "06"),
                "Q3 (Jul - Sep)" to listOf("07", "08", "09"),
                "Q4 (Oct - Dec)" to listOf("10", "11", "12")
            )
            items(quarters) { (qName, mList) ->
                val qExps = expenses.filter { exp ->
                    exp.expenseDate.startsWith("$selectedYear-") && mList.any { m -> exp.expenseDate.contains("-$m-") }
                }
                val qTotal = qExps.sumOf { it.amount }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = qName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = AppFormatters.formatAmount(qTotal, currencySymbol),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = RoseExpense
                            )
                        }
                        Text(text = "${qExps.size} transactions", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // 4. YEARLY REPORT
        if (reportTab == "yearly") {
            val years = expenses.mapNotNull { it.expenseDate.take(4).toIntOrNull() }.distinct().sortedDescending()
            items(if (years.isEmpty()) listOf(2026) else years) { yr ->
                val yrExps = expenses.filter { it.expenseDate.startsWith("$yr-") }
                val yrTotal = yrExps.sumOf { it.amount }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Year $yr", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(text = "${yrExps.size} expenses", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = AppFormatters.formatAmount(yrTotal, currencySymbol),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = EmeraldPrimary
                        )
                    }
                }
            }
        }

        // 5. CUSTOM DATE AUDIT
        if (reportTab == "custom") {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Configure Custom Audit Range", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customStartDate,
                                onValueChange = { customStartDate = it },
                                label = { Text("Start Date") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customEndDate,
                                onValueChange = { customEndDate = it },
                                label = { Text("End Date") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val filtered = expenses.filter { it.expenseDate >= customStartDate && it.expenseDate <= customEndDate }
                        val customTotal = filtered.sumOf { it.amount }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Interval Total Spend:", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = AppFormatters.formatAmount(customTotal, currencySymbol),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = RoseExpense
                            )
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
