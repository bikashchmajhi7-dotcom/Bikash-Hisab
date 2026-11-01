package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.local.SalarySettingsEntity
import com.example.data.local.WorkScheduleEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplyLeaveDialog(
    onDismiss: () -> Unit,
    onSubmit: (startDate: String, endDate: String, category: String, reason: String, isHalfDay: Boolean, isPaid: Boolean) -> Unit,
    isDarkMode: Boolean
) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }
    val categories = listOf("Casual Leave", "Sick Leave", "Earned Leave", "Emergency Leave", "Unpaid Leave", "Maternity / Paternity")
    var selectedCategory by remember { mutableStateOf(categories[0]) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var isHalfDay by remember { mutableStateOf(false) }
    var isPaid by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Apply For Leave", fontWeight = FontWeight.Bold, fontSize = 20.sp)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Leave Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryExpanded = false
                                    if (cat == "Unpaid Leave") isPaid = false
                                }
                            )
                        }
                    }
                }

                // Dates
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start Date") },
                        placeholder = { Text("yyyy-MM-dd") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date") },
                        placeholder = { Text("yyyy-MM-dd") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Half Day Only", fontSize = 14.sp)
                    Switch(checked = isHalfDay, onCheckedChange = { isHalfDay = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Paid Leave (Salaried)", fontSize = 14.sp)
                    Switch(
                        checked = isPaid,
                        onCheckedChange = { isPaid = it },
                        enabled = selectedCategory != "Unpaid Leave"
                    )
                }

                // Reason
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for Leave") },
                    placeholder = { Text("e.g. Family function, medical checkup...") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (startDate.isNotBlank() && endDate.isNotBlank()) {
                        onSubmit(startDate, endDate, selectedCategory, reason, isHalfDay, isPaid)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                modifier = Modifier.testTag("submit_leave_button")
            ) {
                Text("Apply & Record")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddHolidayDialog(
    onDismiss: () -> Unit,
    onSubmit: (name: String, date: String, type: String) -> Unit
) {
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var type by remember { mutableStateOf("Company Holiday") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Holiday", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Holiday Name") },
                    placeholder = { Text("e.g. Annual Company Off, Festival") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Company Holiday", "Public Holiday", "Optional").forEach { t ->
                        val isSel = type == t
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) Color(0xFF8B5CF6) else Color(0xFF334155))
                                .clickable { type = t }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.replace(" Holiday", ""),
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && date.isNotBlank()) {
                        onSubmit(name, date, type)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B5CF6)),
                modifier = Modifier.testTag("submit_holiday_button")
            ) {
                Text("Add Holiday")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SalarySettingsDialog(
    currentSettings: SalarySettingsEntity?,
    onDismiss: () -> Unit,
    onSave: (SalarySettingsEntity) -> Unit
) {
    var monthlySalary by remember { mutableDoubleStateOf(currentSettings?.monthlySalary ?: 48000.0) }
    var dailyWage by remember { mutableDoubleStateOf(currentSettings?.dailyWage ?: 1920.0) }
    var overtimeRate by remember { mutableDoubleStateOf(currentSettings?.overtimeHourlyRate ?: 350.0) }
    var currencySymbol by remember { mutableStateOf(currentSettings?.currencySymbol ?: "₹") }
    var unpaidDeduction by remember { mutableDoubleStateOf(currentSettings?.unpaidDeductionRate ?: 1920.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Salary & Overtime Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it },
                    label = { Text("Currency Symbol") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = monthlySalary.toInt().toString(),
                    onValueChange = { monthlySalary = it.toDoubleOrNull() ?: 0.0 },
                    label = { Text("Monthly Base Salary ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = overtimeRate.toInt().toString(),
                    onValueChange = { overtimeRate = it.toDoubleOrNull() ?: 0.0 },
                    label = { Text("Overtime Hourly Rate ($currencySymbol/hr)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = unpaidDeduction.toInt().toString(),
                    onValueChange = { unpaidDeduction = it.toDoubleOrNull() ?: 0.0 },
                    label = { Text("Unpaid Leave Daily Deduction ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        SalarySettingsEntity(
                            id = 1,
                            isEnabled = true,
                            monthlySalary = monthlySalary,
                            dailyWage = dailyWage,
                            overtimeHourlyRate = overtimeRate,
                            currencySymbol = currencySymbol,
                            unpaidDeductionRate = unpaidDeduction
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
            ) {
                Text("Save Settings")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun WorkScheduleDialog(
    currentSchedule: WorkScheduleEntity?,
    onDismiss: () -> Unit,
    onSave: (WorkScheduleEntity) -> Unit
) {
    var checkIn by remember { mutableStateOf(currentSchedule?.expectedCheckIn ?: "09:00 AM") }
    var checkOut by remember { mutableStateOf(currentSchedule?.expectedCheckOut ?: "06:00 PM") }
    var graceLateMin by remember { mutableIntStateOf(currentSchedule?.graceLateMinutes ?: 15) }
    var standardHours by remember { mutableFloatStateOf(currentSchedule?.standardDailyHours ?: 8.0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Work Hours & Schedule", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = checkIn,
                        onValueChange = { checkIn = it },
                        label = { Text("Expected In") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = checkOut,
                        onValueChange = { checkOut = it },
                        label = { Text("Expected Out") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = graceLateMin.toString(),
                    onValueChange = { graceLateMin = it.toIntOrNull() ?: 0 },
                    label = { Text("Late Grace Period (Mins)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = standardHours.toString(),
                    onValueChange = { standardHours = it.toFloatOrNull() ?: 8.0f },
                    label = { Text("Standard Daily Hours") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        WorkScheduleEntity(
                            id = 1,
                            expectedCheckIn = checkIn,
                            expectedCheckOut = checkOut,
                            graceLateMinutes = graceLateMin,
                            standardDailyHours = standardHours
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
            ) {
                Text("Save Schedule")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
