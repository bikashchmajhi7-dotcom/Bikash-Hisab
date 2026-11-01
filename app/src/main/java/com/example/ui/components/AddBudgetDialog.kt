package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.window.Dialog
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.util.AppFormatters
import com.example.util.AppStrings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String = "₹",
    language: String = "en",
    editingBudget: BudgetEntity?,
    onSave: (budgetType: String, categoryId: String?, amount: Double, periodStart: String, periodEnd: String, warningThreshold: Int, existingId: Long?) -> Unit
) {
    if (!isOpen) return

    var budgetType by remember { mutableStateOf("monthly") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf("") }
    var thresholdSlider by remember { mutableFloatStateOf(75f) }
    var errorText by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(editingBudget) {
        if (editingBudget != null) {
            budgetType = editingBudget.budgetType
            selectedCategoryId = editingBudget.categoryId
            amountText = if (editingBudget.amount % 1.0 == 0.0) {
                editingBudget.amount.toInt().toString()
            } else {
                editingBudget.amount.toString()
            }
            thresholdSlider = editingBudget.warningThreshold.toFloat()
        } else {
            budgetType = "monthly"
            selectedCategoryId = null
            amountText = ""
            thresholdSlider = 75f
        }
        errorText = ""
    }

    Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.dp, Color(0xFF1E293B))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (editingBudget != null) {
                                if (language == "bn") "বাজেট পরিবর্তন করুন" else "Edit Budget"
                            } else {
                                if (language == "bn") "নতুন বাজেট তৈরি করুন" else "Set New Budget"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Set spending ceiling and warning alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Toggle: Overall Monthly vs Category-Specific
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF162032))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isMonthlySelected = budgetType == "monthly"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isMonthlySelected) Color(0xFF10B981) else Color.Transparent)
                            .clickable {
                                budgetType = "monthly"
                                selectedCategoryId = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (language == "bn") "সামগ্রিক মাসিক" else "Overall Monthly",
                            fontWeight = if (isMonthlySelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isMonthlySelected) Color.White else Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }

                    val isCategorySelected = budgetType == "category"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCategorySelected) Color(0xFF10B981) else Color.Transparent)
                            .clickable { budgetType = "category" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (language == "bn") "ক্যাটাগরি ভিত্তিক" else "By Category",
                            fontWeight = if (isCategorySelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCategorySelected) Color.White else Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                }

                // If Category-Specific, show category dropdown
                if (budgetType == "category") {
                    Spacer(modifier = Modifier.height(14.dp))
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
                    ) {
                        val selectedCategory = categories.find { it.id == selectedCategoryId }
                        val selectedCatName = selectedCategory?.let {
                            if (language == "bn") it.nameBn else it.name
                        } ?: if (language == "bn") "ক্যাটাগরি নির্বাচন করুন" else "Select Category"

                        OutlinedTextField(
                            value = selectedCatName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category", color = Color(0xFF94A3B8)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF10B981),
                                unfocusedBorderColor = Color(0xFF1E293B),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF162032),
                                unfocusedContainerColor = Color(0xFF162032)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false },
                            modifier = Modifier.background(Color(0xFF0F172A))
                        ) {
                            categories.filter { !it.isArchived }.forEach { cat ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (language == "bn") cat.nameBn else cat.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryDropdownExpanded = false
                                        errorText = ""
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Budget Ceiling Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = ""
                    },
                    label = {
                        Text(
                            "Budget Ceiling Amount ($currencySymbol)",
                            color = Color(0xFF94A3B8)
                        )
                    },
                    prefix = {
                        Text(
                            "$currencySymbol ",
                            color = Color(0xFF10B981),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF10B981),
                        unfocusedBorderColor = Color(0xFF1E293B),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF162032),
                        unfocusedContainerColor = Color(0xFF162032)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_amount_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Warning Threshold Row & Quick Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Warning Alert Threshold",
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${thresholdSlider.roundToInt()}%",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981),
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick threshold chips: 75%, 80%, 90%, 100%
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(75, 80, 90, 100).forEach { pct ->
                        val isSelected = thresholdSlider.roundToInt() == pct
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { thresholdSlider = pct.toFloat() },
                            color = if (isSelected) Color(0xFF10B981) else Color(0xFF162032),
                            border = BorderStroke(1.dp, if (isSelected) Color(0xFF10B981) else Color(0xFF1E293B))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$pct%",
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Slider(
                    value = thresholdSlider,
                    onValueChange = { thresholdSlider = it },
                    valueRange = 50f..100f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF10B981),
                        activeTrackColor = Color(0xFF10B981),
                        inactiveTrackColor = Color(0xFF1E293B)
                    )
                )

                if (errorText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorText,
                        color = Color(0xFFEF4444),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Text(AppStrings.t("cancel", language), color = Color(0xFF94A3B8))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull()
                            if (amt == null || amt <= 0) {
                                errorText = if (language == "bn") "সঠিক বাজেট পরিমাণ লিখুন" else "Enter a valid budget amount"
                                return@Button
                            }
                            if (budgetType == "category" && selectedCategoryId.isNullOrBlank()) {
                                errorText = if (language == "bn") "ক্যাটাগরি নির্বাচন করুন" else "Please select a category"
                                return@Button
                            }

                            val bounds = AppFormatters.getDateBounds("this_month")
                            onSave(
                                budgetType,
                                selectedCategoryId,
                                amt,
                                bounds.startDate,
                                bounds.endDate,
                                thresholdSlider.roundToInt(),
                                editingBudget?.id
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_budget_button")
                    ) {
                        Text(
                            text = if (language == "bn") "সংরক্ষণ করুন" else "Save Budget",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
