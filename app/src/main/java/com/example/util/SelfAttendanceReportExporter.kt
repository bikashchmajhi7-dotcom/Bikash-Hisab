package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.preferences.SalaryAdjustment
import com.example.data.preferences.SalaryRules
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceStatus
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

data class AttendanceReportSummary(
    val present: Int,
    val absent: Int,
    val halfDays: Int,
    val weeklyOff: Int,
    val leaves: Int,
    val holidays: Int,
    val otHours: Double,
    val otDays: Int,
    val effectiveAttended: Double,
    val workingDays: Int,
    val attendancePercent: Double,
    val totalDaysInPeriod: Int,
    val paidUnits: Double,
    val dailyRate: Double,
    val baseEarnings: Double,
    val otEarnings: Double,
    val bonusTotal: Double,
    val deductionTotal: Double,
    val netSalary: Double
)

data class AttendanceReportBundle(
    val title: String,
    val periodLabel: String,
    val rangeStart: String,
    val rangeEnd: String,
    val generatedAt: String,
    val days: List<SelfAttendanceDay>,
    val adjustments: List<SalaryAdjustment>,
    val rules: SalaryRules,
    val summary: AttendanceReportSummary
)

object SelfAttendanceReportExporter {

    private val isoFmtTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val weekdayFmtTl = ThreadLocal.withInitial { SimpleDateFormat("EEE", Locale.US) }
    private val moneyFmtTl = ThreadLocal.withInitial { DecimalFormat("#,##0.##") }

    fun buildBundle(
        title: String,
        periodLabel: String,
        rangeStart: String,
        rangeEnd: String,
        allDays: Map<String, SelfAttendanceDay>,
        rules: SalaryRules,
        allAdjustments: List<SalaryAdjustment>
    ): AttendanceReportBundle {
        val safeStart = if (rangeStart <= rangeEnd) rangeStart else rangeEnd
        val safeEnd = if (rangeStart <= rangeEnd) rangeEnd else rangeStart

        val periodDays = allDays.values
            .filter { it.date in safeStart..safeEnd }
            .sortedBy { it.date }

        val periodAdjustments = allAdjustments
            .filter { it.date in safeStart..safeEnd }
            .sortedBy { it.date }

        val spanDays = computeSpanDays(safeStart, safeEnd)

        var present = 0
        var absent = 0
        var halfDays = 0
        var weeklyOff = 0
        var leaves = 0
        var holidays = 0
        var otHours = 0.0
        var otDays = 0

        for (day in periodDays) {
            when (day.status) {
                SelfAttendanceStatus.PRESENT -> present++
                SelfAttendanceStatus.ABSENT -> absent++
                SelfAttendanceStatus.HALF_DAY -> halfDays++
                SelfAttendanceStatus.WEEKLY_OFF -> weeklyOff++
                SelfAttendanceStatus.LEAVE -> leaves++
                SelfAttendanceStatus.HOLIDAY -> holidays++
            }
            if (day.otHours > 0.0) {
                otHours += day.otHours
                otDays++
            }
        }

        val effectiveAttended = present + (halfDays * 0.5)
        val workingDays = present + absent + halfDays
        val percentage = if (workingDays > 0) {
            (effectiveAttended / workingDays.toDouble()) * 100.0
        } else {
            0.0
        }

        val dailyRate = if (rules.payType == "DAILY") {
            rules.basePay
        } else {
            if (spanDays > 0) rules.basePay / spanDays.toDouble() else 0.0
        }

        val paidUnits = present.toDouble() +
            halfDays * (rules.halfDayPercent / 100.0) +
            (if (rules.paidLeave) leaves.toDouble() else 0.0) +
            (if (rules.paidWeeklyOff) weeklyOff.toDouble() else 0.0) +
            (if (rules.paidHoliday) holidays.toDouble() else 0.0)

        val baseEarnings = paidUnits * dailyRate
        val otEarnings = otHours * rules.otHourlyRate
        val bonusTotal = periodAdjustments.filter { it.type == "BONUS" }.sumOf { it.amount }
        val deductionTotal = periodAdjustments.filter { it.type != "BONUS" }.sumOf { it.amount }
        val netSalary = (baseEarnings + otEarnings + bonusTotal - deductionTotal).coerceAtLeast(0.0)

        val summary = AttendanceReportSummary(
            present = present,
            absent = absent,
            halfDays = halfDays,
            weeklyOff = weeklyOff,
            leaves = leaves,
            holidays = holidays,
            otHours = otHours,
            otDays = otDays,
            effectiveAttended = effectiveAttended,
            workingDays = workingDays,
            attendancePercent = percentage,
            totalDaysInPeriod = spanDays,
            paidUnits = paidUnits,
            dailyRate = dailyRate,
            baseEarnings = baseEarnings,
            otEarnings = otEarnings,
            bonusTotal = bonusTotal,
            deductionTotal = deductionTotal,
            netSalary = netSalary
        )

        return AttendanceReportBundle(
            title = title.trim().ifBlank { "Self Attendance" },
            periodLabel = periodLabel,
            rangeStart = safeStart,
            rangeEnd = safeEnd,
            generatedAt = AppFormatters.formatDateTimeMillis(System.currentTimeMillis()),
            days = periodDays,
            adjustments = periodAdjustments,
            rules = rules,
            summary = summary
        )
    }

    fun buildSafeFileName(bundle: AttendanceReportBundle, extension: String): String {
        val cleanTitle = bundle.title
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "Attendance" }
        val cleanPeriod = bundle.periodLabel
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "${bundle.rangeStart}_to_${bundle.rangeEnd}" }
        return "${cleanTitle}_${cleanPeriod}_Report.$extension"
    }

    fun buildHtmlForPdf(
        bundle: AttendanceReportBundle,
        includeSalary: Boolean,
        includeDetails: Boolean
    ): String {
        val s = bundle.summary
        val safeTitle = AppFormatters.escapeHtml(bundle.title)
        val safePeriod = AppFormatters.escapeHtml(bundle.periodLabel)
        val safeRange = "${AppFormatters.formatDateDisplay(bundle.rangeStart)} – ${AppFormatters.formatDateDisplay(bundle.rangeEnd)}"
        val safeGenerated = AppFormatters.escapeHtml(bundle.generatedAt)
        val money = moneyFmtTl.get()!!

        val sb = StringBuilder(bundle.days.size * 260 + 3600)
        sb.append(
            """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <title>$safeTitle - Attendance Report</title>
                <style>
                    @page { size: A4; margin: 14mm 12mm; }
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif; color: #0f172a; margin: 0; padding: 0; font-size: 11px; }
                    .header { background: linear-gradient(135deg, #064e3b, #059669); color: #ffffff; padding: 16px 20px; border-radius: 10px; margin-bottom: 14px; }
                    .header .eyebrow { font-size: 9px; letter-spacing: 1px; text-transform: uppercase; opacity: 0.88; font-weight: 700; }
                    .header h1 { margin: 4px 0 3px 0; font-size: 20px; font-weight: 800; }
                    .header .meta { font-size: 11px; opacity: 0.92; }
                    .kpi-grid { width: 100%; border-collapse: separate; border-spacing: 6px; margin: 0 -6px 12px -6px; }
                    .kpi-card { background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 8px; padding: 8px 10px; text-align: center; vertical-align: middle; }
                    .kpi-label { font-size: 9px; color: #475569; text-transform: uppercase; font-weight: 700; letter-spacing: 0.4px; }
                    .kpi-val { font-size: 16px; font-weight: 800; margin-top: 2px; color: #0f172a; }
                    .val-green { color: #059669; }
                    .val-red { color: #dc2626; }
                    .val-orange { color: #d97706; }
                    .val-blue { color: #2563eb; }
                    .val-purple { color: #7c3aed; }
                    .val-amber { color: #b45309; }
                    .section-title { font-size: 12px; font-weight: 800; color: #0f172a; margin: 14px 0 6px 0; padding-bottom: 3px; border-bottom: 2px solid #059669; }
                    table.data { width: 100%; border-collapse: collapse; font-size: 10.5px; }
                    table.data th { background: #f1f5f9; color: #334155; font-weight: 700; text-align: left; padding: 7px 7px; border: 1px solid #cbd5e1; font-size: 9.5px; text-transform: uppercase; }
                    table.data td { padding: 6px 7px; border: 1px solid #e2e8f0; vertical-align: top; }
                    table.data tr:nth-child(even) td { background: #f8fafc; }
                    .badge { display: inline-block; padding: 2px 7px; border-radius: 99px; font-size: 9.5px; font-weight: 700; color: #fff; }
                    .b-P { background: #059669; }
                    .b-A { background: #dc2626; }
                    .b-H { background: #d97706; }
                    .b-W { background: #64748b; }
                    .b-L { background: #2563eb; }
                    .b-O { background: #7c3aed; }
                    .num { text-align: right; font-variant-numeric: tabular-nums; }
                    .salary-box { background: #ecfdf5; border: 1px solid #6ee7b7; border-radius: 8px; padding: 10px 14px; margin-bottom: 10px; }
                    .salary-net { font-size: 18px; font-weight: 800; color: #047857; }
                    .footer { margin-top: 16px; text-align: center; font-size: 9px; color: #64748b; border-top: 1px solid #e2e8f0; padding-top: 8px; }
                    tr { page-break-inside: avoid; }
                </style>
            </head>
            <body>
                <div class="header">
                    <div class="eyebrow">Self Attendance Report • Bikash Hisab</div>
                    <h1>$safeTitle</h1>
                    <div class="meta">$safePeriod ($safeRange) &nbsp;•&nbsp; Generated: $safeGenerated</div>
                </div>

                <table class="kpi-grid">
                    <tr>
                        <td class="kpi-card">
                            <div class="kpi-label">Attendance</div>
                            <div class="kpi-val val-green">${String.format(Locale.US, "%.1f%%", s.attendancePercent)}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">Present</div>
                            <div class="kpi-val val-green">${s.present}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">Absent</div>
                            <div class="kpi-val val-red">${s.absent}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">Half Day</div>
                            <div class="kpi-val val-orange">${s.halfDays}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">Leave</div>
                            <div class="kpi-val val-blue">${s.leaves}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">Holiday / Off</div>
                            <div class="kpi-val val-purple">${s.holidays} / ${s.weeklyOff}</div>
                        </td>
                        <td class="kpi-card">
                            <div class="kpi-label">OT Hours</div>
                            <div class="kpi-val val-amber">${formatHours(s.otHours)}h</div>
                        </td>
                    </tr>
                </table>
            """.trimIndent()
        )

        if (includeSalary) {
            sb.append(
                """
                <div class="section-title">Salary Summary (${if (bundle.rules.payType == "DAILY") "Daily Wage" else "Monthly Salary"})</div>
                <table class="data">
                    <tbody>
                        <tr>
                            <td><strong>Paid Units</strong></td>
                            <td class="num">${String.format(Locale.US, "%.1f", s.paidUnits)} days × ₹${money.format(s.dailyRate)}/day</td>
                            <td><strong>Base Earnings</strong></td>
                            <td class="num"><strong>₹${money.format(s.baseEarnings)}</strong></td>
                        </tr>
                        <tr>
                            <td><strong>Overtime</strong></td>
                            <td class="num">${formatHours(s.otHours)} hrs × ₹${money.format(bundle.rules.otHourlyRate)}/hr</td>
                            <td><strong>OT Earnings</strong></td>
                            <td class="num val-amber"><strong>+₹${money.format(s.otEarnings)}</strong></td>
                        </tr>
                        <tr>
                            <td><strong>Bonuses</strong></td>
                            <td class="num val-green">+₹${money.format(s.bonusTotal)}</td>
                            <td><strong>Advances & Deductions</strong></td>
                            <td class="num val-red">-₹${money.format(s.deductionTotal)}</td>
                        </tr>
                        <tr>
                            <td colspan="3" style="background:#ecfdf5;color:#064e3b;"><strong>ESTIMATED NET SALARY</strong></td>
                            <td class="num" style="background:#ecfdf5;color:#047857;font-size:13px;"><strong>₹${money.format(s.netSalary)}</strong></td>
                        </tr>
                    </tbody>
                </table>
                """.trimIndent()
            )
            if (bundle.adjustments.isNotEmpty()) {
                sb.append(
                    """
                    <div class="section-title">Advances, Deductions & Bonuses</div>
                    <table class="data">
                        <thead>
                            <tr>
                                <th>Date</th>
                                <th>Type</th>
                                <th>Note</th>
                                <th style="text-align:right;">Amount</th>
                            </tr>
                        </thead>
                        <tbody>
                    """.trimIndent()
                )
                for (adj in bundle.adjustments) {
                    val isBonus = adj.type == "BONUS"
                    sb.append(
                        """
                        <tr>
                            <td>${AppFormatters.escapeHtml(AppFormatters.formatDateDisplay(adj.date))}</td>
                            <td>${AppFormatters.escapeHtml(adj.type)}</td>
                            <td>${AppFormatters.escapeHtml(adj.note.ifBlank { "-" })}</td>
                            <td class="num ${if (isBonus) "val-green" else "val-red"}"><strong>${if (isBonus) "+" else "-"}₹${money.format(adj.amount)}</strong></td>
                        </tr>
                        """.trimIndent()
                    )
                }
                sb.append("</tbody></table>")
            }
        }

        sb.append(
            """
            <div class="section-title">Daily Attendance Log (${bundle.days.size} records)</div>
            <table class="data">
                <thead>
                    <tr>
                        <th style="width:15%;">Date</th>
                        <th style="width:8%;">Day</th>
                        <th style="width:13%;">Status</th>
                        <th style="width:9%;">Shift</th>
                        <th style="width:8%;text-align:right;">OT (h)</th>
            """.trimIndent()
        )
        if (includeDetails) {
            sb.append(
                """
                        <th style="width:15%;">In / Out</th>
                        <th style="width:12%;">Mode / Leave</th>
                        <th>Note</th>
                """.trimIndent()
            )
        }
        sb.append("</tr></thead><tbody>")

        if (bundle.days.isEmpty()) {
            val cols = if (includeDetails) 8 else 5
            sb.append("<tr><td colspan=\"$cols\" style=\"text-align:center;color:#64748b;padding:14px;\">No attendance records for this period.</td></tr>")
        } else {
            for (day in bundle.days) {
                val displayDate = AppFormatters.escapeHtml(AppFormatters.formatDateDisplay(day.date))
                val weekday = AppFormatters.escapeHtml(weekdayShort(day.date))
                val statusCode = day.status.code
                val statusLabel = AppFormatters.escapeHtml(day.status.label)
                val shift = AppFormatters.escapeHtml(day.shift.ifBlank { "-" })
                val otStr = if (day.otHours > 0.0) formatHours(day.otHours) else "-"

                sb.append(
                    """
                    <tr>
                        <td><strong>$displayDate</strong></td>
                        <td>$weekday</td>
                        <td><span class="badge b-$statusCode">$statusLabel</span></td>
                        <td>$shift</td>
                        <td class="num">$otStr</td>
                    """.trimIndent()
                )
                if (includeDetails) {
                    val timing = when {
                        day.inTime.isNotBlank() && day.outTime.isNotBlank() -> "${day.inTime} - ${day.outTime}"
                        day.inTime.isNotBlank() -> "In: ${day.inTime}"
                        day.outTime.isNotBlank() -> "Out: ${day.outTime}"
                        else -> "-"
                    }
                    val modeLeave = buildList {
                        if (day.workMode.isNotBlank()) add(day.workMode)
                        if (day.leaveType.isNotBlank()) add(day.leaveType)
                    }.joinToString(" / ").ifBlank { "-" }
                    sb.append(
                        """
                        <td>${AppFormatters.escapeHtml(timing)}</td>
                        <td>${AppFormatters.escapeHtml(modeLeave)}</td>
                        <td>${AppFormatters.escapeHtml(day.note.ifBlank { "-" })}</td>
                        """.trimIndent()
                    )
                }
                sb.append("</tr>")
            }
        }

        sb.append(
            """
                </tbody>
            </table>
            <div class="footer">Generated by Bikash Hisab • Self Attendance Reports</div>
            </body>
            </html>
            """.trimIndent()
        )
        return sb.toString()
    }

    /**
     * Generates a genuine multi-sheet Excel SpreadsheetML (.xls) workbook compatible with
     * Microsoft Excel, Google Sheets, WPS Office, and LibreOffice.
     */
    fun buildExcelXml(
        bundle: AttendanceReportBundle,
        includeSalary: Boolean,
        includeDetails: Boolean
    ): String {
        val s = bundle.summary
        val sb = StringBuilder(bundle.days.size * 340 + 4800)

        sb.append(
            """<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:o="urn:schemas-microsoft-com:office:office"
 xmlns:x="urn:schemas-microsoft-com:office:excel"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Styles>
  <Style ss:ID="Default" ss:Name="Normal">
   <Font ss:FontName="Calibri" ss:Size="11" ss:Color="#0F172A"/>
  </Style>
  <Style ss:ID="Title">
   <Font ss:FontName="Calibri" ss:Size="15" ss:Bold="1" ss:Color="#FFFFFF"/>
   <Interior ss:Color="#059669" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="SubTitle">
   <Font ss:FontName="Calibri" ss:Size="10" ss:Color="#E2E8F0"/>
   <Interior ss:Color="#064E3B" ss:Pattern="Solid"/>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="Section">
   <Font ss:FontName="Calibri" ss:Size="11" ss:Bold="1" ss:Color="#064E3B"/>
   <Interior ss:Color="#D1FAE5" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="Header">
   <Font ss:FontName="Calibri" ss:Size="10" ss:Bold="1" ss:Color="#0F172A"/>
   <Interior ss:Color="#E2E8F0" ss:Pattern="Solid"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/>
   </Borders>
   <Alignment ss:Vertical="Center"/>
  </Style>
  <Style ss:ID="HeaderNum">
   <Font ss:FontName="Calibri" ss:Size="10" ss:Bold="1" ss:Color="#0F172A"/>
   <Interior ss:Color="#E2E8F0" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right" ss:Vertical="Center"/>
   <Borders>
    <Border ss:Position="Bottom" ss:LineStyle="Continuous" ss:Weight="1" ss:Color="#94A3B8"/>
   </Borders>
  </Style>
  <Style ss:ID="Num">
   <Alignment ss:Horizontal="Right"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="Int">
   <Alignment ss:Horizontal="Right"/>
   <NumberFormat ss:Format="#,##0"/>
  </Style>
  <Style ss:ID="BoldLabel">
   <Font ss:FontName="Calibri" ss:Size="11" ss:Bold="1" ss:Color="#0F172A"/>
  </Style>
  <Style ss:ID="NetRow">
   <Font ss:FontName="Calibri" ss:Size="12" ss:Bold="1" ss:Color="#047857"/>
   <Interior ss:Color="#ECFDF5" ss:Pattern="Solid"/>
  </Style>
  <Style ss:ID="NetNum">
   <Font ss:FontName="Calibri" ss:Size="12" ss:Bold="1" ss:Color="#047857"/>
   <Interior ss:Color="#ECFDF5" ss:Pattern="Solid"/>
   <Alignment ss:Horizontal="Right"/>
   <NumberFormat ss:Format="#,##0.00"/>
  </Style>
  <Style ss:ID="StP"><Font ss:Bold="1" ss:Color="#047857"/><Interior ss:Color="#D1FAE5" ss:Pattern="Solid"/></Style>
  <Style ss:ID="StA"><Font ss:Bold="1" ss:Color="#B91C1C"/><Interior ss:Color="#FEE2E2" ss:Pattern="Solid"/></Style>
  <Style ss:ID="StH"><Font ss:Bold="1" ss:Color="#B45309"/><Interior ss:Color="#FEF3C7" ss:Pattern="Solid"/></Style>
  <Style ss:ID="StL"><Font ss:Bold="1" ss:Color="#1D4ED8"/><Interior ss:Color="#DBEAFE" ss:Pattern="Solid"/></Style>
  <Style ss:ID="StO"><Font ss:Bold="1" ss:Color="#6D28D9"/><Interior ss:Color="#EDE9FE" ss:Pattern="Solid"/></Style>
  <Style ss:ID="StW"><Font ss:Bold="1" ss:Color="#475569"/><Interior ss:Color="#F1F5F9" ss:Pattern="Solid"/></Style>
 </Styles>
 <Worksheet ss:Name="Summary">
  <Table>
   <Column ss:Width="190"/>
   <Column ss:Width="150"/>
   <Row ss:Height="26">
    <Cell ss:MergeAcross="1" ss:StyleID="Title"><Data ss:Type="String">${escapeXml("${bundle.title} - Attendance Summary")}</Data></Cell>
   </Row>
   <Row ss:Height="20">
    <Cell ss:MergeAcross="1" ss:StyleID="SubTitle"><Data ss:Type="String">${escapeXml("${bundle.periodLabel} (${AppFormatters.formatDateDisplay(bundle.rangeStart)} to ${AppFormatters.formatDateDisplay(bundle.rangeEnd)})")}</Data></Cell>
   </Row>
   <Row><Cell><Data ss:Type="String">Generated At</Data></Cell><Cell><Data ss:Type="String">${escapeXml(bundle.generatedAt)}</Data></Cell></Row>
   <Row/>
   <Row><Cell ss:MergeAcross="1" ss:StyleID="Section"><Data ss:Type="String">Attendance Metrics</Data></Cell></Row>
   <Row><Cell ss:StyleID="Header"><Data ss:Type="String">Metric</Data></Cell><Cell ss:StyleID="HeaderNum"><Data ss:Type="String">Value</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Attendance %</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.attendancePercent)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Working Days (P + A + H)</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.workingDays}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Effective Attended Days</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.effectiveAttended)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Present</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.present}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Absent</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.absent}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Half Day</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.halfDays}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Leave</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.leaves}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Holiday</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.holidays}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Weekly Off</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.weeklyOff}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Total OT Hours</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.otHours)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">OT Days</Data></Cell><Cell ss:StyleID="Int"><Data ss:Type="Number">${s.otDays}</Data></Cell></Row>
"""
        )

        if (includeSalary) {
            sb.append(
                """   <Row/>
   <Row><Cell ss:MergeAcross="1" ss:StyleID="Section"><Data ss:Type="String">Salary Calculation (${escapeXml(bundle.rules.payType)})</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Paid Units (days)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.paidUnits)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Daily Rate (INR)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.dailyRate)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Base Earnings (INR)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.baseEarnings)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">OT Rate (INR/hr)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", bundle.rules.otHourlyRate)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">OT Earnings (INR)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.otEarnings)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Bonuses (INR)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.bonusTotal)}</Data></Cell></Row>
   <Row><Cell><Data ss:Type="String">Advances &amp; Deductions (INR)</Data></Cell><Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.deductionTotal)}</Data></Cell></Row>
   <Row ss:Height="22"><Cell ss:StyleID="NetRow"><Data ss:Type="String">Estimated Net Salary (INR)</Data></Cell><Cell ss:StyleID="NetNum"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", s.netSalary)}</Data></Cell></Row>
"""
            )
        }

        sb.append(
            """  </Table>
 </Worksheet>
 <Worksheet ss:Name="Attendance Log">
  <Table>
   <Column ss:Width="85"/>
   <Column ss:Width="52"/>
   <Column ss:Width="88"/>
   <Column ss:Width="65"/>
   <Column ss:Width="65"/>
"""
        )
        if (includeDetails) {
            sb.append(
                """   <Column ss:Width="72"/>
   <Column ss:Width="72"/>
   <Column ss:Width="105"/>
   <Column ss:Width="95"/>
   <Column ss:Width="200"/>
"""
            )
        }

        val lastColIdx = if (includeDetails) 9 else 4
        sb.append(
            """   <Row ss:Height="24">
    <Cell ss:MergeAcross="$lastColIdx" ss:StyleID="Title"><Data ss:Type="String">${escapeXml("${bundle.title} - Daily Attendance Log")}</Data></Cell>
   </Row>
   <Row ss:Height="20">
    <Cell ss:StyleID="Header"><Data ss:Type="String">Date</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Day</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Status</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Shift</Data></Cell>
    <Cell ss:StyleID="HeaderNum"><Data ss:Type="String">OT Hours</Data></Cell>
"""
        )
        if (includeDetails) {
            sb.append(
                """    <Cell ss:StyleID="Header"><Data ss:Type="String">In Time</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Out Time</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Work Mode</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Leave Type</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Note</Data></Cell>
"""
            )
        }
        sb.append("   </Row>\n")

        for (day in bundle.days) {
            val stStyle = "St${day.status.code}"
            sb.append(
                """   <Row>
    <Cell><Data ss:Type="String">${escapeXml(AppFormatters.formatDateDisplay(day.date))}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(weekdayShort(day.date))}</Data></Cell>
    <Cell ss:StyleID="$stStyle"><Data ss:Type="String">${escapeXml(day.status.label)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(day.shift)}</Data></Cell>
    <Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", day.otHours)}</Data></Cell>
"""
            )
            if (includeDetails) {
                sb.append(
                    """    <Cell><Data ss:Type="String">${escapeXml(day.inTime)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(day.outTime)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(day.workMode)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(day.leaveType)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(day.note)}</Data></Cell>
"""
                )
            }
            sb.append("   </Row>\n")
        }

        sb.append(
            """  </Table>
 </Worksheet>
"""
        )

        if (includeSalary && bundle.adjustments.isNotEmpty()) {
            sb.append(
                """ <Worksheet ss:Name="Advances &amp; Bonuses">
  <Table>
   <Column ss:Width="90"/>
   <Column ss:Width="95"/>
   <Column ss:Width="105"/>
   <Column ss:Width="220"/>
   <Row ss:Height="20">
    <Cell ss:StyleID="Header"><Data ss:Type="String">Date</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Type</Data></Cell>
    <Cell ss:StyleID="HeaderNum"><Data ss:Type="String">Amount (INR)</Data></Cell>
    <Cell ss:StyleID="Header"><Data ss:Type="String">Note</Data></Cell>
   </Row>
"""
            )
            for (adj in bundle.adjustments) {
                sb.append(
                    """   <Row>
    <Cell><Data ss:Type="String">${escapeXml(AppFormatters.formatDateDisplay(adj.date))}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(adj.type)}</Data></Cell>
    <Cell ss:StyleID="Num"><Data ss:Type="Number">${String.format(Locale.US, "%.2f", adj.amount)}</Data></Cell>
    <Cell><Data ss:Type="String">${escapeXml(adj.note)}</Data></Cell>
   </Row>
"""
                )
            }
            sb.append("  </Table>\n </Worksheet>\n")
        }

        sb.append("</Workbook>")
        return sb.toString()
    }

    fun buildCsv(
        bundle: AttendanceReportBundle,
        includeSalary: Boolean,
        includeDetails: Boolean
    ): String {
        val s = bundle.summary
        val sb = StringBuilder(bundle.days.size * 110 + 512)
        sb.append("\uFEFF") // UTF-8 BOM for proper Excel rendering
        sb.append("\"${AppFormatters.escapeCsv(bundle.title)} - Self Attendance Report\",\"${AppFormatters.escapeCsv(bundle.periodLabel)}\",\"${AppFormatters.formatDateDisplay(bundle.rangeStart)} to ${AppFormatters.formatDateDisplay(bundle.rangeEnd)}\"\n")
        sb.append("Generated At,\"${AppFormatters.escapeCsv(bundle.generatedAt)}\"\n\n")
        sb.append("Date,Day,Status,Shift,OT Hours")
        if (includeDetails) sb.append(",In Time,Out Time,Work Mode,Leave Type,Note")
        sb.append("\n")

        for (day in bundle.days) {
            sb.append("\"${AppFormatters.formatDateDisplay(day.date)}\",\"${weekdayShort(day.date)}\",\"${AppFormatters.escapeCsv(day.status.label)}\",\"${AppFormatters.escapeCsv(day.shift)}\",${String.format(Locale.US, "%.2f", day.otHours)}")
            if (includeDetails) {
                sb.append(",\"${AppFormatters.escapeCsv(day.inTime)}\",\"${AppFormatters.escapeCsv(day.outTime)}\",\"${AppFormatters.escapeCsv(day.workMode)}\",\"${AppFormatters.escapeCsv(day.leaveType)}\",\"${AppFormatters.escapeCsv(day.note)}\"")
            }
            sb.append("\n")
        }

        sb.append("\nSUMMARY\n")
        sb.append("Attendance %,${String.format(Locale.US, "%.2f", s.attendancePercent)}\n")
        sb.append("Present,${s.present}\n")
        sb.append("Absent,${s.absent}\n")
        sb.append("Half Day,${s.halfDays}\n")
        sb.append("Leave,${s.leaves}\n")
        sb.append("Holiday,${s.holidays}\n")
        sb.append("Weekly Off,${s.weeklyOff}\n")
        sb.append("Total OT Hours,${String.format(Locale.US, "%.2f", s.otHours)}\n")
        if (includeSalary) {
            sb.append("\nSALARY SUMMARY (${bundle.rules.payType})\n")
            sb.append("Paid Units,${String.format(Locale.US, "%.2f", s.paidUnits)}\n")
            sb.append("Daily Rate (INR),${String.format(Locale.US, "%.2f", s.dailyRate)}\n")
            sb.append("Base Earnings (INR),${String.format(Locale.US, "%.2f", s.baseEarnings)}\n")
            sb.append("OT Earnings (INR),${String.format(Locale.US, "%.2f", s.otEarnings)}\n")
            sb.append("Bonuses (INR),${String.format(Locale.US, "%.2f", s.bonusTotal)}\n")
            sb.append("Advances & Deductions (INR),${String.format(Locale.US, "%.2f", s.deductionTotal)}\n")
            sb.append("Estimated Net Salary (INR),${String.format(Locale.US, "%.2f", s.netSalary)}\n")
        }
        return sb.toString()
    }

    fun writeAndCreateShareIntent(
        context: Context,
        fileName: String,
        content: String,
        mimeType: String,
        subject: String,
        chooserTitle: String
    ): Intent {
        val reportsDir = File(context.cacheDir, "reports").apply {
            if (!exists()) mkdirs()
        }
        cleanOldReports(reportsDir)
        val outFile = File(reportsDir, fileName)
        outFile.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    private fun cleanOldReports(dir: File) {
        val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        dir.listFiles()?.forEach { f ->
            if (f.isFile && f.lastModified() < cutoff) {
                runCatching { f.delete() }
            }
        }
    }

    private fun computeSpanDays(startIso: String, endIso: String): Int {
        return try {
            val fmt = isoFmtTl.get()!!
            val sDate = fmt.parse(startIso)
            val eDate = fmt.parse(endIso)
            if (sDate != null && eDate != null) {
                (abs(eDate.time - sDate.time) / 86_400_000L).toInt() + 1
            } else 30
        } catch (_: Exception) {
            30
        }
    }

    private fun weekdayShort(isoDate: String): String {
        return try {
            val parsed = isoFmtTl.get()!!.parse(isoDate)
            if (parsed != null) weekdayFmtTl.get()!!.format(parsed) else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun formatHours(hours: Double): String {
        return if (hours == hours.toLong().toDouble()) {
            hours.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", hours)
        }
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
            .replace("\r\n", " ")
            .replace("\n", " ")
            .replace("\r", " ")
    }
}
