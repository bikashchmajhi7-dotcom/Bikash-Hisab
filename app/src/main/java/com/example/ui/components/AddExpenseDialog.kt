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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.util.AppFormatters
import com.example.util.AppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    editingExpense: ExpenseEntity?,
    onSave: (
        amount: Double,
        categoryId: String,
        subcategoryId: String?,
        description: String,
        expenseDate: String,
        expenseTime: String,
        paymentMethod: String,
        notes: String?,
        existingId: Long?
    ) -> Unit
) {
    if (!isOpen) return

    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var selectedPaymentMethod by remember { mutableStateOf("Cash") }
    var expenseDateText by remember { mutableStateOf(AppFormatters.getTodayDate()) }
    var expenseTimeText by remember { mutableStateOf(AppFormatters.getCurrentTime()) }
    var notesText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }
    val paymentMethods = listOf(
        "Cash",
        "bKash / Nagad / UPI",
        "Debit Card",
        "Credit Card",
        "Bank Transfer",
        "Other"
    )
    val quickAmounts = listOf(50, 100, 200, 500, 1000, 2000, 5000)

    LaunchedEffect(editingExpense, categories) {
        if (editingExpense != null) {
            amountText = if (editingExpense.amount % 1.0 == 0.0) editingExpense.amount.toInt().toString() else editingExpense.amount.toString()
            descriptionText = editingExpense.description
            selectedCategoryId = editingExpense.categoryId
            selectedSubcategory = editingExpense.subcategoryId
            selectedPaymentMethod = editingExpense.paymentMethod
            expenseDateText = editingExpense.expenseDate
            expenseTimeText = editingExpense.expenseTime
            notesText = editingExpense.notes ?: ""
        } else {
            amountText = ""
            descriptionText = ""
            selectedCategoryId = activeCategories.firstOrNull()?.id ?: "cat_groceries"
            selectedSubcategory = null
            selectedPaymentMethod = "Cash"
            expenseDateText = AppFormatters.getTodayDate()
            expenseTimeText = AppFormatters.getCurrentTime()
            notesText = ""
        }
        errorText = ""
    }

    val selectedCategoryObj = activeCategories.find { it.id == selectedCategoryId }
    val availableSubcategories = remember(selectedCategoryObj) {
        selectedCategoryObj?.subcategoriesJson?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingExpense != null) AppStrings.t("edit_expense", language) else AppStrings.t("add_expense", language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Amount Field with Currency Prefix
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = ""
                    },
                    label = { Text("${AppStrings.t("amount", language)} ($currencySymbol)") },
                    prefix = {
                        Text(
                            text = "$currencySymbol ",
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = EmeraldPrimary
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Quick Amount Chips
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickAmounts.take(5).forEach { q ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    val currentVal = amountText.toDoubleOrNull() ?: 0.0
                                    amountText = (currentVal + q).toInt().toString()
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "+$q",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Description Field
                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text(AppStrings.t("description", language)) },
                    placeholder = { Text("e.g. Bazar, Lunch, Grocery, Rent") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_description_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Category Selection Chips
                Text(
                    text = AppStrings.t("category", language),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCategories.forEach { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        val catColor = try {
                            Color(android.graphics.Color.parseColor(cat.colorHex))
                        } catch (_: Exception) {
                            EmeraldPrimary
                        }
                        val displayName = if (language == "bn") cat.nameBn else cat.name

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) catColor else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    selectedCategoryId = cat.id
                                    selectedSubcategory = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Subcategories if available
                if (availableSubcategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = AppStrings.t("subcategory", language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableSubcategories.forEach { sub ->
                            val isSubSelected = selectedSubcategory == sub
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSubSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable {
                                        selectedSubcategory = if (isSubSelected) null else sub
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSubSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Payment Method
                Text(
                    text = AppStrings.t("payment_method", language),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    paymentMethods.forEach { pm ->
                        val isPmSelected = selectedPaymentMethod == pm
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPmSelected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedPaymentMethod = pm }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = pm,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isPmSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isPmSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Date & Time Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = expenseDateText,
                        onValueChange = { expenseDateText = it },
                        label = { Text(AppStrings.t("date", language)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expenseTimeText,
                        onValueChange = { expenseTimeText = it },
                        label = { Text(AppStrings.t("time", language)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Notes Field
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text(AppStrings.t("notes", language)) },
                    placeholder = { Text("Shop name, invoice or extra info...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onClose) {
                        Text(AppStrings.t("cancel", language))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull()
                            if (amount == null || amount <= 0) {
                                errorText = "দয়া করে সঠিক টাকার পরিমাণ লিখুন (Enter a valid amount)"
                                return@Button
                            }
                            if (selectedCategoryId.isBlank()) {
                                errorText = "ক্যাটাগরি নির্বাচন করুন (Select a category)"
                                return@Button
                            }
                            onSave(
                                amount,
                                selectedCategoryId,
                                selectedSubcategory,
                                descriptionText.ifBlank { selectedCategoryObj?.name ?: "Daily Expense" },
                                expenseDateText,
                                expenseTimeText,
                                selectedPaymentMethod,
                                notesText.ifBlank { null },
                                editingExpense?.id
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.testTag("save_expense_button")
                    ) {
                        Text(
                            text = AppStrings.t("save", language),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
