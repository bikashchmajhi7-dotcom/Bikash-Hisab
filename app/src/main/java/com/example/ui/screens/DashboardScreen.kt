package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AttendanceEntity
import com.example.data.model.AttendanceStatus
import com.example.ui.viewmodel.MonthAttendanceStats
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DashboardScreen(
    todayDate: String,
    todayRecord: AttendanceEntity?,
    monthStats: MonthAttendanceStats,
    recentRecords: List<AttendanceEntity>,
    onQuickMark: (AttendanceStatus) -> Unit,
    onCheckIn: () -> Unit,
    onCheckOut: () -> Unit,
    onSelectDate: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenApplyLeave: () -> Unit,
    isDarkMode: Boolean
) {
    val cardBg = if (isDarkMode) Color(0xFF1E293B) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val subTextColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 1. TODAY'S ATTENDANCE STATUS CARD
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Status",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = subTextColor
                            )
                            Text(
                                text = todayDate,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }

                        val status = todayRecord?.status
                        val statusColor = status?.composeColor ?: Color(0xFF94A3B8)
                        val statusText = status?.displayName ?: "Not Marked"

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = statusColor.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, statusColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Punch In / Punch Out Timestamps
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Punch In", fontSize = 11.sp, color = subTextColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = todayRecord?.checkInTime ?: "--:--",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (todayRecord?.checkInTime != null) Color(0xFF10B981) else subTextColor
                            )
                        }

                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(1.dp)
                                .background(if (isDarkMode) Color(0xFF334155) else Color(0xFFCBD5E1))
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Punch Out", fontSize = 11.sp, color = subTextColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = todayRecord?.checkOutTime ?: "--:--",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (todayRecord?.checkOutTime != null) Color(0xFF3B82F6) else subTextColor
                            )
                        }

                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(1.dp)
                                .background(if (isDarkMode) Color(0xFF334155) else Color(0xFFCBD5E1))
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Overtime", fontSize = 11.sp, color = subTextColor)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if ((todayRecord?.overtimeMinutes ?: 0) > 0) "+${todayRecord?.overtimeMinutes}m" else "0m",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if ((todayRecord?.overtimeMinutes ?: 0) > 0) Color(0xFF06B6D4) else subTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Punch Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCheckIn,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("check_in_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check In", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onCheckOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("check_out_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Out", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. QUICK MARK STATUS BAR
        item {
            Column {
                Text(
                    text = "QUICK ATTENDANCE MARKING",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subTextColor,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val quickStatuses = listOf(
                        AttendanceStatus.PRESENT,
                        AttendanceStatus.WORK_FROM_HOME,
                        AttendanceStatus.HALF_DAY,
                        AttendanceStatus.SICK_LEAVE,
                        AttendanceStatus.ABSENT,
                        AttendanceStatus.PAID_LEAVE
                    )

                    items(quickStatuses) { status ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onQuickMark(status) }
                                .testTag("quick_mark_${status.name}"),
                            color = cardBg,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                status.composeColor.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(status.composeColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = status.displayName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. MONTH ATTENDANCE PERCENTAGE CARD
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Monthly Attendance Rate",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Based on eligible working days",
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }

                        // Circular Percentage
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { monthStats.attendancePercentage / 100f },
                                modifier = Modifier.size(56.dp),
                                color = if (monthStats.attendancePercentage >= 90f) Color(0xFF10B981) else Color(0xFFF59E0B),
                                trackColor = if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0),
                                strokeWidth = 6.dp
                            )
                            Text(
                                text = "${monthStats.attendancePercentage.toInt()}%",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { monthStats.attendancePercentage / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (monthStats.attendancePercentage >= 90f) Color(0xFF10B981) else Color(0xFFF59E0B),
                        trackColor = if (isDarkMode) Color(0xFF334155) else Color(0xFFE2E8F0)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Formula breakdown badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF8FAFC))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF4F46E5),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Formula: (${monthStats.presentDaysCount} Present / ${monthStats.workingDaysCount} Working Days) × 100",
                            fontSize = 11.sp,
                            color = subTextColor
                        )
                    }
                }
            }
        }

        // 4. KEY METRICS GRID
        item {
            Column {
                Text(
                    text = "MONTH OVERVIEW",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subTextColor,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Present Days",
                        value = "${monthStats.presentDaysCount}",
                        subtitle = "Working target",
                        accentColor = Color(0xFF10B981),
                        cardBg = cardBg,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Leaves Taken",
                        value = "${monthStats.leavesCount.toInt()}",
                        subtitle = "Paid & unpaid",
                        accentColor = Color(0xFF3B82F6),
                        cardBg = cardBg,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Overtime",
                        value = "${String.format(Locale.getDefault(), "%.1f", monthStats.totalOvertimeMinutes / 60f)}h",
                        subtitle = "${monthStats.totalOvertimeMinutes} mins logged",
                        accentColor = Color(0xFF06B6D4),
                        cardBg = cardBg,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Late Arrivals",
                        value = "${monthStats.lateCount}",
                        subtitle = "${monthStats.totalLateMinutes}m total late",
                        accentColor = if (monthStats.lateCount > 0) Color(0xFFF59E0B) else Color(0xFF10B981),
                        cardBg = cardBg,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. QUICK SHORTCUTS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenApplyLeave,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("dashboard_apply_leave"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.EventBusy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply Leave", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { onNavigateTab("calendar") },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("dashboard_open_calendar"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Full Calendar", fontSize = 12.sp)
                }
            }
        }

        // 6. RECENT ATTENDANCE TIMELINE
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT ATTENDANCE LOG",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = subTextColor,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "View Calendar",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4F46E5),
                    modifier = Modifier.clickable { onNavigateTab("calendar") }
                )
            }
        }

        items(recentRecords.take(7)) { record ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDate(record.date) }
                    .testTag("recent_record_${record.date}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(record.status.composeColor)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = record.date,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            val details = when {
                                record.checkInTime != null -> "In: ${record.checkInTime} • Out: ${record.checkOutTime ?: "--"}"
                                record.note.isNotBlank() -> record.note
                                else -> record.status.displayName
                            }
                            Text(
                                text = details,
                                fontSize = 12.sp,
                                color = subTextColor
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = record.status.composeColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = record.status.shortCode,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = record.status.composeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = subTextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    cardBg: Color,
    textColor: Color,
    subTextColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontSize = 11.sp, color = subTextColor)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 10.sp, color = subTextColor)
        }
    }
}
