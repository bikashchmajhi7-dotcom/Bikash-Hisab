package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    editingRecurring: RecurringEntity?,
    onSave: (title: String, amount: Double, categoryId: String, paymentMethod: String, frequency: String, dayOfMonth: Int?, notes: String?, existingId: Long?) -> Unit
) {
    if (!isOpen) return

    var titleText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "cat_home") }
    var selectedPaymentMethod by remember { mutableStateOf("bKash / Nagad / UPI") }
    var frequency by remember { mutableStateOf("monthly") }
    var dayOfMonthText by remember { mutableStateOf("1") }
    var notesText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(editingRecurring) {
        if (editingRecurring != null) {
            titleText = editingRecurring.title
            amountText = if (editingRecurring.amount % 1.0 == 0.0) editingRecurring.amount.toInt().toString() else editingRecurring.amount.toString()
            selectedCategoryId = editingRecurring.categoryId
            selectedPaymentMethod = editingRecurring.paymentMethod
            frequency = editingRecurring.frequency
            dayOfMonthText = (editingRecurring.dayOfMonth ?: 1).toString()
            notesText = editingRecurring.notes ?: ""
        } else {
            titleText = ""
            amountText = ""
            selectedCategoryId = categories.firstOrNull()?.id ?: "cat_home"
            selectedPaymentMethod = "bKash / Nagad / UPI"
            frequency = "monthly"
            dayOfMonthText = "1"
            notesText = ""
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
                        text = if (editingRecurring != null) "Edit Recurring Bill" else AppStrings.t("add_recurring", language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it; errorText = "" },
                    label = { Text("Title / বিলের নাম") },
                    placeholder = { Text("যেমন: বাড়ি ভাড়া, ওয়াইফাই, দুধের বিল") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = "" },
                    label = { Text("${AppStrings.t("amount", language)} ($currencySymbol)") },
                    prefix = { Text("$currencySymbol ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category selector
                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
                ) {
                    val catName = categories.find { it.id == selectedCategoryId }?.let { if (language == "bn") it.nameBn else it.name } ?: "Category"
                    OutlinedTextField(
                        value = catName,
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

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notes / বিবরণ") },
                    placeholder = { Text("যেমন: প্রতি মাসের ১ তারিখ বিকাশ করতে হবে") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText.isNotEmpty()) {
                    Text(text = errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                            if (titleText.isBlank()) {
                                errorText = "বিলের নাম লিখুন"
                                return@Button
                            }
                            if (amt == null || amt <= 0) {
                                errorText = "সঠিক পরিমাণ লিখুন"
                                return@Button
                            }
                            onSave(
                                titleText.trim(),
                                amt,
                                selectedCategoryId,
                                selectedPaymentMethod,
                                frequency,
                                dayOfMonthText.toIntOrNull() ?: 1,
                                notesText.ifBlank { null },
                                editingRecurring?.id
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
