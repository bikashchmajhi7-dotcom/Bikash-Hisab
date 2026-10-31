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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppFormatters
import com.example.util.AppStrings
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    editingBudget: BudgetEntity?,
    onSave: (budgetType: String, categoryId: String?, amount: Double, periodStart: String, periodEnd: String, warningThreshold: Int, existingId: Long?) -> Unit
) {
    if (!isOpen) return

    var budgetType by remember { mutableStateOf("monthly") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var amountText by remember { mutableStateOf("") }
    var thresholdSlider by remember { mutableFloatStateOf(80f) }
    var errorText by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(editingBudget) {
        if (editingBudget != null) {
            budgetType = editingBudget.budgetType
            selectedCategoryId = editingBudget.categoryId
            amountText = if (editingBudget.amount % 1.0 == 0.0) editingBudget.amount.toInt().toString() else editingBudget.amount.toString()
            thresholdSlider = editingBudget.warningThreshold.toFloat()
        } else {
            budgetType = "monthly"
            selectedCategoryId = null
            amountText = ""
            thresholdSlider = 80f
        }
        errorText = ""
    }

    Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingBudget != null) "Edit Budget" else AppStrings.t("add_budget", language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Type Toggle: Monthly Overall vs Category Specific
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (budgetType == "monthly") EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { budgetType = "monthly"; selectedCategoryId = null }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "মাসিক সামগ্রিক বাজেট",
                            fontWeight = if (budgetType == "monthly") FontWeight.Bold else FontWeight.Normal,
                            color = if (budgetType == "monthly") androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (budgetType == "category") EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { budgetType = "category" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ক্যাটাগরি ভিত্তিক বাজেট",
                            fontWeight = if (budgetType == "category") FontWeight.Bold else FontWeight.Normal,
                            color = if (budgetType == "category") androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (budgetType == "category") {
                    Spacer(modifier = Modifier.height(12.dp))
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
                    ) {
                        val selectedCatName = categories.find { it.id == selectedCategoryId }?.let { if (language == "bn") it.nameBn else it.name } ?: "ক্যাটাগরি পছন্দ করুন"
                        OutlinedTextField(
                            value = selectedCatName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false }
                        ) {
                            categories.filter { !it.isArchived }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(if (language == "bn") cat.nameBn else cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Budget Amount
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = ""
                    },
                    label = { Text("${AppStrings.t("amount", language)} ($currencySymbol)") },
                    prefix = { Text("$currencySymbol ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_amount_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Warning Threshold Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("সতর্কতা বার্তা (Warning Alert)", style = MaterialTheme.typography.labelMedium)
                    Text("${thresholdSlider.toInt()}%", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                }

                Slider(
                    value = thresholdSlider,
                    onValueChange = { thresholdSlider = it },
                    valueRange = 50f..95f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                )

                if (errorText.isNotEmpty()) {
                    Text(text = errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onClose) {
                        Text(AppStrings.t("cancel", language))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull()
                            if (amt == null || amt <= 0) {
                                errorText = "সঠিক বাজেট পরিমাণ লিখুন"
                                return@Button
                            }
                            if (budgetType == "category" && selectedCategoryId.isNullOrBlank()) {
                                errorText = "ক্যাটাগরি নির্বাচন করুন"
                                return@Button
                            }

                            val bounds = AppFormatters.getDateBounds("this_month")
                            onSave(
                                budgetType,
                                selectedCategoryId,
                                amt,
                                bounds.startDate,
                                bounds.endDate,
                                thresholdSlider.toInt(),
                                editingBudget?.id
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text(AppStrings.t("save", language), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
