package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteSearch
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.preferences.SalaryAdjustment
import com.example.data.preferences.SalaryRules
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceStatus
import com.example.data.preferences.SelfAttendanceStore
import com.example.data.preferences.SelfAttendanceSubjectSummary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private val SaFilterChipShape16 = RoundedCornerShape(16.dp)
private val SaMenuDialogShape22 = RoundedCornerShape(22.dp)
private val SaMenuItemShape11 = RoundedCornerShape(11.dp)
private val SA_MENU_ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
private val SA_MENU_DMY_DATE_REGEX = Regex("^\\d{2}/\\d{2}/\\d{4}$")
private val SA_MENU_ISO_FMT_TL = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
private val SA_SEARCH_FILTER_OPTIONS = listOf(
    "ALL" to "All",
    "PRESENT" to "Present",
    "ABSENT" to "Absent",
    "HALF" to "Half Day",
    "OT" to "OT",
    "SHIFT" to "Shift",
    "OFF" to "Weekly Off",
    "LEAVE" to "Leave",
    "HOLIDAY" to "Holiday"
)

/**
 * Exact 3-dot overflow menu matching the uploaded Self Attendance menu screenshot,
 * adapting seamlessly between Dark (Black) and Light (White) themes.
 */
@Composable
internal fun SelfAttendanceOverflowMenu(
    expanded: Boolean,
    hideInsights: Boolean,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit,
    onAddSubject: () -> Unit,
    onCalculateSalary: () -> Unit,
    onSalaryRules: () -> Unit,
    onAdvancesPayments: () -> Unit,
    onOpenReports: () -> Unit,
    onToggleInsights: () -> Unit,
    onSearchAttendance: () -> Unit,
    onSearchNotes: () -> Unit,
    onHelpColours: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(x = (-6).dp, y = 4.dp),
        shape = RoundedCornerShape(16.dp),
        containerColor = liquidGlassDropdownBg(isDarkMode),
        shadowElevation = 14.dp,
        modifier = Modifier
            .widthIn(min = 248.dp, max = 276.dp)
            .border(
                1.dp,
                if (isDarkMode) Color.White.copy(alpha = 0.18f) else Color(0xFFCBD5E1),
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 4.dp)
    ) {
        OverflowRichMenuItem(
            icon = Icons.Default.AddCircleOutline,
            title = "Add Subject",
            subtitle = "Create a new attendance subject or switch between subjects.",
            testTagName = "sa_menu_add_subject",
            saColors = saColors,
            onClick = {
                onDismiss()
                onAddSubject()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.Calculate,
            title = "Calculate Salary",
            subtitle = "See what you earned this month, this salary cycle or between two dates.",
            testTagName = "sa_menu_calculate_salary",
            saColors = saColors,
            onClick = {
                onDismiss()
                onCalculateSalary()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.Tune,
            title = "Salary rules",
            subtitle = "Set this subject's pay, paid leave, weekly offs, late rule and salary cycle.",
            testTagName = "sa_menu_salary_rules",
            saColors = saColors,
            onClick = {
                onDismiss()
                onSalaryRules()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.AccountBalanceWallet,
            title = "Advances & payments",
            subtitle = "Note advances, deductions and bonuses; they come off or add to the net salary.",
            testTagName = "sa_menu_advances",
            saColors = saColors,
            onClick = {
                onDismiss()
                onAdvancesPayments()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.Description,
            title = "Reports (PDF/EXCEL)",
            subtitle = "Export attendance & salary reports as PDF, Excel (.xls) or CSV.",
            testTagName = "sa_menu_reports",
            saColors = saColors,
            onClick = {
                onDismiss()
                onOpenReports()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.BarChart,
            title = if (hideInsights) "Show Insights" else "Hide Insights",
            subtitle = "The summary under the calendar: attendance ring, last month compared and earnings.",
            testTagName = "sa_menu_toggle_insights",
            saColors = saColors,
            onClick = {
                onDismiss()
                onToggleInsights()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.ContentPasteSearch,
            title = "Search Attendance",
            subtitle = "Jump to any date to see or mark it.",
            testTagName = "sa_menu_search_attendance",
            saColors = saColors,
            onClick = {
                onDismiss()
                onSearchAttendance()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.Default.EditNote,
            title = "Search Notes",
            subtitle = "Find a note you wrote on any day, and go to that day.",
            testTagName = "sa_menu_search_notes",
            saColors = saColors,
            onClick = {
                onDismiss()
                onSearchNotes()
            }
        )
        OverflowRichMenuItem(
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            title = "Help: colours and marks",
            subtitle = "What each colour and mark on the calendar means.",
            testTagName = "sa_menu_help",
            saColors = saColors,
            onClick = {
                onDismiss()
                onHelpColours()
            }
        )
    }
}

@Composable
private fun OverflowRichMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTagName: String,
    saColors: SelfAttendanceThemeColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = saColors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = saColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                lineHeight = 13.5.sp,
                color = saColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CalculateSalaryDialog(
    title: String,
    displayYear: Int,
    displayMonth: Int,
    days: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onOpenSalaryRules: () -> Unit,
    onOpenAdvances: () -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val otDisplayColor = if (isDarkMode) SaOtYellow else Color(0xFFB45309)
    val context = LocalContext.current
    val store = remember(context) { SelfAttendanceStore(context) }
    val rules = remember { store.loadSalaryRules() }
    val adjustments = remember { store.loadSalaryAdjustments() }

    // 0 = This Month, 1 = Salary Cycle, 2 = Custom
    var mode by remember { mutableIntStateOf(0) }
    var customStart by remember(displayYear, displayMonth) {
        mutableStateOf(String.format(Locale.US, "%04d-%02d-01", displayYear, displayMonth + 1))
    }
    var customEnd by remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply {
            set(displayYear, displayMonth, 1)
        }
        mutableStateOf(
            String.format(
                Locale.US,
                "%04d-%02d-%02d",
                displayYear,
                displayMonth + 1,
                cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            )
        )
    }
    var showCustomPicker by remember { mutableStateOf(false) }

    val (rangeStart, rangeEnd, totalDaysInPeriod) = remember(mode, displayYear, displayMonth, rules.salaryCycleStartDay, customStart, customEnd) {
        when (mode) {
            0 -> {
                val cal = Calendar.getInstance().apply {
                    set(displayYear, displayMonth, 1)
                }
                val maxD = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                Triple(
                    String.format(Locale.US, "%04d-%02d-01", displayYear, displayMonth + 1),
                    String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth + 1, maxD),
                    maxD
                )
            }
            1 -> {
                val startDay = rules.salaryCycleStartDay.coerceIn(1, 28)
                val startCal = Calendar.getInstance().apply {
                    set(displayYear, displayMonth, startDay)
                }
                val endCal = (startCal.clone() as Calendar).apply {
                    add(Calendar.MONTH, 1)
                    add(Calendar.DAY_OF_MONTH, -1)
                }
                val startStr = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    startCal.get(Calendar.YEAR),
                    startCal.get(Calendar.MONTH) + 1,
                    startCal.get(Calendar.DAY_OF_MONTH)
                )
                val endStr = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    endCal.get(Calendar.YEAR),
                    endCal.get(Calendar.MONTH) + 1,
                    endCal.get(Calendar.DAY_OF_MONTH)
                )
                val diffDays = (((endCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
                Triple(startStr, endStr, diffDays)
            }
            else -> {
                val s = if (customStart <= customEnd) customStart else customEnd
                val e = if (customStart <= customEnd) customEnd else customStart
                val spanDays = try {
                    val fmt = SA_MENU_ISO_FMT_TL.get()!!
                    val sDate = fmt.parse(s)
                    val eDate = fmt.parse(e)
                    if (sDate != null && eDate != null) {
                        (((eDate.time - sDate.time) / 86_400_000L).toInt() + 1).coerceAtLeast(1)
                    } else 30
                } catch (_: Exception) {
                    30
                }
                Triple(s, e, spanDays)
            }
        }
    }

    val periodDays = remember(days, rangeStart, rangeEnd) {
        days.filterKeys { it in rangeStart..rangeEnd }.values
    }
    val stats = remember(periodDays) { computeStats(periodDays) }

    val dailyRate = if (rules.payType == "DAILY") {
        rules.basePay
    } else {
        if (totalDaysInPeriod > 0) rules.basePay / totalDaysInPeriod.toDouble() else 0.0
    }

    val paidUnits = stats.present.toDouble() +
        stats.halfDays * (rules.halfDayPercent / 100.0) +
        (if (rules.paidLeave) stats.leaves.toDouble() else 0.0) +
        (if (rules.paidWeeklyOff) stats.weeklyOff.toDouble() else 0.0) +
        (if (rules.paidHoliday) stats.holidays.toDouble() else 0.0)

    val baseEarnings = paidUnits * dailyRate
    val otEarnings = stats.otHours * rules.otHourlyRate

    val periodAdjustments = remember(adjustments, rangeStart, rangeEnd) {
        adjustments.filter { it.date in rangeStart..rangeEnd }
    }
    val bonusTotal = periodAdjustments.filter { it.type == "BONUS" }.sumOf { it.amount }
    val advanceDeductionTotal = periodAdjustments.filter { it.type != "BONUS" }.sumOf { it.amount }
    val netSalary = (baseEarnings + otEarnings + bonusTotal - advanceDeductionTotal).coerceAtLeast(0.0)

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MenuDialogHeader(title = "Calculate Salary • $title", saColors = saColors, onDismiss = onDismiss)

            // Period selector tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("This Month", "Salary Cycle", "Custom").forEachIndexed { idx, label ->
                    val selected = mode == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) SaPresentGreen.copy(alpha = 0.18f) else saColors.insetBg)
                            .border(
                                1.dp,
                                if (selected) saColors.accentGreen else saColors.chipBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                mode = idx
                                if (idx == 2) showCustomPicker = true
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) saColors.accentGreen else saColors.textBody
                        )
                    }
                }
            }

            Text(
                text = "Period: ${AppFormatters.formatDateDisplay(rangeStart)}  →  ${AppFormatters.formatDateDisplay(rangeEnd)}",
                fontSize = 12.sp,
                color = saColors.textSecondary
            )

            // Net Salary highlight card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode, RoundedCornerShape(16.dp), accentTint = SaPresentGreen, highlighted = true, elevation = 6.dp)
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "ESTIMATED NET SALARY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = saColors.textSecondary
                )
                Text(
                    text = String.format(Locale.US, "₹%,.0f", netSalary),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = saColors.accentGreen
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%.1f paid days × ₹%.0f/day",
                        paidUnits,
                        dailyRate
                    ),
                    fontSize = 11.5.sp,
                    color = saColors.textBody
                )
            }

            // Breakdown rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInset(isDarkMode, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                SalaryLineRow("Base Pay (${String.format(Locale.US, "%.1f", paidUnits)} days)", String.format(Locale.US, "₹%,.0f", baseEarnings), saColors.textPrimary, saColors.textBody)
                SalaryLineRow("Overtime (${formatHoursCompact(stats.otHours)} hrs × ₹${formatHoursCompact(rules.otHourlyRate)})", String.format(Locale.US, "+₹%,.0f", otEarnings), otDisplayColor, saColors.textBody)
                SalaryLineRow("Bonuses", String.format(Locale.US, "+₹%,.0f", bonusTotal), saColors.accentGreen, saColors.textBody)
                SalaryLineRow("Advances & Deductions", String.format(Locale.US, "-₹%,.0f", advanceDeductionTotal), SaAbsentRed, saColors.textBody)
                HorizontalDivider(color = saColors.divider)
                Text(
                    text = "Present: ${stats.present}  •  Half: ${stats.halfDays}  •  Leave: ${stats.leaves}  •  W/Off: ${stats.weeklyOff}  •  Holiday: ${stats.holidays}",
                    fontSize = 11.sp,
                    color = saColors.textSecondary
                )
            }

            // Quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .liquidGlassPill(isDarkMode, RoundedCornerShape(11.dp))
                        .clickable {
                            onDismiss()
                            onOpenSalaryRules()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Edit Rules", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = saColors.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .liquidGlassPill(isDarkMode, RoundedCornerShape(11.dp))
                        .clickable {
                            onDismiss()
                            onOpenAdvances()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Advances", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = saColors.textPrimary)
                }
            }
        }
    }

    if (showCustomPicker) {
        CustomAttendanceRangeDialog(
            initialStartIso = customStart,
            initialEndIso = customEnd,
            allDays = days,
            isDarkMode = isDarkMode,
            onApply = { s, e ->
                customStart = s
                customEnd = e
            },
            onDismiss = { showCustomPicker = false }
        )
    }
}

@Composable
private fun SalaryLineRow(label: String, value: String, valueColor: Color, labelColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.5.sp, color = labelColor, modifier = Modifier.weight(1f))
        Text(text = value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
internal fun SalaryRulesDialog(
    isDarkMode: Boolean = true,
    onAttendanceDataChanged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val context = LocalContext.current
    val store = remember(context) { SelfAttendanceStore(context) }
    val initial = remember { store.loadSalaryRules() }

    var payType by remember { mutableStateOf(initial.payType) }
    var basePayText by remember { mutableStateOf(formatHoursCompact(initial.basePay)) }
    var otRateText by remember { mutableStateOf(formatHoursCompact(initial.otHourlyRate)) }
    var halfDayPercentText by remember { mutableStateOf(initial.halfDayPercent.toString()) }
    var cycleStartText by remember { mutableStateOf(initial.salaryCycleStartDay.toString()) }
    var lateRuleText by remember { mutableStateOf(initial.lateRuleCount.toString()) }
    var paidLeave by remember { mutableStateOf(initial.paidLeave) }
    var paidWeeklyOff by remember { mutableStateOf(initial.paidWeeklyOff) }
    var paidHoliday by remember { mutableStateOf(initial.paidHoliday) }

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuDialogHeader(title = "Salary Rules", saColors = saColors, onDismiss = onDismiss)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("MONTHLY" to "Monthly Salary", "DAILY" to "Daily Wage").forEach { (code, label) ->
                    val selected = payType == code
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) SaPresentGreen.copy(alpha = 0.18f) else saColors.insetBg)
                            .border(1.dp, if (selected) saColors.accentGreen else saColors.chipBorder, RoundedCornerShape(8.dp))
                            .clickable { payType = code }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) saColors.accentGreen else saColors.textPrimary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = basePayText,
                onValueChange = { basePayText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(if (payType == "DAILY") "Daily Wage (₹)" else "Monthly Salary (₹)", fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = otRateText,
                    onValueChange = { otRateText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("OT Rate (₹/hr)", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = halfDayPercentText,
                    onValueChange = { halfDayPercentText = it.filter { c -> c.isDigit() } },
                    label = { Text("Half Day %", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = cycleStartText,
                    onValueChange = { cycleStartText = it.filter { c -> c.isDigit() } },
                    label = { Text("Cycle Day (1-28)", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lateRuleText,
                    onValueChange = { lateRuleText = it.filter { c -> c.isDigit() } },
                    label = { Text("Late Rule (days)", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            RuleSwitchRow("Paid Leave", paidLeave, saColors) { paidLeave = it }
            RuleSwitchRow("Paid Weekly Off", paidWeeklyOff, saColors) { paidWeeklyOff = it }
            RuleSwitchRow("Paid Holiday", paidHoliday, saColors) { paidHoliday = it }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .liquidGlassButton(isDarkMode, RoundedCornerShape(12.dp), SaPresentGreen)
                    .clickable {
                        store.saveSalaryRules(
                            SalaryRules(
                                payType = payType,
                                basePay = basePayText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: initial.basePay,
                                otHourlyRate = otRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: initial.otHourlyRate,
                                paidLeave = paidLeave,
                                paidWeeklyOff = paidWeeklyOff,
                                paidHoliday = paidHoliday,
                                halfDayPercent = halfDayPercentText.toIntOrNull()?.coerceIn(0, 100) ?: 50,
                                lateRuleCount = lateRuleText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                salaryCycleStartDay = cycleStartText.toIntOrNull()?.coerceIn(1, 28) ?: 1
                            )
                        )
                        onAttendanceDataChanged()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Save Salary Rules", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042013))
            }
        }
    }
}

@Composable
private fun RuleSwitchRow(label: String, checked: Boolean, saColors: SelfAttendanceThemeColors, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassInset(saColors.isDarkMode, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 13.5.sp, color = saColors.textPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SaPresentGreen
            )
        )
    }
}

@Composable
internal fun AdvancesPaymentsDialog(
    isDarkMode: Boolean = true,
    onAttendanceDataChanged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val context = LocalContext.current
    val store = remember(context) { SelfAttendanceStore(context) }
    var items by remember { mutableStateOf(store.loadSalaryAdjustments()) }

    var selectedType by remember { mutableStateOf("ADVANCE") }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val totalBonus = items.filter { it.type == "BONUS" }.sumOf { it.amount }
    val totalDeduct = items.filter { it.type != "BONUS" }.sumOf { it.amount }

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuDialogHeader(title = "Advances & Payments", saColors = saColors, onDismiss = onDismiss)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInset(isDarkMode, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "Bonus: +₹%,.0f", totalBonus),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.accentGreen
                )
                Text(
                    text = String.format(Locale.US, "Adv/Ded: -₹%,.0f", totalDeduct),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaAbsentRed
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ADVANCE" to "Advance", "DEDUCTION" to "Deduction", "BONUS" to "Bonus").forEach { (code, label) ->
                    val active = selectedType == code
                    val accent = if (code == "BONUS") saColors.accentGreen else SaHalfDayOrange
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accent.copy(alpha = 0.18f) else saColors.insetBg)
                            .border(1.dp, if (active) accent else saColors.chipBorder, RoundedCornerShape(8.dp))
                            .clickable { selectedType = code }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) accent else saColors.textPrimary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    placeholder = { Text("Amount ₹", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = { Text("Note", fontSize = 12.sp) },
                    singleLine = true,
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                )
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaPresentGreen)
                        .clickable {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) {
                                val entry = SalaryAdjustment(
                                    id = UUID.randomUUID().toString(),
                                    type = selectedType,
                                    amount = amt,
                                    date = AppFormatters.getTodayDate(),
                                    note = noteText.trim()
                                )
                                val next = listOf(entry) + items
                                items = next
                                store.saveSalaryAdjustments(next)
                                onAttendanceDataChanged()
                                amountText = ""
                                noteText = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color(0xFF042013))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (items.isEmpty()) {
                    item(key = "adj_empty", contentType = "adj_empty") {
                        Text(
                            text = "No advances, deductions or bonuses added yet.",
                            fontSize = 12.sp,
                            color = saColors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(items = items, key = { it.id }, contentType = { "adj_row" }) { entry ->
                        val isBonus = entry.type == "BONUS"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode, SaMenuItemShape11)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.type.lowercase().replaceFirstChar { it.uppercase() }} • ${entry.date}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = saColors.textPrimary
                                )
                                if (entry.note.isNotBlank()) {
                                    Text(text = entry.note, fontSize = 11.sp, color = saColors.textSecondary)
                                }
                            }
                            Text(
                                text = String.format(Locale.US, "%s₹%,.0f", if (isBonus) "+" else "-", entry.amount),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBonus) saColors.accentGreen else SaAbsentRed
                            )
                            IconButton(
                                onClick = {
                                    val next = items.filterNot { it.id == entry.id }
                                    items = next
                                    store.saveSalaryAdjustments(next)
                                    onAttendanceDataChanged()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = saColors.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchAttendanceDialog(
    days: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onJumpToDate: (isoDate: String) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var dateInput by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }

    val matching = remember(days, dateInput, filter) {
        days.values
            .filter { day ->
                val matchesFilter = when (filter) {
                    "PRESENT" -> day.status == SelfAttendanceStatus.PRESENT
                    "ABSENT" -> day.status == SelfAttendanceStatus.ABSENT
                    "HALF" -> day.status == SelfAttendanceStatus.HALF_DAY
                    "OT" -> day.otHours > 0.0
                    "SHIFT" -> day.shift.isNotBlank()
                    "OFF" -> day.status == SelfAttendanceStatus.WEEKLY_OFF
                    "LEAVE" -> day.status == SelfAttendanceStatus.LEAVE
                    "HOLIDAY" -> day.status == SelfAttendanceStatus.HOLIDAY
                    else -> true
                }
                val q = dateInput.trim()
                val matchesQuery = q.isEmpty() ||
                    AppFormatters.formatDateDisplay(day.date).contains(q, ignoreCase = true) ||
                    day.date.contains(q, ignoreCase = true) ||
                    day.status.label.contains(q, ignoreCase = true) ||
                    day.shift.contains(q, ignoreCase = true)
                matchesFilter && matchesQuery
            }
            .sortedByDescending { it.date }
    }

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuDialogHeader(title = "Search Attendance", saColors = saColors, onDismiss = onDismiss)

            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                placeholder = { Text("Date (DD/MM/YYYY) or shift...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = saColors.textSecondary, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick jump button if valid DD/MM/YYYY or ISO date entered
            val trimmedDate = dateInput.trim()
            val jumpIso = when {
                SA_MENU_DMY_DATE_REGEX.matches(trimmedDate) -> {
                    val converted = AppFormatters.formatDdMmYyyyToIsoYmd(trimmedDate)
                    if (SA_MENU_ISO_DATE_REGEX.matches(converted)) converted else null
                }
                SA_MENU_ISO_DATE_REGEX.matches(trimmedDate) -> trimmedDate
                else -> null
            }
            if (jumpIso != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SaPresentGreen)
                        .clickable {
                            onDismiss()
                            onJumpToDate(jumpIso)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Jump to ${AppFormatters.formatDateDisplay(jumpIso)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF042013)
                    )
                }
            }

            LazyRow(
                state = rememberLazyListState(),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = SA_SEARCH_FILTER_OPTIONS,
                    key = { it.first },
                    contentType = { "sa_filter_chip" }
                ) { (key, label) ->
                    val active = filter == key
                    Box(
                        modifier = Modifier
                            .clip(SaFilterChipShape16)
                            .background(if (active) SaPresentGreen.copy(alpha = 0.20f) else saColors.insetBg)
                            .border(1.dp, if (active) saColors.accentGreen else saColors.chipBorder, SaFilterChipShape16)
                            .clickable { filter = key }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) saColors.accentGreen else saColors.textPrimary
                        )
                    }
                }
            }

            val visibleMatching = remember(matching) { matching.take(60) }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (visibleMatching.isEmpty()) {
                    item(key = "search_att_empty", contentType = "search_empty") {
                        Text(
                            text = "No matching attendance days found.",
                            fontSize = 12.5.sp,
                            color = saColors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(items = visibleMatching, key = { it.date }, contentType = { "search_att_row" }) { day ->
                        val badgeColor = when (day.status) {
                            SelfAttendanceStatus.PRESENT -> SaPresentGreen
                            SelfAttendanceStatus.ABSENT -> SaAbsentRed
                            SelfAttendanceStatus.HALF_DAY -> SaHalfDayOrange
                            SelfAttendanceStatus.WEEKLY_OFF -> SaWeeklyOffRed
                            SelfAttendanceStatus.LEAVE -> SaLeaveBlue
                            SelfAttendanceStatus.HOLIDAY -> SaHolidayPurple
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode, SaMenuItemShape11)
                                .clickable {
                                    onDismiss()
                                    onJumpToDate(day.date)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(badgeColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatMenuDateLabel(day.date),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = saColors.textPrimary
                                )
                                val meta = buildList {
                                    add(day.status.label)
                                    if (day.shift.isNotBlank()) add("Shift ${day.shift}")
                                    if (day.otHours > 0.0) add("OT ${formatHoursCompact(day.otHours)}h")
                                }.joinToString(" • ")
                                Text(text = meta, fontSize = 11.5.sp, color = saColors.textSecondary)
                            }
                            Text(text = "Open ›", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = saColors.accentGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchNotesDialog(
    days: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onJumpToDate: (isoDate: String) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var query by remember { mutableStateOf("") }
    val notedDays = remember(days, query) {
        val q = query.trim()
        days.values
            .filter { it.note.isNotBlank() }
            .filter { q.isEmpty() || it.note.contains(q, ignoreCase = true) || it.date.contains(q, ignoreCase = true) }
            .sortedByDescending { it.date }
    }

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuDialogHeader(title = "Search Notes", saColors = saColors, onDismiss = onDismiss)

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search your day notes...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = saColors.textSecondary, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (notedDays.isEmpty()) {
                    item(key = "search_notes_empty", contentType = "search_empty") {
                        Text(
                            text = "No notes found. Tap any date → More Options → Add / Edit Note.",
                            fontSize = 12.5.sp,
                            color = saColors.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(items = notedDays, key = { it.date }, contentType = { "search_note_row" }) { day ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode, SaMenuItemShape11)
                                .clickable {
                                    onDismiss()
                                    onJumpToDate(day.date)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatMenuDateLabel(day.date),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = saColors.accentGreen
                                )
                                Text(
                                    text = day.status.label,
                                    fontSize = 11.5.sp,
                                    color = saColors.textSecondary
                                )
                            }
                            Text(
                                text = day.note,
                                fontSize = 13.sp,
                                color = saColors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HelpColoursMarksDialog(
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val neutralBadgeBg = if (isDarkMode) Color(0xFF101216) else Color(0xFFE2E8F0)
    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuDialogHeader(title = "Help: Colours & Marks", saColors = saColors, onDismiss = onDismiss)

            HelpLegendRow(SaPresentGreen, "P", Color.White, "Present", "Full working day attended.", saColors)
            HelpLegendRow(SaAbsentRed, "A", Color.White, "Absent", "Marked absent for the day.", saColors)
            HelpLegendRow(SaHalfDayOrange, "H", Color.White, "Half Day", "Counted as 0.5 day attended.", saColors)
            HelpLegendRow(neutralBadgeBg, "Off", SaWeeklyOffRed, "Weekly Off", "Non-working rest day (red label).", saColors)
            HelpLegendRow(SaLeaveBlue, "L", Color.White, "Leave", "Privileged, Casual, Sick or Other leave.", saColors)
            HelpLegendRow(SaHolidayPurple, "Hol", Color.White, "Holiday", "Public or company holiday.", saColors)
            HelpLegendRow(SaPresentGreen, "OT", SaOtYellow, "OT 2h / G+2h", "Overtime hours and shift code on the day.", saColors)
            HelpLegendRow(neutralBadgeBg, "B/G", if (isDarkMode) Color(0xFFFACC15) else Color(0xFFB45309), "Shift Marks", "M = Morning, AF = Afternoon, N = Night, G = General, A/B/C shifts.", saColors)
            HelpLegendRow(neutralBadgeBg, "14", saColors.textPrimary, "Blue Outline", "Highlights today's date on the calendar.", saColors, border = SaSelectedBlueBorder)
        }
    }
}

@Composable
private fun HelpLegendRow(
    bgColor: Color,
    badgeText: String,
    badgeTextColor: Color,
    title: String,
    description: String,
    saColors: SelfAttendanceThemeColors,
    border: Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassInset(saColors.isDarkMode, RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(bgColor)
                .then(
                    if (border != null) Modifier.border(2.dp, border, RoundedCornerShape(6.dp))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = badgeTextColor
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = saColors.textPrimary)
            Text(text = description, fontSize = 11.5.sp, color = saColors.textSecondary)
        }
    }
}

@Composable
private fun AnimatedMenuDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedDialogBox {
            content()
        }
    }
}

@Composable
private fun MenuDialogHeader(
    title: String,
    saColors: SelfAttendanceThemeColors,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Bold,
            color = saColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = saColors.textSecondary, modifier = Modifier.size(19.dp))
        }
    }
}

private val SA_MENU_ISO_FMT = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
private val SA_MENU_LABEL_FMT = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy (EEE)", Locale.US) }

private fun formatMenuDateLabel(isoDate: String): String {
    return try {
        val parsed = SA_MENU_ISO_FMT.get()!!.parse(isoDate)
        if (parsed != null) SA_MENU_LABEL_FMT.get()!!.format(parsed) else isoDate
    } catch (_: Exception) {
        isoDate
    }
}

@Composable
internal fun AddSubjectDialog(
    subjects: List<SelfAttendanceSubjectSummary>,
    isDarkMode: Boolean = true,
    onAddSubject: (title: String, targetPercent: Int) -> Unit,
    onSwitchSubject: (subjectId: String) -> Unit,
    onDeleteSubject: (subjectId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var nameText by remember { mutableStateOf("") }
    var targetPercentText by remember { mutableStateOf("81") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val cleanName = nameText.trim()
    val canAdd = cleanName.isNotEmpty()
    val targetPresets = remember { listOf(75, 80, 85, 90) }

    AnimatedMenuDialog(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, SaMenuDialogShape22, accentTint = SaPresentGreen)
                .padding(16.dp)
                .testTag("sa_add_subject_dialog"),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            MenuDialogHeader(title = "Add Subject", saColors = saColors, onDismiss = onDismiss)

            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it.take(60) },
                label = { Text("Subject / Company Name", fontSize = 12.sp) },
                placeholder = { Text("e.g. Office, College, Shop, Shift A", fontSize = 12.sp) },
                singleLine = true,
                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sa_add_subject_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = targetPercentText,
                    onValueChange = { raw ->
                        targetPercentText = raw.filter { it.isDigit() }.take(3)
                    },
                    label = { Text("Target %", fontSize = 11.5.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("sa_add_subject_target_input")
                )

                Row(
                    modifier = Modifier.weight(1.45f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    targetPresets.forEach { preset ->
                        val active = targetPercentText == preset.toString()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) SaPresentGreen.copy(alpha = 0.22f) else saColors.insetBg
                                )
                                .border(
                                    1.dp,
                                    if (active) saColors.accentGreen else saColors.chipBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { targetPercentText = preset.toString() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$preset%",
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) saColors.accentGreen else saColors.textPrimary
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (canAdd) {
                            Modifier.liquidGlassButton(isDarkMode, RoundedCornerShape(12.dp), SaPresentGreen)
                        } else {
                            Modifier
                                .background(saColors.insetBg)
                                .border(1.dp, saColors.chipBorder, RoundedCornerShape(12.dp))
                        }
                    )
                    .clickable(enabled = canAdd) {
                        val safeTarget = targetPercentText.toIntOrNull()?.coerceIn(1, 100) ?: 81
                        onAddSubject(cleanName, safeTarget)
                        onDismiss()
                    }
                    .testTag("sa_add_subject_confirm_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = if (canAdd) Color(0xFF042013) else saColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add & Switch Subject",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canAdd) Color(0xFF042013) else saColors.textSecondary
                    )
                }
            }

            if (subjects.isNotEmpty()) {
                HorizontalDivider(color = saColors.divider)
                Text(
                    text = "Your Subjects (${subjects.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = saColors.textSecondary
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        items = subjects,
                        key = { it.id },
                        contentType = { "sa_subject_row" }
                    ) { subject ->
                        val isConfirmingDelete = pendingDeleteId == subject.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode, SaMenuItemShape11)
                                .then(
                                    if (subject.isActive) {
                                        Modifier.border(
                                            1.dp,
                                            saColors.accentGreen.copy(alpha = 0.75f),
                                            SaMenuItemShape11
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (!subject.isActive) {
                                        onSwitchSubject(subject.id)
                                    }
                                    onDismiss()
                                }
                                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                .testTag("sa_subject_item_${subject.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (subject.isActive) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Active subject",
                                    tint = saColors.accentGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (subject.isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (subject.isActive) saColors.accentGreen else saColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${subject.dayCount} days • Target ${subject.targetPercent}%" +
                                        if (subject.isActive) " • Active" else "",
                                    fontSize = 11.sp,
                                    color = saColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (subjects.size > 1) {
                                if (isConfirmingDelete) {
                                    Box(
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SaAbsentRed)
                                            .clickable {
                                                pendingDeleteId = null
                                                onDeleteSubject(subject.id)
                                            }
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Delete",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { pendingDeleteId = subject.id },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete ${subject.title}",
                                            tint = saColors.textSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
