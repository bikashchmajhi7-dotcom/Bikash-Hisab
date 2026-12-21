package com.example.ui.components

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceStore
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.SelfAttendanceReportExporter
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SaReportDialogShape = RoundedCornerShape(22.dp)
private val SaReportCardShape = RoundedCornerShape(16.dp)
private val SaReportBtnShape = RoundedCornerShape(12.dp)
private val SaReportPillShape = RoundedCornerShape(9.dp)
private val SaReportInsetShape = RoundedCornerShape(13.dp)

@Composable
internal fun SelfAttendanceReportsDialog(
    title: String,
    displayYear: Int,
    displayMonth: Int,
    days: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val context = LocalContext.current
    val store = remember(context) { SelfAttendanceStore(context) }
    val rules = remember { store.loadSalaryRules() }
    val adjustments = remember { store.loadSalaryAdjustments() }
    val scope = rememberCoroutineScope()

    // 0 = This Month, 1 = Salary Cycle, 2 = All Time, 3 = Custom
    var mode by remember { mutableIntStateOf(0) }
    var includeSalary by remember { mutableStateOf(true) }
    var includeDetails by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    var customStart by remember(displayYear, displayMonth) {
        mutableStateOf(String.format(Locale.US, "%04d-%02d-01", displayYear, displayMonth + 1))
    }
    var customEnd by remember(displayYear, displayMonth) {
        val cal = Calendar.getInstance().apply { set(displayYear, displayMonth, 1) }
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

    // Keep track of WebView used for PDF printing so it is cleanly destroyed on dismiss
    var activePrintWebView by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            activePrintWebView?.stopLoading()
            activePrintWebView?.destroy()
            activePrintWebView = null
        }
    }

    val (periodLabel, rangeStart, rangeEnd) = remember(
        mode,
        displayYear,
        displayMonth,
        rules.salaryCycleStartDay,
        customStart,
        customEnd,
        days
    ) {
        when (mode) {
            0 -> {
                val cal = Calendar.getInstance().apply { set(displayYear, displayMonth, 1) }
                val maxD = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val label = "${AppFormatters.formatMonthShortName(displayMonth + 1)} $displayYear"
                Triple(
                    label,
                    String.format(Locale.US, "%04d-%02d-01", displayYear, displayMonth + 1),
                    String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth + 1, maxD)
                )
            }
            1 -> {
                val startDay = rules.salaryCycleStartDay.coerceIn(1, 28)
                val startCal = Calendar.getInstance().apply { set(displayYear, displayMonth, startDay) }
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
                Triple("Salary Cycle", startStr, endStr)
            }
            2 -> {
                val sortedKeys = days.keys.sorted()
                val startStr = sortedKeys.firstOrNull() ?: AppFormatters.getTodayDate()
                val endStr = sortedKeys.lastOrNull() ?: AppFormatters.getTodayDate()
                Triple("All Time", startStr, endStr)
            }
            else -> {
                val s = if (customStart <= customEnd) customStart else customEnd
                val e = if (customStart <= customEnd) customEnd else customStart
                Triple("Custom Range", s, e)
            }
        }
    }

    val bundle = remember(
        title,
        periodLabel,
        rangeStart,
        rangeEnd,
        days,
        rules,
        adjustments
    ) {
        SelfAttendanceReportExporter.buildBundle(
            title = title,
            periodLabel = periodLabel,
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            allDays = days,
            rules = rules,
            allAdjustments = adjustments
        )
    }

    val hasRecords = bundle.days.isNotEmpty()
    val excelAccent = if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
    val pdfAccent = if (isDarkMode) Color(0xFFF87171) else Color(0xFFDC2626)

    // Pending content to save via Storage Access Framework (zero storage permissions needed)
    var pendingSaveContent by remember { mutableStateOf<String?>(null) }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.ms-excel")
    ) { uri ->
        val contentToWrite = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && contentToWrite != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(contentToWrite.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: error("Unable to open destination file")
                    }
                    Toast.makeText(context, "Excel report saved successfully", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val contentToWrite = pendingSaveContent
        pendingSaveContent = null
        if (uri != null && contentToWrite != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(contentToWrite.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: error("Unable to open destination file")
                    }
                    Toast.makeText(context, "CSV report saved successfully", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun exportPdf() {
        if (!hasRecords) {
            Toast.makeText(context, "No attendance records for this period", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            try {
                val html = withContext(Dispatchers.Default) {
                    SelfAttendanceReportExporter.buildHtmlForPdf(
                        bundle = bundle,
                        includeSalary = includeSalary,
                        includeDetails = includeDetails
                    )
                }
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val jobName = "${bundle.title}_${bundle.periodLabel}_Attendance"
                        .replace(Regex("[^a-zA-Z0-9_]+"), "_")
                    activePrintWebView?.stopLoading()
                    activePrintWebView?.destroy()
                    val webView = WebView(context)
                    activePrintWebView = webView
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val adapter = webView.createPrintDocumentAdapter(jobName)
                            val attrs = PrintAttributes.Builder()
                                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                .build()
                            printManager.print("${bundle.title} Attendance Report", adapter, attrs)
                        }
                    }
                    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                    Toast.makeText(context, "Opening PDF / Print preview...", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Print / PDF service unavailable", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "PDF export error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    fun shareExcel() {
        if (!hasRecords) {
            Toast.makeText(context, "No attendance records for this period", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            try {
                val chooser = withContext(Dispatchers.IO) {
                    val xml = SelfAttendanceReportExporter.buildExcelXml(
                        bundle = bundle,
                        includeSalary = includeSalary,
                        includeDetails = includeDetails
                    )
                    val fileName = SelfAttendanceReportExporter.buildSafeFileName(bundle, "xls")
                    SelfAttendanceReportExporter.writeAndCreateShareIntent(
                        context = context,
                        fileName = fileName,
                        content = xml,
                        mimeType = "application/vnd.ms-excel",
                        subject = "${bundle.title} Attendance Report (${bundle.periodLabel})",
                        chooserTitle = "Share Excel Report (.xls)"
                    )
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context, "Excel export error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    fun saveExcel() {
        if (!hasRecords) {
            Toast.makeText(context, "No attendance records for this period", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            try {
                val xml = withContext(Dispatchers.Default) {
                    SelfAttendanceReportExporter.buildExcelXml(
                        bundle = bundle,
                        includeSalary = includeSalary,
                        includeDetails = includeDetails
                    )
                }
                val fileName = SelfAttendanceReportExporter.buildSafeFileName(bundle, "xls")
                pendingSaveContent = xml
                saveExcelLauncher.launch(fileName)
            } catch (e: Exception) {
                Toast.makeText(context, "Excel export error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    fun shareCsv() {
        if (!hasRecords) {
            Toast.makeText(context, "No attendance records for this period", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            try {
                val chooser = withContext(Dispatchers.IO) {
                    val csv = SelfAttendanceReportExporter.buildCsv(
                        bundle = bundle,
                        includeSalary = includeSalary,
                        includeDetails = includeDetails
                    )
                    val fileName = SelfAttendanceReportExporter.buildSafeFileName(bundle, "csv")
                    SelfAttendanceReportExporter.writeAndCreateShareIntent(
                        context = context,
                        fileName = fileName,
                        content = csv,
                        mimeType = "text/csv",
                        subject = "${bundle.title} Attendance Report (${bundle.periodLabel})",
                        chooserTitle = "Share CSV Report"
                    )
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                Toast.makeText(context, "CSV export error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    fun saveCsv() {
        if (!hasRecords) {
            Toast.makeText(context, "No attendance records for this period", Toast.LENGTH_SHORT).show()
            return
        }
        isExporting = true
        scope.launch {
            try {
                val csv = withContext(Dispatchers.Default) {
                    SelfAttendanceReportExporter.buildCsv(
                        bundle = bundle,
                        includeSalary = includeSalary,
                        includeDetails = includeDetails
                    )
                }
                val fileName = SelfAttendanceReportExporter.buildSafeFileName(bundle, "csv")
                pendingSaveContent = csv
                saveCsvLauncher.launch(fileName)
            } catch (e: Exception) {
                Toast.makeText(context, "CSV export error: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isExporting = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedDialogBox {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.93f)
                    .widthIn(max = 410.dp)
                    .liquidGlassDialog(isDarkMode, SaReportDialogShape, accentTint = SaPresentGreen)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("sa_reports_dialog"),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = saColors.accentGreen,
                            modifier = Modifier.size(21.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reports (PDF / EXCEL)",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = saColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = bundle.title,
                                fontSize = 11.5.sp,
                                color = saColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sa_reports_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = saColors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Period selector pills
                val periodOptions = listOf("This Month", "Salary Cycle", "All Time", "Custom")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    periodOptions.forEachIndexed { idx, label ->
                        val selected = mode == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .clip(SaReportPillShape)
                                .background(
                                    if (selected) SaPresentGreen.copy(alpha = 0.20f) else saColors.insetBg
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) saColors.accentGreen else saColors.chipBorder,
                                    shape = SaReportPillShape
                                )
                                .clickable {
                                    mode = idx
                                    if (idx == 3) showCustomPicker = true
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("sa_report_period_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) saColors.accentGreen else saColors.textBody,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = "${bundle.periodLabel}: ${AppFormatters.formatDateDisplay(bundle.rangeStart)}  →  ${AppFormatters.formatDateDisplay(bundle.rangeEnd)}",
                    fontSize = 11.5.sp,
                    color = saColors.textSecondary
                )

                // Live Preview Summary Card
                val s = bundle.summary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(
                            isDarkMode = isDarkMode,
                            shape = SaReportCardShape,
                            accentTint = SaPresentGreen,
                            highlighted = true,
                            elevation = 5.dp
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "ATTENDANCE SUMMARY",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = saColors.textSecondary,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", s.attendancePercent),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = saColors.accentGreen
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${bundle.days.size} records",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = saColors.textPrimary
                            )
                            if (includeSalary) {
                                Text(
                                    text = String.format(Locale.US, "Net ₹%,.0f", s.netSalary),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = excelAccent
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = saColors.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReportMiniStat("P", s.present.toString(), SaPresentGreen, saColors)
                        ReportMiniStat("A", s.absent.toString(), SaAbsentRed, saColors)
                        ReportMiniStat("H", s.halfDays.toString(), SaHalfDayOrange, saColors)
                        ReportMiniStat("L", s.leaves.toString(), SaLeaveBlue, saColors)
                        ReportMiniStat("Hol", s.holidays.toString(), SaHolidayPurple, saColors)
                        ReportMiniStat("Off", s.weeklyOff.toString(), SaWeeklyOffRed, saColors)
                        ReportMiniStat(
                            "OT",
                            "${formatHoursCompact(s.otHours)}h",
                            if (isDarkMode) SaOtYellow else Color(0xFFB45309),
                            saColors
                        )
                    }
                }

                // Include options
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, SaReportInsetShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ReportToggleRow(
                        label = "Include Salary Summary",
                        checked = includeSalary,
                        saColors = saColors,
                        testTag = "sa_report_toggle_salary",
                        onCheckedChange = { includeSalary = it }
                    )
                    HorizontalDivider(color = saColors.divider)
                    ReportToggleRow(
                        label = "Include Notes & Timings",
                        checked = includeDetails,
                        saColors = saColors,
                        testTag = "sa_report_toggle_details",
                        onCheckedChange = { includeDetails = it }
                    )
                }

                if (!hasRecords) {
                    Text(
                        text = "No attendance records found in this period. Select another period or mark dates first.",
                        fontSize = 11.5.sp,
                        color = SaHalfDayOrange
                    )
                }

                val enabledAlpha = if (hasRecords && !isExporting) 1f else 0.45f

                // Primary: PDF Report (Print / Save as PDF)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .alpha(enabledAlpha)
                        .liquidGlassButton(isDarkMode, SaReportBtnShape, SaPresentGreen)
                        .clickable(enabled = hasRecords && !isExporting) { exportPdf() }
                        .testTag("sa_report_export_pdf_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = Color(0xFF042013),
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Export PDF (Print / Save)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF042013)
                        )
                    }
                }

                // Excel (.xls) Row: Share & Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(enabledAlpha),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportFormatActionButton(
                        icon = Icons.Default.TableChart,
                        label = "Share Excel (.xls)",
                        accentColor = excelAccent,
                        isDarkMode = isDarkMode,
                        saColors = saColors,
                        enabled = hasRecords && !isExporting,
                        testTag = "sa_report_share_excel_btn",
                        onClick = { shareExcel() },
                        modifier = Modifier.weight(1.3f)
                    )
                    ReportFormatActionButton(
                        icon = Icons.Default.Download,
                        label = "Save .xls",
                        accentColor = excelAccent,
                        isDarkMode = isDarkMode,
                        saColors = saColors,
                        enabled = hasRecords && !isExporting,
                        testTag = "sa_report_save_excel_btn",
                        onClick = { saveExcel() },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // CSV Row: Share & Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(enabledAlpha),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportFormatActionButton(
                        icon = Icons.Default.Share,
                        label = "Share CSV",
                        accentColor = saColors.textPrimary,
                        isDarkMode = isDarkMode,
                        saColors = saColors,
                        enabled = hasRecords && !isExporting,
                        testTag = "sa_report_share_csv_btn",
                        onClick = { shareCsv() },
                        modifier = Modifier.weight(1.3f)
                    )
                    ReportFormatActionButton(
                        icon = Icons.Default.Download,
                        label = "Save .csv",
                        accentColor = pdfAccent,
                        isDarkMode = isDarkMode,
                        saColors = saColors,
                        enabled = hasRecords && !isExporting,
                        testTag = "sa_report_save_csv_btn",
                        onClick = { saveCsv() },
                        modifier = Modifier.weight(0.9f)
                    )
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
private fun ReportMiniStat(
    label: String,
    value: String,
    accent: Color,
    saColors: SelfAttendanceThemeColors
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = saColors.textSecondary
        )
    }
}

@Composable
private fun ReportToggleRow(
    label: String,
    checked: Boolean,
    saColors: SelfAttendanceThemeColors,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = saColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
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
private fun ReportFormatActionButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    isDarkMode: Boolean,
    saColors: SelfAttendanceThemeColors,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = SaReportBtnShape,
                isSelected = false,
                accentColor = accentColor
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = saColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
