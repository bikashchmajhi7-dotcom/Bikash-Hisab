package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringEntity
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import com.example.util.AppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecurringDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean = true,
    editingRecurring: RecurringEntity?,
    onSave: (title: String, amount: Double, categoryId: String, paymentMethod: String, frequency: String, dayOfMonth: Int?, notes: String?, existingId: Long?) -> Unit
) {
    if (!isOpen) return

    val textPrimary = if (isDarkMode) Color.White else SlateTextPrimary
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else SlateTextSecondary

    val todayPacked = remember { AppFormatters.parseIsoYmdPacked(AppFormatters.getTodayDate()) }
    val defaultDay = remember(todayPacked) {
        if (todayPacked != 0) AppFormatters.packedDay(todayPacked).coerceIn(1, 31) else 1
    }

    var titleText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "cat_home") }
    var selectedPaymentMethod by remember { mutableStateOf("UPI") }
    var frequency by remember { mutableStateOf("monthly") }
    var dayOfMonthText by remember { mutableStateOf(defaultDay.toString()) }
    var notesText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(editingRecurring, isOpen) {
        if (editingRecurring != null) {
            titleText = editingRecurring.title
            amountText = if (editingRecurring.amount % 1.0 == 0.0) editingRecurring.amount.toInt().toString() else editingRecurring.amount.toString()
            selectedCategoryId = editingRecurring.categoryId
            selectedPaymentMethod = AppFormatters.normalizePaymentMethodKey(editingRecurring.paymentMethod)
            frequency = editingRecurring.frequency.lowercase()
            dayOfMonthText = (editingRecurring.dayOfMonth ?: defaultDay).toString()
            notesText = editingRecurring.notes ?: ""
        } else {
            titleText = ""
            amountText = ""
            selectedCategoryId = categories.firstOrNull()?.id ?: "cat_home"
            selectedPaymentMethod = "UPI"
            frequency = "monthly"
            dayOfMonthText = defaultDay.toString()
            notesText = ""
        }
        errorText = ""
    }

    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val frequencyOptions = remember(language) {
        listOf(
            "monthly" to AppStrings.pick(language, "Monthly", "মাসিক", "मासिक"),
            "weekly" to AppStrings.pick(language, "Weekly", "সাপ্তাহিক", "साप्ताहिक"),
            "daily" to AppStrings.pick(language, "Daily", "দৈনিক", "दैनिक")
        )
    }
    val paymentMethods = remember {
        listOf("UPI", "Cash", "Debit Card", "Credit Card", "Bank Transfer")
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 680.dp)
                .graphicsLayer()
                .liquidGlassDialog(
                    isDarkMode = isDarkMode,
                    shape = RoundedCornerShape(26.dp),
                    accentTint = MintPrimary
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingRecurring != null) {
                            AppStrings.pick(language, "Edit Recurring Bill", "রিকারিং বিল এডিট", "रकरिंग बिल एडिट")
                        } else {
                            AppStrings.t("add_recurring", language)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .liquidGlassPill(isDarkMode, CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it; errorText = "" },
                    label = { Text(AppStrings.pick(language, "Title", "বিলের নাম", "बिल का नाम")) },
                    placeholder = { Text(AppStrings.pick(language, "e.g. House Rent, Wi-Fi", "যেমন: বাড়ি ভাড়া, ওয়াইফাই, দুধের বিল", "जैसे: किराया, वाई-फाई")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorText = "" },
                    label = { Text("${AppStrings.t("amount", language)} ($currencySymbol)") },
                    prefix = { Text("$currencySymbol ", color = MintPrimary, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category selector
                ExposedDropdownMenuBox(
                    expanded = categoryDropdownExpanded,
                    onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded }
                ) {
                    val catName = categoryMap[selectedCategoryId]?.let { if (language == "bn") it.nameBn else it.name } ?: "Category"
                    OutlinedTextField(
                        value = catName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(AppStrings.pick(language, "Category", "ক্যাটাগরি", "श्रेणी")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    )
                    ExposedDropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false },
                        modifier = Modifier.background(liquidGlassDropdownBg(isDarkMode))
                    ) {
                        activeCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (language == "bn") cat.nameBn else cat.name,
                                        color = textPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = AppStrings.pick(language, "Auto-Log Schedule", "অটো যোগ হওয়ার সময়সূচি", "ऑटो-लॉग शेड्यूल"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    frequencyOptions.forEach { (key, label) ->
                        val isSelected = frequency == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = RoundedCornerShape(12.dp),
                                    isSelected = isSelected,
                                    accentColor = MintPrimary
                                )
                                .clickable { frequency = key }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) (if (isDarkMode) MintPrimary else Color(0xFF047857)) else textSecondary
                            )
                        }
                    }
                }

                if (frequency == "monthly") {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = dayOfMonthText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }.take(2)
                            dayOfMonthText = filtered
                            errorText = ""
                        },
                        label = {
                            Text(AppStrings.pick(language, "Day of Month (1–31)", "মাসের কত তারিখে (১–৩১)", "महीने की तारीख (1–31)"))
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = AppStrings.pick(language, "Payment Method", "পেমেন্ট মাধ্যম", "भुगतान माध्यम"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paymentMethods.forEach { method ->
                        val isSelected = selectedPaymentMethod == method
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = RoundedCornerShape(12.dp),
                                    isSelected = isSelected,
                                    accentColor = MintPrimary
                                )
                                .clickable { selectedPaymentMethod = method }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = method,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) (if (isDarkMode) MintPrimary else Color(0xFF047857)) else textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text(AppStrings.pick(language, "Notes (Optional)", "নোটস / বিবরণ", "नोट्स")) },
                    placeholder = { Text(AppStrings.pick(language, "e.g. Auto-logged every month", "যেমন: প্রতি মাসে স্বয়ংক্রিয়ভাবে যোগ হবে", "जैसे: हर महीने ऑटो-लॉग होगा")) },
                    shape = RoundedCornerShape(14.dp),
                    colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = errorText, color = RoseExpense, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassPill(isDarkMode, RoundedCornerShape(14.dp))
                            .clickable(onClick = onClose)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.t("cancel", language),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .liquidGlassButton(isDarkMode, RoundedCornerShape(14.dp), MintPrimary)
                            .clickable {
                                val amt = amountText.toDoubleOrNull()
                                if (titleText.isBlank()) {
                                    errorText = AppStrings.pick(language, "Please enter a bill title", "বিলের নাম লিখুন", "बिल का नाम लिखें")
                                    return@clickable
                                }
                                if (amt == null || amt <= 0) {
                                    errorText = AppStrings.pick(language, "Please enter a valid amount", "সঠিক পরিমাণ লিখুন", "सही राशि लिखें")
                                    return@clickable
                                }
                                val dayVal = if (frequency == "monthly") {
                                    (dayOfMonthText.toIntOrNull() ?: defaultDay).coerceIn(1, 31)
                                } else {
                                    null
                                }
                                onSave(
                                    titleText.trim(),
                                    amt,
                                    selectedCategoryId,
                                    selectedPaymentMethod,
                                    frequency,
                                    dayVal,
                                    notesText.ifBlank { null },
                                    editingRecurring?.id
                                )
                                onClose()
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.t("save", language),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062322)
                        )
                    }
                }
            }
        }
    }
}
