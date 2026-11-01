package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AttendanceEntity
import com.example.data.local.SalarySettingsEntity
import com.example.ui.viewmodel.MonthAttendanceStats
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun ReportsScreen(
    selectedYear: Int,
    selectedMonth: Int,
    monthStats: MonthAttendanceStats,
    monthRecords: List<AttendanceEntity>,
    salarySettings: SalarySettingsEntity?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenSalarySettings: () -> Unit,
    isDarkMode: Boolean
) {
    val context = LocalContext.current
    val cardBg = if (isDarkMode) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    val monthNames = DateFormatSymbols(Locale.getDefault()).months
    val monthTitle = "${monthNames[selectedMonth]} $selectedYear"

    val currSymbol = salarySettings?.currencySymbol ?: "₹"
    val baseSalary = salarySettings?.monthlySalary ?: 48000.0
    val otRate = salarySettings?.overtimeHourlyRate ?: 350.0
    val otHours = monthStats.totalOvertimeMinutes / 60.0
    val otBonus = otHours * otRate
    val deductionRate = salarySettings?.unpaidDeductionRate ?: 1920.0
    val unpaidDeductions = (monthStats.leavesCount - monthStats.presentDaysCount.coerceAtMost(monthStats.leavesCount)).coerceAtLeast(0f) * deductionRate

    fun copyToClipboard(label: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, content)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Month Selector Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous Month",
                        tint = textColor
                    )
                }

                Text(
                    text = monthTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Month",
                        tint = textColor
                    )
                }
            }
        }

        // Attendance Percentage Performance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Attendance Rate",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Calculated on eligible working days",
                            fontSize = 12.sp,
                            color = subTextColor
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${String.format(Locale.getDefault(), "%.1f", monthStats.attendancePercentage)}%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LinearProgressIndicator(
                    progress = { monthStats.attendancePercentage / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = Color(0xFF10B981),
                    trackColor = if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Breakdown list
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    ReportStatItem("Eligible Days", "${monthStats.workingDaysCount}", textColor, subTextColor)
                    ReportStatItem("Present", "${monthStats.presentDaysCount}", Color(0xFF10B981), subTextColor)
                    ReportStatItem("Absent", "${monthStats.absentDaysCount}", Color(0xFFEF4444), subTextColor)
                    ReportStatItem("Leaves", "${monthStats.leavesCount.toInt()}", Color(0xFF3B82F6), subTextColor)
                    ReportStatItem("Holidays", "${monthStats.holidaysCount}", Color(0xFF8B5CF6), subTextColor)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Formula: (Eligible Present Days / Working Days) × 100",
                        fontSize = 11.sp,
                        color = subTextColor
                    )
                }
            }
        }

        // Salary & Earnings Calculator Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Estimated Salary & Pay",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Attendance & overtime computed",
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }
                    }

                    Text(
                        text = "Edit Rates",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4F46E5),
                        modifier = Modifier.clickable { onOpenSalarySettings() }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SalaryLineItem("Base Monthly Salary", "$currSymbol${String.format(Locale.getDefault(), "%,.0f", baseSalary)}", textColor)
                    SalaryLineItem("Overtime Pay (${String.format(Locale.getDefault(), "%.1f", otHours)}h @ $currSymbol${otRate.toInt()}/h)", "+$currSymbol${String.format(Locale.getDefault(), "%,.0f", otBonus)}", Color(0xFF10B981))
                    if (unpaidDeductions > 0) {
                        SalaryLineItem("Unpaid Leave Deductions", "-$currSymbol${String.format(Locale.getDefault(), "%,.0f", unpaidDeductions)}", Color(0xFFEF4444))
                    }
                    HorizontalDivider(color = if (isDarkMode) Color(0xFF334155) else Color(0xFFCBD5E1), thickness = 1.dp)
                    SalaryLineItem("Net Estimated Earnings", "$currSymbol${String.format(Locale.getDefault(), "%,.0f", monthStats.estimatedEarnings)}", Color(0xFF4F46E5), isBold = true)
                }
            }
        }

        // Overtime & Punctuality Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Punctuality & Overtime Analytics",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                            .padding(12.dp)
                    ) {
                        Text("Late Arrivals", fontSize = 11.sp, color = subTextColor)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${monthStats.lateCount} Days",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (monthStats.lateCount > 0) Color(0xFFF59E0B) else Color(0xFF10B981)
                        )
                        Text("${monthStats.totalLateMinutes} mins delayed", fontSize = 10.sp, color = subTextColor)
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                            .padding(12.dp)
                    ) {
                        Text("Total Overtime", fontSize = 11.sp, color = subTextColor)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${String.format(Locale.getDefault(), "%.1f", otHours)} Hours",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF06B6D4)
                        )
                        Text("${monthStats.totalOvertimeMinutes} mins logged", fontSize = 10.sp, color = subTextColor)
                    }
                }
            }
        }

        // Export and Backup Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = cardBg)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Data Export & Sharing",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val summary = """
                                Attendance Planner Report - $monthTitle
                                ---------------------------------------
                                Attendance Rate: ${String.format(Locale.getDefault(), "%.1f", monthStats.attendancePercentage)}%
                                Working Days: ${monthStats.workingDaysCount}
                                Present Days: ${monthStats.presentDaysCount}
                                Absent Days: ${monthStats.absentDaysCount}
                                Leaves Taken: ${monthStats.leavesCount}
                                Overtime: ${String.format(Locale.getDefault(), "%.1f", otHours)} hrs
                                Late Minutes: ${monthStats.totalLateMinutes} mins
                                Estimated Salary: $currSymbol${String.format(Locale.getDefault(), "%,.0f", monthStats.estimatedEarnings)}
                            """.trimIndent()
                            copyToClipboard("Monthly Summary", summary)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Summary", fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            val csvBuilder = StringBuilder("Date,Status,CheckIn,CheckOut,LateMin,OvertimeMin,Note\n")
                            monthRecords.forEach { r ->
                                csvBuilder.append("${r.date},${r.status.name},${r.checkInTime ?: ""},${r.checkOutTime ?: ""},${r.lateMinutes},${r.overtimeMinutes},\"${r.note}\"\n")
                            }
                            copyToClipboard("CSV Attendance Export", csvBuilder.toString())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export CSV", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun ReportStatItem(title: String, value: String, valueColor: Color, labelColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = valueColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(title, fontSize = 10.sp, color = labelColor)
    }
}

@Composable
fun SalaryLineItem(title: String, amount: String, color: Color, isBold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = if (isBold) 14.sp else 12.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = if (isBold) color else Color.Unspecified
        )
        Text(
            text = amount,
            fontSize = if (isBold) 15.sp else 13.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = color
        )
    }
}
