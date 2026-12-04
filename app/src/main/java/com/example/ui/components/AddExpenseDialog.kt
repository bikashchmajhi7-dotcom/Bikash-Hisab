package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.remote.ParsedExpenseItem
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Theme colors matching the screenshot exactly
private val DialogBg = Color(0xFF0C1322)
private val DialogCardBorder = Color(0xFF1E293B)
private val InputBg = Color(0xFF070D18)
private val InputBorder = Color(0xFF1E293B)
private val PillBg = Color(0xFF162032)
private val PillBorder = Color(0xFF223147)
private val ItemCardBg = Color(0xFF10192A)
private val MintGreen = Color(0xFF10B981)
private val MintBadgeBg = Color(0xFF042F2E)
private val SelectedGreenBg = Color(0xFF062820)
private val TextWhite = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFF94A3B8)
private val TextPlaceholder = Color(0xFF64748B)
private val AsteriskRed = Color(0xFFEF4444)

@Composable
fun AddExpenseDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    editingExpense: ExpenseEntity?,
    onOpenAddCategory: (() -> Unit)? = null,
    onOpenAiVoice: (() -> Unit)? = null,
    onAiScanReceipt: (suspend (String) -> Result<ParsedExpenseItem>)? = null,
    onViewPhoto: ((String) -> Unit)? = null,
    onSave: (
        amount: Double,
        categoryId: String,
        subcategoryId: String?,
        description: String,
        expenseDate: String,
        expenseTime: String,
        paymentMethod: String,
        notes: String?,
        photoPath: String?,
        existingId: Long?
    ) -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == "bn"

    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var categoryFilterText by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("UPI (GPay/PhonePe...)") }
    var displayDateText by remember { mutableStateOf(getTodayDisplayDate()) }
    var displayTimeText by remember { mutableStateOf(getCurrentDisplayTime()) }
    var notesText by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var isCopyingPhoto by remember { mutableStateOf(false) }
    var isScanningReceipt by remember { mutableStateOf(false) }
    var photoStatusMessage by remember { mutableStateOf<String?>(null) }
    var isPhotoStatusError by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    // Dropdown / Custom Dialog states
    var isSubcategoryDropdownOpen by remember { mutableStateOf(false) }
    var showCustomSubcategoryDialog by remember { mutableStateOf(false) }
    var customSubcategoryInput by remember { mutableStateOf("") }
    var showQuickCategoryDialog by remember { mutableStateOf(false) }
    var quickCategoryNameInput by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCopyingPhoto = true
                photoStatusMessage = null
                isPhotoStatusError = false
                val savedPath = ReceiptImageHelper.copyImageToAppStorage(context, uri)
                isCopyingPhoto = false
                if (savedPath != null) {
                    photoPath = savedPath
                    isPhotoStatusError = false
                    photoStatusMessage = if (isBn) "ছবি যুক্ত হয়েছে" else "Photo attached"
                } else {
                    isPhotoStatusError = true
                    photoStatusMessage = if (isBn) "ছবি লোড করা যায়নি" else "Failed to attach photo"
                }
            }
        }
    }

    val activeCategories = remember(categories) { categories.filter { !it.isArchived } }

    val paymentMethods = listOf(
        PaymentMethodOption("UPI (GPay/PhonePe...)", Icons.Default.PhoneAndroid),
        PaymentMethodOption("Cash", Icons.Default.Payments),
        PaymentMethodOption("Debit Card", Icons.Default.CreditCard),
        PaymentMethodOption("Credit Card", Icons.Default.CreditCard),
        PaymentMethodOption("Bank Transfer", Icons.Default.AccountBalance),
        PaymentMethodOption("Other", Icons.Default.LocalOffer)
    )

    val quickAmounts = listOf(50, 100, 200, 500, 1000, 2000, 5000)

    LaunchedEffect(isOpen, editingExpense) {
        if (editingExpense != null) {
            amountText = if (editingExpense.amount % 1.0 == 0.0) {
                editingExpense.amount.toInt().toString()
            } else {
                editingExpense.amount.toString()
            }
            descriptionText = editingExpense.description
            selectedCategoryId = editingExpense.categoryId
            selectedSubcategory = editingExpense.subcategoryId
            // Map legacy payment methods if needed
            selectedPaymentMethod = when (editingExpense.paymentMethod) {
                "bKash / Nagad / UPI", "UPI" -> "UPI (GPay/PhonePe...)"
                else -> editingExpense.paymentMethod
            }
            displayDateText = toDisplayDate(editingExpense.expenseDate)
            displayTimeText = editingExpense.expenseTime.ifBlank { getCurrentDisplayTime() }
            notesText = editingExpense.notes ?: ""
            photoPath = editingExpense.photoPath
        } else {
            amountText = ""
            descriptionText = ""
            selectedCategoryId = activeCategories.firstOrNull()?.id ?: "cat_groceries"
            selectedSubcategory = null
            selectedPaymentMethod = "UPI (GPay/PhonePe...)"
            displayDateText = getTodayDisplayDate()
            displayTimeText = getCurrentDisplayTime()
            notesText = ""
            photoPath = null
        }
        photoStatusMessage = null
        isPhotoStatusError = false
        categoryFilterText = ""
        errorText = ""
    }

    LaunchedEffect(activeCategories) {
        if (selectedCategoryId.isBlank()) {
            selectedCategoryId = editingExpense?.categoryId ?: activeCategories.firstOrNull()?.id ?: "cat_groceries"
        }
    }

    val selectedCategoryObj = activeCategories.find { it.id == selectedCategoryId }
    val availableSubcategories = remember(selectedCategoryObj) {
        selectedCategoryObj?.subcategoriesJson?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    }

    val filteredCategories = remember(activeCategories, categoryFilterText) {
        if (categoryFilterText.isBlank()) {
            activeCategories
        } else {
            val q = categoryFilterText.trim().lowercase()
            activeCategories.filter {
                it.name.lowercase().contains(q) || it.nameBn.lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, DialogCardBorder, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = DialogBg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // ==========================================
                // 1. HEADER ROW
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Badge with ₹ currency icon
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MintBadgeBg)
                                .border(1.dp, MintGreen.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currencySymbol,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = MintGreen
                            )
                        }

                        Column {
                            Text(
                                text = if (editingExpense != null) "Edit Expense" else "Add Expense",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Record exact payment details & category",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenAiVoice != null && editingExpense == null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(MintGreen, Color(0xFF06B6D4))
                                        )
                                    )
                                    .clickable {
                                        onClose()
                                        onOpenAiVoice()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("add_expense_ai_voice_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "AI Voice Entry",
                                    tint = Color(0xFF062322),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "AI",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF062322)
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_expense_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // ==========================================
                // 2. AMOUNT SECTION
                // ==========================================
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AMOUNT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = " *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AsteriskRed
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Amount Large Input Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currencySymbol,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = MintGreen,
                            modifier = Modifier.padding(end = 12.dp)
                        )

                        BasicTextField(
                            value = amountText,
                            onValueChange = { input ->
                                // Allow only valid numeric decimal input
                                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    amountText = input
                                    errorText = ""
                                }
                            },
                            textStyle = TextStyle(
                                color = TextWhite,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(MintGreen),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            decorationBox = { innerTextField ->
                                if (amountText.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPlaceholder
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_amount_input")
                        )
                    }
                }

                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = AsteriskRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                // Quick add chips
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Quick add:",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickAmounts.take(4).forEach { q ->
                            QuickAddChip(
                                label = "+$currencySymbol$q",
                                onClick = {
                                    val cur = amountText.toDoubleOrNull() ?: 0.0
                                    val next = cur + q
                                    amountText = if (next % 1.0 == 0.0) next.toInt().toString() else "%.2f".format(Locale.US, next)
                                    errorText = ""
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickAmounts.drop(4).forEach { q ->
                        QuickAddChip(
                            label = "+$currencySymbol$q",
                            onClick = {
                                val cur = amountText.toDoubleOrNull() ?: 0.0
                                val next = cur + q
                                amountText = if (next % 1.0 == 0.0) next.toInt().toString() else "%.2f".format(Locale.US, next)
                                errorText = ""
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 3. DESCRIPTION SECTION
                // ==========================================
                Text(
                    text = "DESCRIPTION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = descriptionText,
                        onValueChange = { descriptionText = it },
                        textStyle = TextStyle(
                            color = TextWhite,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(MintGreen),
                        singleLine = true,
                        decorationBox = { innerTextField ->
                            if (descriptionText.isEmpty()) {
                                Text(
                                    text = "e.g. Vegetables, Grocery at D-Mart, Petrol, Swiggy",
                                    fontSize = 13.sp,
                                    color = TextPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_description_input")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 4. CATEGORY SECTION WITH FILTER & 2-COL GRID
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CATEGORY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = " *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AsteriskRed
                        )
                    }

                    Text(
                        text = "+ Add Category",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MintGreen,
                        modifier = Modifier
                            .clickable {
                                if (onOpenAddCategory != null) {
                                    onOpenAddCategory()
                                } else {
                                    showQuickCategoryDialog = true
                                }
                            }
                            .testTag("add_custom_category_button")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Filter Categories Search Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = TextPlaceholder,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = categoryFilterText,
                            onValueChange = { categoryFilterText = it },
                            textStyle = TextStyle(
                                color = TextWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(MintGreen),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                if (categoryFilterText.isEmpty()) {
                                    Text(
                                        text = "Filter categories...",
                                        fontSize = 13.sp,
                                        color = TextPlaceholder
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2-Column Categories Grid
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chunked = filteredCategories.chunked(2)
                    chunked.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { cat ->
                                val isSelected = selectedCategoryId == cat.id
                                CategoryGridCard(
                                    category = cat,
                                    isSelected = isSelected,
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        selectedSubcategory = null
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            // If pair only has 1 item, fill space
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 5. SUBCATEGORY (OPTIONAL) SECTION
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUBCATEGORY (OPTIONAL)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = "+ Custom subcategory",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { showCustomSubcategoryDialog = true }
                            .testTag("add_custom_subcategory_trigger")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(InputBg)
                            .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                            .clickable { isSubcategoryDropdownOpen = true }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedSubcategory ?: "-- No specific subcategory --",
                                fontSize = 13.5.sp,
                                color = if (selectedSubcategory != null) TextWhite else TextPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Dropdown",
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isSubcategoryDropdownOpen,
                        onDismissRequest = { isSubcategoryDropdownOpen = false },
                        modifier = Modifier
                            .background(DialogBg)
                            .border(1.dp, DialogCardBorder, RoundedCornerShape(8.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("-- No specific subcategory --", color = TextPlaceholder, fontSize = 13.sp) },
                            onClick = {
                                selectedSubcategory = null
                                isSubcategoryDropdownOpen = false
                            }
                        )
                        availableSubcategories.forEach { sub ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sub,
                                        color = if (selectedSubcategory == sub) MintGreen else TextWhite,
                                        fontWeight = if (selectedSubcategory == sub) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    selectedSubcategory = sub
                                    isSubcategoryDropdownOpen = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 6. DATE SECTION
                // ==========================================
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DATE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = " *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AsteriskRed
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            val cal = Calendar.getInstance()
                            try {
                                val parts = displayDateText.split("/")
                                if (parts.size == 3) {
                                    val d = parts[0].toInt()
                                    val m = parts[1].toInt() - 1
                                    val y = parts[2].toInt()
                                    cal.set(y, m, d)
                                }
                            } catch (_: Exception) {}

                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    displayDateText = "%02d/%02d/%04d".format(Locale.US, d, m + 1, y)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayDateText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextWhite
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Pick Date",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 7. TIME SECTION
                // ==========================================
                Text(
                    text = "TIME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            val cal = Calendar.getInstance()
                            try {
                                val parts = displayTimeText.split(":")
                                if (parts.size == 2) {
                                    val h = parts[0].toInt()
                                    val min = parts[1].toInt()
                                    cal.set(Calendar.HOUR_OF_DAY, h)
                                    cal.set(Calendar.MINUTE, min)
                                }
                            } catch (_: Exception) {}

                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    displayTimeText = "%02d:%02d".format(Locale.US, h, min)
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayTimeText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextWhite
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Pick Time",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 8. PAYMENT METHOD (2-COL GRID)
                // ==========================================
                Text(
                    text = "PAYMENT METHOD",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paymentMethods.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { pm ->
                                val isSelected = selectedPaymentMethod == pm.name
                                PaymentMethodCard(
                                    option = pm,
                                    isSelected = isSelected,
                                    onClick = { selectedPaymentMethod = pm.name },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 9. NOTES (OPTIONAL) SECTION
                // ==========================================
                Text(
                    text = "NOTES (OPTIONAL)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InputBg)
                        .border(1.dp, InputBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    BasicTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        textStyle = TextStyle(
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(MintGreen),
                        decorationBox = { innerTextField ->
                            if (notesText.isEmpty()) {
                                Text(
                                    text = "Add bill invoice number, shop details, or additional notes...",
                                    fontSize = 13.sp,
                                    color = TextPlaceholder
                                )
                            }
                            innerTextField()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ==========================================
                // 9.5 RECEIPT / PHOTO ATTACHMENT
                // ==========================================
                Text(
                    text = if (isBn) "রসিদ / ফটো (ঐচ্ছিক)" else "RECEIPT / PHOTO (OPTIONAL)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (photoPath == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(InputBg)
                            .border(1.dp, PillBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !isCopyingPhoto) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag("upload_expense_photo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCopyingPhoto) {
                            CircularProgressIndicator(
                                color = MintGreen,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MintBadgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Upload Photo",
                                        tint = MintGreen,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isBn) "ফটো / রসিদ আপলোড করুন" else "Upload Receipt or Photo",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextWhite
                                    )
                                    Text(
                                        text = if (isBn) "গ্যালারি থেকে বিল বা খরচের ছবি সিলেক্ট করুন"
                                        else "Tap to attach bill or expense photo from gallery",
                                        fontSize = 11.sp,
                                        color = TextPlaceholder
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ItemCardBg)
                            .border(1.dp, MintGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = File(photoPath!!),
                                contentDescription = "Receipt Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, DialogCardBorder, RoundedCornerShape(10.dp))
                                    .clickable { onViewPhoto?.invoke(photoPath!!) }
                                    .testTag("expense_photo_thumbnail")
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "ফটো যুক্ত হয়েছে" else "Receipt Photo Attached",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = if (isBn) "বড় করে দেখতে ছবির ওপর চাপুন" else "Tap thumbnail to view full size",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }

                            IconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = "Change Photo",
                                    tint = MintGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    photoPath = null
                                    photoStatusMessage = null
                                    isPhotoStatusError = false
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("remove_expense_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Photo",
                                    tint = AsteriskRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (onAiScanReceipt != null) {
                            OutlinedButton(
                                onClick = {
                                    val path = photoPath ?: return@OutlinedButton
                                    scope.launch {
                                        isScanningReceipt = true
                                        photoStatusMessage = null
                                        isPhotoStatusError = false
                                        val res = onAiScanReceipt(path)
                                        isScanningReceipt = false
                                        res.fold(
                                            onSuccess = { parsed ->
                                                amountText = if (parsed.amount % 1.0 == 0.0) {
                                                    parsed.amount.toInt().toString()
                                                } else {
                                                    parsed.amount.toString()
                                                }
                                                descriptionText = parsed.description
                                                selectedCategoryId = parsed.categoryId
                                                selectedSubcategory = parsed.subcategory
                                                selectedPaymentMethod = parsed.paymentMethod
                                                if (!parsed.notes.isNullOrBlank()) {
                                                    notesText = parsed.notes
                                                }
                                                isPhotoStatusError = false
                                                photoStatusMessage = if (isBn) "AI রসিদ থেকে তথ্য পূরণ করেছে" else "Auto-filled from receipt via AI"
                                            },
                                            onFailure = { err ->
                                                isPhotoStatusError = true
                                                photoStatusMessage = err.localizedMessage ?: "Receipt scan failed"
                                            }
                                        )
                                    }
                                },
                                enabled = !isScanningReceipt,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .testTag("ai_scan_receipt_button")
                            ) {
                                if (isScanningReceipt) {
                                    CircularProgressIndicator(
                                        color = MintGreen,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) "AI রসিদ পড়ছে..." else "Scanning receipt...",
                                        fontSize = 12.sp,
                                        color = MintGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MintGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "AI দিয়ে রসিদ স্ক্যান করুন" else "AI Auto-Fill from Photo",
                                        fontSize = 12.sp,
                                        color = MintGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (photoStatusMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = photoStatusMessage!!,
                        fontSize = 11.5.sp,
                        color = if (isPhotoStatusError) AsteriskRed else MintGreen
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ==========================================
                // 10. BOTTOM ACTIONS (Cancel & Save Expense)
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("cancel_expense_button")
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull()
                            if (amount == null || amount <= 0.0) {
                                errorText = "Please enter a valid expense amount"
                                return@Button
                            }
                            if (selectedCategoryId.isBlank()) {
                                errorText = "Please select a category"
                                return@Button
                            }

                            val isoDate = toIsoDate(displayDateText)
                            val finalDescription = descriptionText.ifBlank {
                                selectedCategoryObj?.name ?: "Daily Expense"
                            }

                            onSave(
                                amount,
                                selectedCategoryId,
                                selectedSubcategory,
                                finalDescription,
                                isoDate,
                                displayTimeText,
                                selectedPaymentMethod,
                                notesText.ifBlank { null },
                                photoPath,
                                editingExpense?.id
                            )
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("save_expense_button")
                    ) {
                        Text(
                            text = if (editingExpense != null) "Update Expense" else "Save Expense",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    // Inline Dialog for Custom Subcategory
    if (showCustomSubcategoryDialog) {
        Dialog(onDismissRequest = { showCustomSubcategoryDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, DialogCardBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DialogBg)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Add Custom Subcategory",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customSubcategoryInput,
                        onValueChange = { customSubcategoryInput = it },
                        placeholder = { Text("e.g. Milk, Diesel, Sweets", color = TextPlaceholder) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedContainerColor = InputBg,
                            unfocusedContainerColor = InputBg,
                            focusedIndicatorColor = MintGreen,
                            unfocusedIndicatorColor = InputBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCustomSubcategoryDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = customSubcategoryInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    selectedSubcategory = trimmed
                                    customSubcategoryInput = ""
                                    showCustomSubcategoryDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                        ) {
                            Text("Select", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Inline Quick Category Add fallback
    if (showQuickCategoryDialog) {
        Dialog(onDismissRequest = { showQuickCategoryDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, DialogCardBorder, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DialogBg)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Quick Add Category",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = quickCategoryNameInput,
                        onValueChange = { quickCategoryNameInput = it },
                        placeholder = { Text("Category Name (e.g. Gym & Fitness)", color = TextPlaceholder) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedContainerColor = InputBg,
                            unfocusedContainerColor = InputBg,
                            focusedIndicatorColor = MintGreen,
                            unfocusedIndicatorColor = InputBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showQuickCategoryDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = quickCategoryNameInput.trim()
                                if (trimmed.isNotEmpty()) {
                                    quickCategoryNameInput = ""
                                    showQuickCategoryDialog = false
                                    onOpenAddCategory?.invoke()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintGreen)
                        ) {
                            Text("Open Editor", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// COMPONENT: Quick Add Chip
// ==========================================
@Composable
private fun QuickAddChip(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PillBg)
            .border(1.dp, PillBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFCBD5E1)
        )
    }
}

// ==========================================
// COMPONENT: Category Grid Card
// ==========================================
@Composable
private fun CategoryGridCard(
    category: CategoryEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = try {
        Color(android.graphics.Color.parseColor(category.colorHex))
    } catch (_: Exception) {
        MintGreen
    }

    val iconVector = resolveCategoryIcon(category.id, category.icon)

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) SelectedGreenBg else ItemCardBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MintGreen else DialogCardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Colored icon box
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(catColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = category.name,
                    tint = catColor,
                    modifier = Modifier.size(17.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = category.name,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MintGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ==========================================
// COMPONENT: Payment Method Card
// ==========================================
private data class PaymentMethodOption(
    val name: String,
    val icon: ImageVector
)

@Composable
private fun PaymentMethodCard(
    option: PaymentMethodOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) SelectedGreenBg else ItemCardBg)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MintGreen else DialogCardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = option.name,
                tint = if (isSelected) MintGreen else TextMuted,
                modifier = Modifier.size(17.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = option.name,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MintGreen else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// HELPER: Date & Time Conversions
// ==========================================
private fun getTodayDisplayDate(): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
    return sdf.format(Date())
}

private fun getCurrentDisplayTime(): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.US)
    return sdf.format(Date())
}

private fun toDisplayDate(isoDate: String): String {
    return try {
        if (isoDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val sdfDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            val d = sdfIso.parse(isoDate)
            if (d != null) sdfDisplay.format(d) else isoDate
        } else {
            isoDate
        }
    } catch (_: Exception) {
        isoDate
    }
}

private fun toIsoDate(displayDate: String): String {
    return try {
        if (displayDate.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) {
            val sdfDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.US)
            val sdfIso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = sdfDisplay.parse(displayDate)
            if (d != null) sdfIso.format(d) else displayDate
        } else {
            displayDate
        }
    } catch (_: Exception) {
        displayDate
    }
}

// ==========================================
// HELPER: Resolve Category Icons
// ==========================================
private fun resolveCategoryIcon(catId: String, iconKey: String?): ImageVector {
    return when (catId) {
        "cat_groceries" -> Icons.Default.ShoppingCart
        "cat_food" -> Icons.Default.Restaurant
        "cat_dairy" -> Icons.Default.LocalDrink
        "cat_fuel" -> Icons.Default.LocalGasStation
        "cat_bills" -> Icons.Default.FlashOn
        "cat_shopping" -> Icons.Default.ShoppingBag
        "cat_healthcare" -> Icons.Default.Favorite
        "cat_education" -> Icons.Default.School
        "cat_home" -> Icons.Default.Home
        "cat_travel" -> Icons.Default.Flight
        "cat_family" -> Icons.Default.People
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
            "milk", "localdrink" -> Icons.Default.LocalDrink
            "utensilscrossed", "restaurant", "food" -> Icons.Default.Restaurant
            "fuel", "gas" -> Icons.Default.LocalGasStation
            "zap", "bolt", "flash" -> Icons.Default.FlashOn
            "shoppingbag" -> Icons.Default.ShoppingBag
            "heartpulse", "favorite" -> Icons.Default.Favorite
            "graduationcap", "school" -> Icons.Default.School
            "home" -> Icons.Default.Home
            "film", "movie" -> Icons.Default.Movie
            "plane", "flight" -> Icons.Default.Flight
            "users", "people" -> Icons.Default.People
            else -> Icons.Default.Circle
        }
    }
}
