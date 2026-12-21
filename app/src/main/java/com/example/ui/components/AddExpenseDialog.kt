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
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val AddExpDialogShape28 = RoundedCornerShape(28.dp)
private val AddExpDialogShape24 = RoundedCornerShape(24.dp)
private val AddExpInsetShape16 = RoundedCornerShape(16.dp)
private val AddExpInsetShape14 = RoundedCornerShape(14.dp)
private val AddExpPillShape14 = RoundedCornerShape(14.dp)
private val AddExpThumbShape12 = RoundedCornerShape(12.dp)
private val AddExpIconShape14 = RoundedCornerShape(14.dp)
private val AddExpIconShape11 = RoundedCornerShape(11.dp)
private val AddExpCardIconShape9 = RoundedCornerShape(9.dp)
private val AddExpBadgeShape6 = RoundedCornerShape(6.dp)

private val ADD_EXP_QUICK_AMOUNTS_TOP = listOf(50, 100, 200, 500)
private val ADD_EXP_QUICK_AMOUNTS_BOTTOM = listOf(1000, 2000, 5000)

private val ADD_EXP_PAYMENT_METHODS = listOf(
    PaymentMethodOption("UPI (GPay/PhonePe...)", Icons.Default.PhoneAndroid),
    PaymentMethodOption("Cash", Icons.Default.Payments),
    PaymentMethodOption("Debit Card", Icons.Default.CreditCard),
    PaymentMethodOption("Credit Card", Icons.Default.CreditCard),
    PaymentMethodOption("Bank Transfer", Icons.Default.AccountBalance),
    PaymentMethodOption("Other", Icons.Default.LocalOffer)
)
private val ADD_EXP_PAYMENT_CHUNKS = ADD_EXP_PAYMENT_METHODS.chunked(2)

private fun formatAddExpAmount(next: Double): String {
    return if (next % 1.0 == 0.0) {
        next.toInt().toString()
    } else {
        val cents = (next * 100.0).roundToInt()
        val whole = cents / 100
        val frac = cents % 100
        "$whole.${frac.toString().padStart(2, '0')}"
    }
}

private fun formatAddExpDate(day: Int, monthZeroBased: Int, year: Int): String {
    return "${day.toString().padStart(2, '0')}/${(monthZeroBased + 1).toString().padStart(2, '0')}/${year.toString().padStart(4, '0')}"
}

private fun formatAddExpTime(hour: Int, minute: Int): String {
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

private data class ExpenseDialogPalette(
    val dialogBg: Color,
    val dialogCardBorder: Color,
    val inputBg: Color,
    val inputBorder: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val itemCardBg: Color,
    val mintGreen: Color,
    val mintBadgeBg: Color,
    val selectedGreenBg: Color,
    val textWhite: Color,
    val textMuted: Color,
    val textPlaceholder: Color,
    val asteriskRed: Color,
    val chipText: Color,
    val cardText: Color
)

private fun rememberExpenseDialogPalette(isDarkMode: Boolean): ExpenseDialogPalette {
    return if (isDarkMode) {
        ExpenseDialogPalette(
            dialogBg = Color(0xFF0D1016),
            dialogCardBorder = Color(0xFF1C212B),
            inputBg = Color(0xFF06080C),
            inputBorder = Color(0xFF1C212B),
            pillBg = Color(0xFF141820),
            pillBorder = Color(0xFF232936),
            itemCardBg = Color(0xFF080A0E),
            mintGreen = Color(0xFF10B981),
            mintBadgeBg = Color(0xFF062A24),
            selectedGreenBg = Color(0xFF062820),
            textWhite = Color(0xFFF8FAFC),
            textMuted = Color(0xFF94A3B8),
            textPlaceholder = Color(0xFF64748B),
            asteriskRed = Color(0xFFEF4444),
            chipText = Color(0xFFCBD5E1),
            cardText = Color(0xFFE2E8F0)
        )
    } else {
        ExpenseDialogPalette(
            dialogBg = Color.White,
            dialogCardBorder = Color(0xFFE2E8F0),
            inputBg = Color(0xFFF8FAFC),
            inputBorder = Color(0xFFCBD5E1),
            pillBg = Color(0xFFF1F5F9),
            pillBorder = Color(0xFFE2E8F0),
            itemCardBg = Color(0xFFF8FAFC),
            mintGreen = Color(0xFF047857),
            mintBadgeBg = Color(0xFFD1FAE5),
            selectedGreenBg = Color(0xFFECFDF5),
            textWhite = Color(0xFF0F172A),
            textMuted = Color(0xFF64748B),
            textPlaceholder = Color(0xFF94A3B8),
            asteriskRed = Color(0xFFE11D48),
            chipText = Color(0xFF334155),
            cardText = Color(0xFF1E293B)
        )
    }
}

@Composable
fun AddExpenseDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean = true,
    editingExpense: ExpenseEntity?,
    onOpenAddCategory: (() -> Unit)? = null,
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

    val palette = remember(isDarkMode) { rememberExpenseDialogPalette(isDarkMode) }
    val DialogBg = palette.dialogBg
    val DialogCardBorder = palette.dialogCardBorder
    val InputBg = palette.inputBg
    val InputBorder = palette.inputBorder
    val PillBorder = palette.pillBorder
    val ItemCardBg = palette.itemCardBg
    val MintGreen = palette.mintGreen
    val MintBadgeBg = palette.mintBadgeBg
    val TextWhite = palette.textWhite
    val TextMuted = palette.textMuted
    val TextPlaceholder = palette.textPlaceholder
    val AsteriskRed = palette.asteriskRed

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = language == "bn"

    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var isCategoryManuallySelected by remember { mutableStateOf(false) }
    var wasAutoSelected by remember { mutableStateOf(false) }
    var categoryFilterText by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("UPI (GPay/PhonePe...)") }
    var displayDateText by remember { mutableStateOf(getTodayDisplayDate()) }
    var displayTimeText by remember { mutableStateOf(getCurrentDisplayTime()) }
    var notesText by remember { mutableStateOf("") }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var isCopyingPhoto by remember { mutableStateOf(false) }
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
                "Card" -> "Debit Card"
                else -> editingExpense.paymentMethod
            }
            displayDateText = toDisplayDate(editingExpense.expenseDate)
            displayTimeText = editingExpense.expenseTime.ifBlank { getCurrentDisplayTime() }
            notesText = editingExpense.notes ?: ""
            photoPath = editingExpense.photoPath
            isCategoryManuallySelected = true
            wasAutoSelected = false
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
            isCategoryManuallySelected = false
            wasAutoSelected = false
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

    LaunchedEffect(isOpen, descriptionText, activeCategories, isCategoryManuallySelected, editingExpense) {
        if (!isOpen || isCategoryManuallySelected) return@LaunchedEffect
        val snapshot = descriptionText
        if (snapshot.trim().length < 2) {
            if (snapshot.isBlank() && editingExpense == null) {
                wasAutoSelected = false
            }
            return@LaunchedEffect
        }
        delay(75L)
        val match = withContext(Dispatchers.Default) {
            detectCategoryFromDescription(snapshot, activeCategories)
        }
        if (match != null && !isCategoryManuallySelected) {
            if (selectedCategoryId != match.categoryId) {
                selectedCategoryId = match.categoryId
                selectedSubcategory = match.subcategory
            } else if (match.subcategory != null) {
                selectedSubcategory = match.subcategory
            }
            wasAutoSelected = true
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

    val chunkedCategories = remember(filteredCategories) { filteredCategories.chunked(2) }
    val onQuickAmountClick = remember {
        { q: Int ->
            val cur = amountText.toDoubleOrNull() ?: 0.0
            amountText = formatAddExpAmount(cur + q)
            errorText = ""
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .graphicsLayer()
                .liquidGlassDialog(
                    isDarkMode = isDarkMode,
                    shape = AddExpDialogShape28,
                    accentTint = MintPrimary
                )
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Badge with ₹ currency icon
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, AddExpIconShape14),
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

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .liquidGlassPill(isDarkMode, CircleShape)
                            .clickable(onClick = onClose)
                            .testTag("close_expense_dialog_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextMuted,
                            modifier = Modifier.size(19.dp)
                        )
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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape16, accentTint = MintPrimary)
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
                                if (input.isEmpty() || input.matches(ADD_EXP_AMOUNT_REGEX)) {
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

                // Quick add chips (isolated composable so typing skips recomposing chips)
                Spacer(modifier = Modifier.height(10.dp))
                AddExpenseQuickAmountsSection(
                    currencySymbol = currencySymbol,
                    palette = palette,
                    isDarkMode = isDarkMode,
                    onQuickAdd = onQuickAmountClick
                )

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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape14)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = descriptionText,
                        onValueChange = { newText ->
                            descriptionText = newText
                            if (newText.isBlank() && editingExpense == null) {
                                isCategoryManuallySelected = false
                                wasAutoSelected = false
                            }
                        },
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
                        if (wasAutoSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "অটো" else "AUTO",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MintGreen,
                                modifier = Modifier
                                    .clip(AddExpBadgeShape6)
                                    .background(MintBadgeBg)
                                    .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                    .testTag("category_auto_selected_badge")
                            )
                        }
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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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

                // 2-Column Categories Grid (isolated composable skips recomposition during text typing)
                val onSelectCategory = remember {
                    { catId: String ->
                        selectedCategoryId = catId
                        selectedSubcategory = null
                        isCategoryManuallySelected = true
                        wasAutoSelected = false
                    }
                }
                AddExpenseCategoryGrid(
                    chunkedCategories = chunkedCategories,
                    selectedCategoryId = selectedCategoryId,
                    palette = palette,
                    isDarkMode = isDarkMode,
                    onSelectCategory = onSelectCategory
                )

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
                            .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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
                            .background(liquidGlassDropdownBg(isDarkMode))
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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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
                                    displayDateText = formatAddExpDate(d, m, y)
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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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
                                    displayTimeText = formatAddExpTime(h, min)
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

                val onSelectPayment = remember { { pmName: String -> selectedPaymentMethod = pmName } }
                AddExpensePaymentGrid(
                    selectedPaymentMethod = selectedPaymentMethod,
                    palette = palette,
                    isDarkMode = isDarkMode,
                    onSelectPayment = onSelectPayment
                )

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
                        .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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
                            .liquidGlassInset(isDarkMode, AddExpInsetShape14)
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
                                        .size(36.dp)
                                        .liquidGlassIconBox(isDarkMode, MintPrimary, AddExpIconShape11),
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
                            .liquidGlassInset(isDarkMode, AddExpInsetShape16, accentTint = MintPrimary)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val activePhotoPath = photoPath
                        if (activePhotoPath != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = File(activePhotoPath),
                                    contentDescription = "Receipt Thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(AddExpThumbShape12)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), AddExpThumbShape12)
                                        .clickable { onViewPhoto?.invoke(activePhotoPath) }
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

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .liquidGlassPill(isDarkMode, CircleShape, isSelected = true, accentColor = MintPrimary)
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = "Change Photo",
                                    tint = MintGreen,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .liquidGlassPill(isDarkMode, CircleShape, isSelected = true, accentColor = AsteriskRed)
                                    .clickable {
                                        photoPath = null
                                        photoStatusMessage = null
                                        isPhotoStatusError = false
                                    }
                                    .testTag("remove_expense_photo_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Photo",
                                    tint = AsteriskRed,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        }
                    }
                }

                val currentPhotoStatus = photoStatusMessage
                if (currentPhotoStatus != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentPhotoStatus,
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
                    Box(
                        modifier = Modifier
                            .liquidGlassPill(isDarkMode, AddExpPillShape14)
                            .clickable(onClick = onClose)
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                            .testTag("cancel_expense_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .liquidGlassButton(isDarkMode, AddExpPillShape14, MintPrimary)
                            .clickable {
                                val amount = amountText.toDoubleOrNull()
                                if (amount == null || amount <= 0.0) {
                                    errorText = "Please enter a valid expense amount"
                                    return@clickable
                                }
                                if (selectedCategoryId.isBlank()) {
                                    errorText = "Please select a category"
                                    return@clickable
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
                            }
                            .padding(horizontal = 20.dp)
                            .testTag("save_expense_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (editingExpense != null) "Update Expense" else "Save Expense",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062322)
                        )
                    }
                }
            }
        }
    }

    // Inline Dialog for Custom Subcategory
    if (showCustomSubcategoryDialog) {
        Dialog(
            onDismissRequest = { showCustomSubcategoryDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .graphicsLayer()
                    .liquidGlassDialog(isDarkMode, AddExpDialogShape24, MintPrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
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
                        placeholder = { Text("e.g. Milk, Diesel, Sweets") },
                        singleLine = true,
                        shape = AddExpInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .liquidGlassPill(isDarkMode, AddExpThumbShape12)
                                .clickable { showCustomSubcategoryDialog = false }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Cancel", color = TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .liquidGlassButton(isDarkMode, AddExpThumbShape12, MintPrimary)
                                .clickable {
                                    val trimmed = customSubcategoryInput.trim()
                                    if (trimmed.isNotEmpty()) {
                                        selectedSubcategory = trimmed
                                        customSubcategoryInput = ""
                                        showCustomSubcategoryDialog = false
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("Select", fontWeight = FontWeight.Bold, color = Color(0xFF062322), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    // Inline Quick Category Add fallback
    if (showQuickCategoryDialog) {
        Dialog(
            onDismissRequest = { showQuickCategoryDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .graphicsLayer()
                    .liquidGlassDialog(isDarkMode, AddExpDialogShape24, MintPrimary)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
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
                        placeholder = { Text("Category Name (e.g. Gym & Fitness)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .liquidGlassPill(isDarkMode, RoundedCornerShape(12.dp))
                                .clickable { showQuickCategoryDialog = false }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Cancel", color = TextMuted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .liquidGlassButton(isDarkMode, RoundedCornerShape(12.dp), MintPrimary)
                                .clickable {
                                    val trimmed = quickCategoryNameInput.trim()
                                    if (trimmed.isNotEmpty()) {
                                        quickCategoryNameInput = ""
                                        showQuickCategoryDialog = false
                                        onOpenAddCategory?.invoke()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("Open Editor", fontWeight = FontWeight.Bold, color = Color(0xFF062322), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddExpenseQuickAmountsSection(
    currencySymbol: String,
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onQuickAdd: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Quick add:",
                fontSize = 12.sp,
                color = palette.textMuted,
                modifier = Modifier.padding(end = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ADD_EXP_QUICK_AMOUNTS_TOP.forEach { q ->
                    val onChipClick = remember(onQuickAdd, q) { { onQuickAdd(q) } }
                    QuickAddChip(
                        label = "+$currencySymbol$q",
                        palette = palette,
                        isDarkMode = isDarkMode,
                        onClick = onChipClick
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ADD_EXP_QUICK_AMOUNTS_BOTTOM.forEach { q ->
                val onChipClick = remember(onQuickAdd, q) { { onQuickAdd(q) } }
                QuickAddChip(
                    label = "+$currencySymbol$q",
                    palette = palette,
                    isDarkMode = isDarkMode,
                    onClick = onChipClick
                )
            }
        }
    }
}

@Composable
private fun AddExpenseCategoryGrid(
    chunkedCategories: List<List<CategoryEntity>>,
    selectedCategoryId: String,
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onSelectCategory: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chunkedCategories.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { cat ->
                    CategoryGridCard(
                        category = cat,
                        isSelected = selectedCategoryId == cat.id,
                        palette = palette,
                        isDarkMode = isDarkMode,
                        onSelect = onSelectCategory,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AddExpensePaymentGrid(
    selectedPaymentMethod: String,
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onSelectPayment: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ADD_EXP_PAYMENT_CHUNKS.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { pm ->
                    PaymentMethodCard(
                        option = pm,
                        isSelected = selectedPaymentMethod == pm.name,
                        palette = palette,
                        isDarkMode = isDarkMode,
                        onSelect = onSelectPayment,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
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
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .liquidGlassPill(isDarkMode, AddExpPillShape14)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.chipText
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
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = remember(category.colorHex, palette.mintGreen) {
        AppFormatters.parseColorHexCached(category.colorHex, palette.mintGreen)
    }

    val iconVector = resolveCategoryIcon(category.id, category.icon)
    val onCardClick = remember(onSelect, category.id) { { onSelect(category.id) } }

    Box(
        modifier = modifier
            .height(48.dp)
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = AddExpPillShape14,
                isSelected = isSelected,
                accentColor = MintPrimary
            )
            .clickable(onClick = onCardClick)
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
                    .liquidGlassIconBox(isDarkMode, catColor, AddExpCardIconShape9),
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
                color = if (isSelected) palette.textWhite else palette.cardText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = palette.mintGreen,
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
    palette: ExpenseDialogPalette,
    isDarkMode: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val onCardClick = remember(onSelect, option.name) { { onSelect(option.name) } }
    Box(
        modifier = modifier
            .height(46.dp)
            .liquidGlassPill(
                isDarkMode = isDarkMode,
                shape = AddExpPillShape14,
                isSelected = isSelected,
                accentColor = MintPrimary
            )
            .clickable(onClick = onCardClick)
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
                tint = if (isSelected) palette.mintGreen else palette.textMuted,
                modifier = Modifier.size(17.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = option.name,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) palette.mintGreen else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// HELPER: Date & Time Conversions
// ==========================================
private val ADD_EXP_AMOUNT_REGEX = Regex("^\\d*\\.?\\d*$")
private val ADD_EXP_TOKEN_SPLIT_REGEX = Regex("[\\s,.;:!?()\\-/&+]+")
private val ADD_EXP_SUBCAT_SPLIT_REGEX = Regex("[\\s&/]+")
private val ADD_EXP_SUBCAT_STOPWORDS = setOf("and", "other", "bill", "bills", "items", "expenses", "products")

private fun getTodayDisplayDate(): String =
    AppFormatters.formatIsoYmdToDdMmYyyy(AppFormatters.getTodayDate())

private fun getCurrentDisplayTime(): String =
    AppFormatters.getCurrentTime()

private fun toDisplayDate(isoDate: String): String =
    AppFormatters.formatIsoYmdToDdMmYyyy(isoDate)

private fun toIsoDate(displayDate: String): String =
    AppFormatters.formatDdMmYyyyToIsoYmd(displayDate)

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
        "cat_dokan" -> Icons.Default.Store
        else -> when (iconKey?.lowercase()) {
            "shoppingcart" -> Icons.Default.ShoppingCart
            "store", "shop", "dokan", "storefront" -> Icons.Default.Store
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

private data class AutoCategoryMatch(
    val categoryId: String,
    val subcategory: String? = null
)

private val ADD_EXP_KEYWORD_RULES: List<Pair<String, List<String>>> = listOf(
    "cat_dairy" to listOf(
        "milk", "amul", "dairy", "curd", "dahi", "paneer", "butter", "cheese", "ghee",
        "lassi", "chaas", "chhana", "doi", "dudh", "doodh", "makhan",
        "দুধ", "দই", "ছানা", "মাখন", "পনির", "ঘি",
        "दूध", "दही", "पनीर", "मक्खन"
    ),
    "cat_food" to listOf(
        "swiggy", "zomato", "biryani", "biriyani", "tea", "chai", "cha", "coffee", "cafe",
        "pizza", "burger", "momo", "chowmein", "noodles", "samosa", "kachori", "fuchka",
        "panipuri", "snacks", "snack", "nasta", "tiffin", "breakfast", "lunch", "dinner",
        "restaurant", "dhaba", "canteen", "ice cream", "cake", "sweet", "sweets", "mishti",
        "mithai", "biscuit", "bread", "roti", "paratha", "luchi", "bhat", "khana", "khabar",
        "cold drink", "juice", "water bottle", "paan", "singara", "chop", "food", "dining",
        "চা", "কফি", "নাস্তা", "খাবার", "দুপুরের খাবার", "রাতের খাবার", "বিরিয়ানি", "বিরিয়ানি",
        "হোটেল", "রেস্তোরাঁ", "মিষ্টি", "ফুচকা", "চাউমিন", "মোমো", "রুটি", "ভাত", "বিস্কুট",
        "টিফিন", "সিঙ্গারা", "চপ", "পরাটা", "লুচি", "কেক", "আইসক্রিম", "পাউরুটি", "চানাচুর",
        "चाय", "कॉफी", "नाश्ता", "खाना", "खाने", "मिठाई", "समोसा", "बिरयानी"
    ),
    "cat_groceries" to listOf(
        "vegetable", "vegetables", "veggies", "sabji", "sabzi", "sobji", "mandi",
        "fruit", "fruits", "fol", "phal", "grocery", "groceries", "dmart", "d-mart",
        "bigbasket", "blinkit", "zepto", "instamart", "jiomart", "ration", "bazar", "bazaar",
        "mudi", "rice", "chal", "chawal", "dal", "daal", "ata", "atta", "wheat", "flour",
        "maida", "mustard oil", "soybean oil", "cooking oil", "oil", "sugar", "chini",
        "salt", "namak", "lobon", "masala", "spice", "spices", "egg", "eggs", "dim", "anda",
        "fish", "mach", "machh", "chicken", "murgi", "mutton", "meat", "mangsho",
        "potato", "alu", "aloo", "onion", "peyaj", "pyaz", "garlic", "ginger", "tomato",
        "soap", "detergent", "surf", "harpic", "vim", "toothpaste", "shampoo", "household",
        "বাজার", "সবজি", "মুদি", "চাল", "ডাল", "মাছ", "মাংস", "মুরগি", "ফল", "ডিম", "আলু",
        "পেঁয়াজ", "পেঁয়াজ", "আদা", "রসুন", "মসলা", "লবণ", "চিনি", "আটা", "ময়দা", "ময়দা",
        "সরিষার তেল", "সয়াবিন তেল", "সাবান", "ডিটারজেন্ট",
        "सब्जी", "राशन", "बाजार", "चावल", "दाल", "फल", "अंडा", "आटा", "तेल"
    ),
    "cat_fuel" to listOf(
        "petrol", "diesel", "cng", "fuel", "indian oil", "hpcl", "bpcl", "pump",
        "ola", "uber", "rapido", "auto", "toto", "e-rickshaw", "rickshaw", "van",
        "taxi", "cab", "bus", "metro", "local train", "fare", "bhara", "vara", "kiraya",
        "parking", "toll", "fastag", "servicing", "puncture", "bike", "scooter",
        "car service", "engine oil", "tyre", "transport", "transportation",
        "পেট্রোল", "ডিজেল", "সিএনজি", "বাস", "অটো", "টোটো", "ভ্যান", "রিকশা", "মেট্রো",
        "ট্যাক্সি", "উবার", "বাইক", "ভাড়া", "ভাড়া", "যাতায়াত", "যাতায়াত", "টোল", "পার্কিং", "সার্ভিসিং",
        "पेट्रोल", "डीजल", "बस", "ऑटो", "रिक्शा", "किराया"
    ),
    "cat_bills" to listOf(
        "electricity", "electric", "power", "current", "bijli", "cesc", "wbsedcl", "discom",
        "water bill", "recharge", "jio", "airtel", "vi", "bsnl", "prepaid", "postpaid",
        "mobile bill", "phone bill", "wifi", "wi-fi", "broadband", "fiber", "internet",
        "dth", "tataplay", "tata sky", "dish", "cable", "lpg", "gas", "cylinder", "indane",
        "hp gas", "bharat gas", "utility", "emi", "kisti", "bill",
        "বিল", "বিদ্যুৎ", "কারেন্ট", "গ্যাস", "সিলিন্ডার", "জল বিল", "পানি বিল", "রিচার্জ",
        "মোবাইল", "ওয়াইফাই", "ওয়াইফাই", "ব্রডব্যান্ড", "ডিশ", "কেবল", "ইন্টারনেট", "ইএমআই", "কিস্তি",
        "बिजली", "गैस", "रिचार्ज", "वाईफाई", "बिल"
    ),
    "cat_home" to listOf(
        "rent", "house rent", "room rent", "flat rent", "basa", "maintenance", "society",
        "furniture", "bed", "chair", "table", "repair", "plumber", "electrician",
        "carpenter", "mistri", "paint", "hardware", "cleaning", "broom", "mop", "maid",
        "বাড়ি", "বাড়ি", "বাসা ভাড়া", "বাসা ভাড়া", "ঘর ভাড়া", "ঘর ভাড়া", "ফার্নিচার", "মেরামত", "মিস্ত্রি",
        "मकान", "घर"
    ),
    "cat_shopping" to listOf(
        "shopping", "amazon", "flipkart", "myntra", "meesho", "ajio", "nykaa", "fabindia",
        "clothes", "cloth", "shirt", "tshirt", "t-shirt", "pant", "jeans", "kurta", "saree",
        "sari", "dress", "jacket", "shoes", "shoe", "footwear", "sandal", "slipper", "chappal",
        "choti", "juta", "juto", "jama", "kapor", "electronics", "charger", "earphone",
        "headphone", "mobile cover", "watch", "bag", "sunglass", "glasses", "salon", "haircut",
        "barber", "grooming", "cosmetic", "perfume",
        "শপিং", "কেনাকাটা", "জামা", "পোশাক", "কাপড়", "কাপড়", "জুতা", "জুতো", "স্যান্ডেল",
        "শার্ট", "প্যান্ট", "গেঞ্জি", "শাড়ি", "শাড়ি", "ব্যাগ", "ঘড়ি", "ঘড়ি", "চশমা", "সেলুন", "চুল কাটা", "কসমেটিক",
        "शॉपिंग", "कपड़े", "जूते"
    ),
    "cat_healthcare" to listOf(
        "medicine", "medicines", "meds", "tablet", "syrup", "pharmacy", "apollo", "medplus",
        "1mg", "pharmeasy", "doctor", "dr", "clinic", "hospital", "nursing home", "checkup",
        "blood test", "lab", "pathology", "x-ray", "xray", "scan", "mri", "ultrasound",
        "dental", "dentist", "health", "medical", "oshudh", "osudh", "dawai",
        "ওষুধ", "ডাক্তার", "হাসপাতাল", "ক্লিনিক", "নার্সিং হোম", "চিকিৎসা", "ফার্মেসি",
        "ব্লাড টেস্ট", "এক্স-রে", "প্যাথলজি",
        "दवा", "डॉक्टर", "अस्पताल"
    ),
    "cat_education" to listOf(
        "school", "college", "tuition", "coaching", "fees", "fee", "exam", "book", "books",
        "notebook", "khata", "pen", "pencil", "stationery", "xerox", "print", "photocopy",
        "course", "udemy", "coursera", "class", "education", "boi", "kolom",
        "বই", "খাতা", "কলম", "স্কুল", "কলেজ", "টিউশন", "কোচিং", "কোর্স", "ফি", "জেরক্স",
        "किताब", "स्कूल", "कॉलेज", "ट्यूशन"
    ),
    "cat_entertainment" to listOf(
        "movie", "movies", "cinema", "pvr", "inox", "bookmyshow", "netflix", "prime",
        "hotstar", "spotify", "youtube premium", "ott", "subscription", "game", "gaming",
        "party", "outing", "picnic", "adda", "concert", "hobby",
        "সিনেমা", "মুভি", "গেম", "আড্ডা", "বিনোদন", "পার্টি", "সাবস্ক্রিপশন", "পিকনিক",
        "मूवी", "फिल्म", "गेम", "पार्टी"
    ),
    "cat_travel" to listOf(
        "flight", "flights", "airline", "indigo", "air india", "irctc", "train ticket",
        "train", "rail", "railway", "bus ticket", "redbus", "hotel", "resort", "oyo",
        "makemytrip", "goibibo", "tour", "trip", "vacation", "travel", "ticket",
        "ভ্রমণ", "ট্যুর", "টিকেট", "টিকিট", "ফ্লাইট", "ট্রেন", "ঘুরতে",
        "यात्रा", "टिकट", "टूर", "ट्रेन"
    ),
    "cat_family" to listOf(
        "family", "gift", "gifts", "birthday", "anniversary", "wedding", "biye", "puja",
        "pujo", "chanda", "donation", "charity", "temple", "mandir", "masjid",
        "mom", "dad", "ma", "baba", "wife", "parents", "pocket money", "personal",
        "পরিবার", "উপহার", "গিফট", "সাহায্য", "দান", "চাঁদা", "পুজো", "পূজা", "মা", "বাবা", "বিয়ে", "জন্মদিন",
        "परिवार", "उपहार", "गिफ्ट"
    )
)

private fun detectCategoryFromDescription(
    description: String,
    categories: List<CategoryEntity>
): AutoCategoryMatch? {
    val trimmed = description.trim()
    if (trimmed.length < 2 || categories.isEmpty()) return null
    val lower = trimmed.lowercase(Locale.ROOT)
    val tokens = lower.split(ADD_EXP_TOKEN_SPLIT_REGEX).filter { it.isNotBlank() }.toSet()
    val validById = categories.associateBy { it.id }

    fun matchesKeyword(kw: String): Boolean {
        val isAscii = kw.all { it.code < 128 }
        return if (isAscii && kw.length <= 4 && !kw.contains(' ')) {
            kw in tokens
        } else {
            kw in lower
        }
    }

    fun firstMatchingSubcategory(cat: CategoryEntity?): String? {
        if (cat == null) return null
        val subs = cat.subcategoriesJson.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return subs.firstOrNull { sub ->
            val subLower = sub.lowercase(Locale.ROOT)
            subLower in lower || subLower.split(ADD_EXP_SUBCAT_SPLIT_REGEX)
                .filter { it.length >= 3 && it !in ADD_EXP_SUBCAT_STOPWORDS }
                .any { matchesKeyword(it) }
        }
    }

    // 1. Direct match against user's category names or subcategory names (works for custom categories too)
    for (cat in categories) {
        if (cat.id == "cat_other") continue
        val directSub = firstMatchingSubcategory(cat)
        if (directSub != null) {
            return AutoCategoryMatch(cat.id, directSub)
        }
        val nameLower = cat.name.trim().lowercase(Locale.ROOT)
        val nameBnLower = cat.nameBn.trim().lowercase(Locale.ROOT)
        if ((nameLower.length >= 3 && nameLower in lower) ||
            (nameBnLower.length >= 2 && nameBnLower in lower)
        ) {
            return AutoCategoryMatch(cat.id, null)
        }
    }

    // 2. Multilingual keyword matching (English, Bengali, Hindi, Banglish, Hinglish, Brands)
    val matchedCatId = ADD_EXP_KEYWORD_RULES.firstOrNull { (_, keywords) ->
        keywords.any { matchesKeyword(it) }
    }?.first ?: return null

    val matchedCategory = validById[matchedCatId] ?: return null
    val inferredSub = firstMatchingSubcategory(matchedCategory) ?: inferSubcategoryHint(lower, matchedCategory)
    return AutoCategoryMatch(matchedCategory.id, inferredSub)
}

private fun containsAnySubstring(text: String, vararg needles: String): Boolean {
    for (needle in needles) {
        if (needle in text) return true
    }
    return false
}

private fun inferSubcategoryHint(lower: String, category: CategoryEntity): String? {
    val subs = category.subcategoriesJson.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (subs.isEmpty()) return null
    fun findSub(vararg targets: String): String? =
        subs.firstOrNull { s -> targets.any { t -> s.contains(t, ignoreCase = true) } }

    return when (category.id) {
        "cat_food" -> when {
            containsAnySubstring(lower, "tea", "chai", "coffee", "চা", "কফি", "चाय") -> findSub("Tea & Coffee")
            containsAnySubstring(lower, "swiggy", "zomato", "delivery") -> findSub("Food Delivery")
            containsAnySubstring(lower, "breakfast", "nasta", "নাস্তা", "টিফিন", "नाश्ता") -> findSub("Breakfast")
            containsAnySubstring(lower, "lunch", "দুপুর") -> findSub("Lunch")
            containsAnySubstring(lower, "dinner", "রাত") -> findSub("Dinner")
            containsAnySubstring(lower, "snack", "samosa", "fuchka", "momo", "সিঙ্গারা", "চপ", "ফুচকা", "মিষ্টি") -> findSub("Snacks")
            else -> null
        }
        "cat_groceries" -> when {
            containsAnySubstring(lower, "sabji", "sabzi", "sobji", "সবজি", "আলু", "পেঁয়াজ", "পেঁয়াজ", "सब्जी") -> findSub("Vegetables")
            containsAnySubstring(lower, "fruit", "ফল", "फल") -> findSub("Fruits")
            containsAnySubstring(lower, "rice", "dal", "ata", "atta", "চাল", "ডাল", "আটা", "चावल", "दाल") -> findSub("Rice")
            containsAnySubstring(lower, "dmart", "bigbasket", "blinkit", "zepto", "ration", "মুদি", "বাজার", "राशन") -> findSub("Grocery Shopping")
            else -> null
        }
        "cat_dairy" -> when {
            containsAnySubstring(lower, "milk", "amul", "dudh", "দুধ", "दूध") -> findSub("Milk")
            containsAnySubstring(lower, "curd", "dahi", "doi", "দই", "दही") -> findSub("Curd")
            containsAnySubstring(lower, "paneer", "পনির", "पनीर") -> findSub("Paneer")
            containsAnySubstring(lower, "butter", "cheese", "ghee", "মাখন", "ঘি", "मक्खन") -> findSub("Butter")
            else -> null
        }
        "cat_fuel" -> when {
            containsAnySubstring(lower, "petrol", "পেট্রোল", "पेट्रोल") -> findSub("Petrol")
            containsAnySubstring(lower, "diesel", "ডিজেল", "डीजल") -> findSub("Diesel")
            containsAnySubstring(lower, "cng", "সিএনজি") -> findSub("CNG")
            containsAnySubstring(lower, "ola", "uber", "auto", "taxi", "cab", "toto", "অটো", "টোটো", "ট্যাক্সি", "উবার", "ऑटो") -> findSub("Auto & Taxi")
            containsAnySubstring(lower, "bus", "train", "metro", "বাস", "ট্রেন", "মেট্রো", "बस") -> findSub("Bus & Train")
            containsAnySubstring(lower, "parking", "toll", "fastag", "টোল", "পার্কিং") -> findSub("Parking")
            containsAnySubstring(lower, "servicing", "puncture", "engine oil", "tyre", "সার্ভিসিং") -> findSub("Maintenance")
            else -> null
        }
        "cat_bills" -> when {
            containsAnySubstring(lower, "electric", "bijli", "cesc", "discom", "বিদ্যুৎ", "কারেন্ট", "बिजली") -> findSub("Electricity")
            containsAnySubstring(lower, "recharge", "jio", "airtel", "bsnl", "রিচার্জ", "रिचार्ज") -> findSub("Mobile Recharge")
            containsAnySubstring(lower, "wifi", "wi-fi", "broadband", "fiber", "internet", "ওয়াইফাই", "ওয়াইফাই", "ইন্টারনেট") -> findSub("Internet")
            containsAnySubstring(lower, "lpg", "gas", "cylinder", "indane", "গ্যাস", "সিলিন্ডার", "गैस") -> findSub("LPG Gas")
            containsAnySubstring(lower, "water", "জল বিল", "পানি বিল") -> findSub("Water Bill")
            else -> null
        }
        "cat_home" -> when {
            containsAnySubstring(lower, "rent", "ভাড়া", "ভাড়া", "মকান") -> findSub("House Rent")
            containsAnySubstring(lower, "repair", "plumber", "electrician", "mistri", "মেরামত", "মিস্ত্রি") -> findSub("Repairs")
            else -> null
        }
        "cat_healthcare" -> when {
            containsAnySubstring(lower, "medicine", "meds", "pharmacy", "apollo", "tablet", "oshudh", "ওষুধ", "ফার্মেসি", "दवा") -> findSub("Medicines")
            containsAnySubstring(lower, "doctor", "clinic", "ডাক্তার", "ক্লিনিক", "डॉक्टर") -> findSub("Doctor")
            containsAnySubstring(lower, "test", "lab", "pathology", "x-ray", "scan", "টেস্ট") -> findSub("Tests")
            containsAnySubstring(lower, "hospital", "হাসপাতাল", "अस्पताल") -> findSub("Hospital")
            else -> null
        }
        else -> null
    }
}

