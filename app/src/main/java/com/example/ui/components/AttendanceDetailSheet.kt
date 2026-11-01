package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AttendanceEntity
import com.example.data.model.AttendanceStatus
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceDetailSheet(
    date: String,
    record: AttendanceEntity?,
    onDismiss: () -> Unit,
    onSave: (date: String, status: AttendanceStatus, checkIn: String?, checkOut: String?, lateMin: Int, otMin: Int, shift: String, note: String) -> Unit,
    onDelete: (date: String) -> Unit,
    isDarkMode: Boolean
) {
    var selectedStatus by remember { mutableStateOf(record?.status ?: AttendanceStatus.PRESENT) }
    var checkInTime by remember { mutableStateOf(record?.checkInTime ?: "09:00 AM") }
    var checkOutTime by remember { mutableStateOf(record?.checkOutTime ?: "06:00 PM") }
    var lateMinutes by remember { mutableIntStateOf(record?.lateMinutes ?: 0) }
    var overtimeMinutes by remember { mutableIntStateOf(record?.overtimeMinutes ?: 0) }
    var selectedShift by remember { mutableStateOf(record?.shift ?: "Regular") }
    var noteText by remember { mutableStateOf(record?.note ?: "") }

    LaunchedEffect(record) {
        if (record != null) {
            selectedStatus = record.status
            checkInTime = record.checkInTime ?: "09:00 AM"
            checkOutTime = record.checkOutTime ?: "06:00 PM"
            lateMinutes = record.lateMinutes
            overtimeMinutes = record.overtimeMinutes
            selectedShift = record.shift
            noteText = record.note
        } else {
            selectedStatus = AttendanceStatus.PRESENT
            checkInTime = "09:00 AM"
            checkOutTime = "06:00 PM"
            lateMinutes = 0
            overtimeMinutes = 0
            selectedShift = "Regular"
            noteText = ""
        }
    }

    val displayDate = try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date)
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(parsed!!)
    } catch (_: Exception) {
        date
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkMode) Color(0xFF1E293B) else Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Attendance Record",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF0F172A)
                    )
                    Text(
                        text = displayDate,
                        fontSize = 13.sp,
                        color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
                    )
                }

                if (record != null) {
                    IconButton(
                        onClick = { onDelete(date) },
                        modifier = Modifier.testTag("delete_record_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Record",
                            tint = Color(0xFFEF4444)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Status Selector (12 Status Chips)
            Text(
                text = "ATTENDANCE STATUS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceStatus.entries.forEach { status ->
                    val isSelected = selectedStatus == status
                    val statusColor = status.composeColor

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) statusColor.copy(alpha = 0.2f)
                                else if (isDarkMode) Color(0xFF334155)
                                else Color(0xFFF1F5F9)
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) statusColor else Color.Transparent,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedStatus = status }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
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
                            text = status.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) statusColor else if (isDarkMode) Color.White else Color(0xFF1E293B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Check-in and Check-out Times
            Text(
                text = "WORK HOURS & PUNCH IN/OUT",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = checkInTime,
                    onValueChange = { checkInTime = it },
                    label = { Text("Check-In Time") },
                    leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF10B981)) },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        unfocusedTextColor = if (isDarkMode) Color.White else Color.Black
                    ),
                    singleLine = true
                )

                OutlinedTextField(
                    value = checkOutTime,
                    onValueChange = { checkOutTime = it },
                    label = { Text("Check-Out Time") },
                    leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFF3B82F6)) },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = if (isDarkMode) Color.White else Color.Black,
                        unfocusedTextColor = if (isDarkMode) Color.White else Color.Black
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Late Minutes & Overtime
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = if (lateMinutes > 0) lateMinutes.toString() else "",
                    onValueChange = { lateMinutes = it.toIntOrNull() ?: 0 },
                    label = { Text("Late (Minutes)") },
                    placeholder = { Text("0 min") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                OutlinedTextField(
                    value = if (overtimeMinutes > 0) overtimeMinutes.toString() else "",
                    onValueChange = { overtimeMinutes = it.toIntOrNull() ?: 0 },
                    label = { Text("Overtime (Mins)") },
                    placeholder = { Text("e.g. 60 or 90") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Shift Selector
            Text(
                text = "WORK SHIFT",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B),
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Regular", "Morning", "Evening", "Night").forEach { shift ->
                    val isSelected = selectedShift == shift
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) Color(0xFF4F46E5)
                                else if (isDarkMode) Color(0xFF334155)
                                else Color(0xFFE2E8F0)
                            )
                            .clickable { selectedShift = shift }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shift,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Remarks / Notes
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Notes / Reason (Optional)") },
                placeholder = { Text("e.g. Client visit, traffic delay, task notes...") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        onSave(
                            date,
                            selectedStatus,
                            checkInTime.ifBlank { null },
                            checkOutTime.ifBlank { null },
                            lateMinutes,
                            overtimeMinutes,
                            selectedShift,
                            noteText
                        )
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("save_attendance_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Record", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
