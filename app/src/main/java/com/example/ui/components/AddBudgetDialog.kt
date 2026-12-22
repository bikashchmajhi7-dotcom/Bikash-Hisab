package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import com.example.util.AppStrings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt

private val AddBudgetDialogShape26 = RoundedCornerShape(26.dp)
private val AddBudgetToggleShape11 = RoundedCornerShape(11.dp)
private val AddBudgetThresholdOptions = listOf(75, 80, 90, 100)
private val AddBudgetToggleGradient = Brush.horizontalGradient(listOf(MintPrimary, Color(0xFF10B981)))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBudgetDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String = "₹",
    language: String = "en",
    isDarkMode: Boolean = true,
    editingBudget: BudgetEntity?,
    onSave: (budgetType: String, categoryId: String?, amount: Double, upiAmount: Double, cashAmount: Double, periodStart: String, periodEnd: String, warningThreshold: Int, existingId: Long?) -> Unit
) {
    if (!isOpen) return

    val textPrimary = if (isDarkMode) Color.White else SlateTextPrimary
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else SlateTextSecondary
    val textBody = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155)
    val accentGreen = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val accentUpi = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val trackInactive = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.30f)

    val context = LocalContext.current
    val defaultMonthBounds = remember { AppFormatters.getDateBounds("this_month") }

    var budgetType by remember { mutableStateOf("monthly") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var upiAmountText by remember { mutableStateOf("") }
    var cashAmountText by remember { mutableStateOf("") }
    var thresholdSlider by remember { mutableFloatStateOf(75f) }
    var errorText by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var isCustomDateRange by remember { mutableStateOf(false) }
    var customStartDate by remember { mutableStateOf(defaultMonthBounds.startDate) }
    var customEndDate by remember { mutableStateOf(defaultMonthBounds.endDate) }

    val openDatePicker: (String, (String) -> Unit) -> Unit = remember(context) {
        { currentIso, onPicked ->
            val packed = AppFormatters.parseIsoYmdPacked(currentIso)
                .takeIf { it != 0 }
                ?: AppFormatters.parseIsoYmdPacked(AppFormatters.getTodayDate())
            val initY = AppFormatters.packedYear(packed)
            val initM = (AppFormatters.packedMonth(packed) - 1).coerceIn(0, 11)
            val initD = AppFormatters.packedDay(packed).coerceIn(1, 31)
            DatePickerDialog(
                context,
                { _, year, month0, day ->
                    onPicked(AppFormatters.formatIsoYmd(year, month0 + 1, day))
                },
                initY,
                initM,
                initD
            ).show()
        }
    }

    fun formatEditableAmount(value: Double): String {
        if (value <= 0.0) return ""
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }

    LaunchedEffect(editingBudget) {
        val monthBounds = AppFormatters.getDateBounds("this_month")
        if (editingBudget != null) {
            budgetType = editingBudget.budgetType
            selectedCategoryId = editingBudget.categoryId
            val hasSplit = editingBudget.upiAmount > 0.0 || editingBudget.cashAmount > 0.0
            if (hasSplit) {
                upiAmountText = formatEditableAmount(editingBudget.upiAmount)
                cashAmountText = formatEditableAmount(editingBudget.cashAmount)
            } else {
                // Legacy single-amount budget: preserve full ceiling under UPI until user splits it
                upiAmountText = formatEditableAmount(editingBudget.amount)
                cashAmountText = ""
            }
            thresholdSlider = editingBudget.warningThreshold.toFloat()
            val hasSavedBounds = editingBudget.periodStart.isNotBlank() && editingBudget.periodEnd.isNotBlank()
            val differsFromMonth = hasSavedBounds &&
                (editingBudget.periodStart != monthBounds.startDate || editingBudget.periodEnd != monthBounds.endDate)
            isCustomDateRange = differsFromMonth
            customStartDate = editingBudget.periodStart.ifBlank { monthBounds.startDate }
            customEndDate = editingBudget.periodEnd.ifBlank { monthBounds.endDate }
        } else {
            budgetType = "monthly"
            selectedCategoryId = null
            upiAmountText = ""
            cashAmountText = ""
            thresholdSlider = 75f
            isCustomDateRange = false
            customStartDate = monthBounds.startDate
            customEndDate = monthBounds.endDate
        }
        errorText = ""
    }

    val parsedUpiPreview = upiAmountText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    val parsedCashPreview = cashAmountText.trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    val totalPreview = parsedUpiPreview + parsedCashPreview

    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer()
                .liquidGlassDialog(
                    isDarkMode = isDarkMode,
                    shape = AddBudgetDialogShape26,
                    accentTint = MintPrimary
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingBudget != null) {
                                AppStrings.pick(language, "Edit Budget", "বাজেট পরিবর্তন করুন", "बजट संपादित करें")
                            } else {
                                AppStrings.pick(language, "Set New Budget", "নতুন বাজেট তৈরি করুন", "नया बजट सेट करें")
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = AppStrings.pick(language, "Set UPI & Cash ceilings and warning alerts", "UPI ও Cash সীমা এবং সতর্কবার্তা সেট করুন", "UPI व Cash सीमा और अलर्ट सेट करें"),
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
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

                Spacer(modifier = Modifier.height(18.dp))

                // Toggle: Overall Monthly vs Category-Specific
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isMonthlySelected = budgetType == "monthly"
                    val monthlyFillAlphaState = animateFloatAsState(
                        targetValue = if (isMonthlySelected) 1f else 0f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "budget_monthly_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AddBudgetToggleShape11)
                            .drawBehind {
                                val a = monthlyFillAlphaState.value
                                if (a > 0.01f) {
                                    drawRect(brush = AddBudgetToggleGradient, alpha = a)
                                }
                            }
                            .clickable {
                                budgetType = "monthly"
                                selectedCategoryId = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Overall Monthly", "সামগ্রিক মাসিক", "मासिक कुल"),
                            fontWeight = if (isMonthlySelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isMonthlySelected) Color(0xFF062322) else textSecondary,
                            fontSize = 13.sp
                        )
                    }

                    val isCategorySelected = budgetType == "category"
                    val categoryFillAlphaState = animateFloatAsState(
                        targetValue = if (isCategorySelected) 1f else 0f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "budget_category_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AddBudgetToggleShape11)
                            .drawBehind {
                                val a = categoryFillAlphaState.value
                                if (a > 0.01f) {
                                    drawRect(brush = AddBudgetToggleGradient, alpha = a)
                                }
                            }
                            .clickable { budgetType = "category" }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "By Category", "ক্যাটাগরি ভিত্তিক", "श्रेणी अनुसार"),
                            fontWeight = if (isCategorySelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCategorySelected) Color(0xFF062322) else textSecondary,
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
                        val selectedCategory = selectedCategoryId?.let { categoryMap[it] }
                        val selectedCatName = selectedCategory?.let {
                            if (language == "bn") it.nameBn else it.name
                        } ?: if (language == "bn") "ক্যাটাগরি নির্বাচন করুন" else "Select Category"

                        OutlinedTextField(
                            value = selectedCatName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = liquidGlassTextFieldColors(isDarkMode, accentGreen),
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
                                            if (language == "bn") cat.nameBn else cat.name,
                                            color = textPrimary,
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

                // Budget Period Selector: This Month vs Custom Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.pick(language, "Budget Period", "বাজেটের সময়কাল", "बजट अवधि"),
                        color = textBody,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!isCustomDateRange) {
                        Text(
                            text = "${AppFormatters.formatIsoYmdToDdMmYyyy(defaultMonthBounds.startDate)} → ${AppFormatters.formatIsoYmdToDdMmYyyy(defaultMonthBounds.endDate)}",
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        val normStart = minOf(customStartDate, customEndDate)
                        val normEnd = maxOf(customStartDate, customEndDate)
                        val dayCount = ((AppFormatters.daysBetweenIsoDates(normStart, normEnd) ?: 0) + 1).coerceAtLeast(1)
                        Text(
                            text = AppStrings.pick(language, "$dayCount days", "$dayCount দিন", "$dayCount दिन"),
                            color = accentGreen,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val thisMonthPeriodAlpha = animateFloatAsState(
                        targetValue = if (!isCustomDateRange) 1f else 0f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "budget_period_month_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AddBudgetToggleShape11)
                            .drawBehind {
                                val a = thisMonthPeriodAlpha.value
                                if (a > 0.01f) {
                                    drawRect(brush = AddBudgetToggleGradient, alpha = a)
                                }
                            }
                            .clickable {
                                isCustomDateRange = false
                                errorText = ""
                            }
                            .padding(vertical = 9.dp)
                            .testTag("budget_period_monthly"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "This Month", "চলতি মাস", "इस माह"),
                            fontWeight = if (!isCustomDateRange) FontWeight.Bold else FontWeight.Medium,
                            color = if (!isCustomDateRange) Color(0xFF062322) else textSecondary,
                            fontSize = 12.5.sp
                        )
                    }

                    val customPeriodAlpha = animateFloatAsState(
                        targetValue = if (isCustomDateRange) 1f else 0f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "budget_period_custom_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AddBudgetToggleShape11)
                            .drawBehind {
                                val a = customPeriodAlpha.value
                                if (a > 0.01f) {
                                    drawRect(brush = AddBudgetToggleGradient, alpha = a)
                                }
                            }
                            .clickable {
                                isCustomDateRange = true
                                errorText = ""
                            }
                            .padding(vertical = 9.dp)
                            .testTag("budget_period_custom"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Custom Date", "কাস্টম তারিখ", "कस्टम तिथि"),
                            fontWeight = if (isCustomDateRange) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCustomDateRange) Color(0xFF062322) else textSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                }

                if (isCustomDateRange) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BudgetDatePickerButton(
                            label = AppStrings.pick(language, "From", "শুরু", "से"),
                            displayDate = AppFormatters.formatIsoYmdToDdMmYyyy(customStartDate),
                            accentColor = accentGreen,
                            isDarkMode = isDarkMode,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onClick = {
                                openDatePicker(customStartDate) { picked ->
                                    customStartDate = picked
                                    if (picked > customEndDate) {
                                        customEndDate = picked
                                    }
                                    errorText = ""
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("budget_custom_start_date")
                        )
                        BudgetDatePickerButton(
                            label = AppStrings.pick(language, "To", "শেষ", "तक"),
                            displayDate = AppFormatters.formatIsoYmdToDdMmYyyy(customEndDate),
                            accentColor = accentGreen,
                            isDarkMode = isDarkMode,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onClick = {
                                openDatePicker(customEndDate) { picked ->
                                    customEndDate = picked
                                    if (picked < customStartDate) {
                                        customStartDate = picked
                                    }
                                    errorText = ""
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("budget_custom_end_date")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Budget Ceiling Amount Split: UPI & Cash
                Text(
                    text = AppStrings.pick(
                        language,
                        "Budget Ceiling Amount ($currencySymbol)",
                        "বাজেট সীমার পরিমাণ ($currencySymbol)",
                        "बजट सीमा राशि ($currencySymbol)"
                    ),
                    color = textBody,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = upiAmountText,
                        onValueChange = {
                            upiAmountText = it
                            errorText = ""
                        },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = accentUpi,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    AppStrings.pick(language, "UPI", "UPI", "UPI"),
                                    fontSize = 12.sp
                                )
                            }
                        },
                        placeholder = { Text("0", color = textSecondary.copy(alpha = 0.6f)) },
                        prefix = {
                            Text(
                                "$currencySymbol ",
                                color = accentUpi,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, accentUpi),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("budget_upi_amount_input")
                    )

                    OutlinedTextField(
                        value = cashAmountText,
                        onValueChange = {
                            cashAmountText = it
                            errorText = ""
                        },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = null,
                                    tint = accentGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    AppStrings.pick(language, "Cash", "ক্যাশ", "नकद"),
                                    fontSize = 12.sp
                                )
                            }
                        },
                        placeholder = { Text("0", color = textSecondary.copy(alpha = 0.6f)) },
                        prefix = {
                            Text(
                                "$currencySymbol ",
                                color = accentGreen,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, accentGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("budget_cash_amount_input")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Auto-calculated Total Ceiling Summary Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, RoundedCornerShape(12.dp), MintPrimary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.pick(language, "Total Ceiling (UPI + Cash)", "মোট বাজেট সীমা (UPI + Cash)", "कुल बजट सीमा (UPI + Cash)"),
                        color = textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = AppFormatters.formatAmount(totalPreview, currencySymbol),
                        color = accentGreen,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Warning Threshold Row & Quick Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.pick(language, "Warning Alert Threshold", "সতর্কবার্তার সীমা", "चेतावनी अलर्ट सीमा"),
                        color = textBody,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${thresholdSlider.roundToInt()}%",
                        fontWeight = FontWeight.Bold,
                        color = accentGreen,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick threshold chips: 75%, 80%, 90%, 100%
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AddBudgetThresholdOptions.forEach { pct ->
                        val isSelected = thresholdSlider.roundToInt() == pct
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = AddBudgetToggleShape11,
                                    isSelected = isSelected,
                                    accentColor = MintPrimary
                                )
                                .clickable { thresholdSlider = pct.toFloat() }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentGreen else textSecondary
                            )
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
                        thumbColor = accentGreen,
                        activeTrackColor = accentGreen,
                        inactiveTrackColor = trackInactive
                    )
                )

                if (errorText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorText,
                        color = RoseExpense,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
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
                            .liquidGlassButton(isDarkMode, RoundedCornerShape(14.dp), MintPrimary)
                            .clickable {
                                val rawUpi = upiAmountText.trim()
                                val rawCash = cashAmountText.trim()
                                val upiAmt = if (rawUpi.isEmpty()) 0.0 else rawUpi.toDoubleOrNull()
                                val cashAmt = if (rawCash.isEmpty()) 0.0 else rawCash.toDoubleOrNull()

                                if (upiAmt == null || !upiAmt.isFinite() || upiAmt < 0.0) {
                                    errorText = AppStrings.pick(language, "Enter a valid UPI amount", "সঠিক UPI পরিমাণ লিখুন", "सही UPI राशि दर्ज करें")
                                    return@clickable
                                }
                                if (cashAmt == null || !cashAmt.isFinite() || cashAmt < 0.0) {
                                    errorText = AppStrings.pick(language, "Enter a valid Cash amount", "সঠিক Cash পরিমাণ লিখুন", "सही Cash राशि दर्ज करें")
                                    return@clickable
                                }
                                val totalAmt = upiAmt + cashAmt
                                if (totalAmt <= 0.0) {
                                    errorText = AppStrings.pick(language, "Enter a valid UPI or Cash budget amount", "সঠিক UPI বা Cash বাজেট পরিমাণ লিখুন", "सही UPI या Cash बजट राशि दर्ज करें")
                                    return@clickable
                                }
                                if (budgetType == "category" && selectedCategoryId.isNullOrBlank()) {
                                    errorText = AppStrings.pick(language, "Please select a category", "ক্যাটাগরি নির্বাচন করুন", "कृपया श्रेणी चुनें")
                                    return@clickable
                                }

                                val (periodStart, periodEnd) = if (isCustomDateRange) {
                                    val s = minOf(customStartDate, customEndDate)
                                    val e = maxOf(customStartDate, customEndDate)
                                    s to e
                                } else {
                                    val bounds = AppFormatters.getDateBounds("this_month")
                                    bounds.startDate to bounds.endDate
                                }
                                onSave(
                                    budgetType,
                                    selectedCategoryId,
                                    totalAmt,
                                    upiAmt,
                                    cashAmt,
                                    periodStart,
                                    periodEnd,
                                    thresholdSlider.roundToInt(),
                                    editingBudget?.id
                                )
                                onClose()
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("save_budget_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = AppStrings.pick(language, "Save Budget", "সংরক্ষণ করুন", "बजट सहेजें"),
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

@Composable
private fun BudgetDatePickerButton(
    label: String,
    displayDate: String,
    accentColor: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .minimumInteractiveComponentSize()
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = RoundedCornerShape(14.dp),
                isSelected = false
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textSecondary,
                maxLines = 1
            )
            Text(
                text = displayDate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Default.CalendarMonth,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
    }
}
