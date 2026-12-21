package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.AppStrings

private val CatDialogShape24 = RoundedCornerShape(24.dp)
private val CatCardShape22 = RoundedCornerShape(22.dp)
private val CatBtnShape14 = RoundedCornerShape(14.dp)
private val CatPillShape12 = RoundedCornerShape(12.dp)
private val CatDialogBtnShape11 = RoundedCornerShape(11.dp)

@Immutable
private data class CategoryCardUiState(
    val category: CategoryEntity,
    val subcategories: List<String>,
    val txSummaryText: String,
    val subcategoriesHeaderText: String,
    val color: Color,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    expenses: List<ExpenseEntity> = emptyList(),
    currencySymbol: String = "₹",
    language: String = "en",
    onBack: () -> Unit = {},
    onOpenAddCategory: () -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    onArchiveCategory: (String, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    isDarkMode: Boolean = true,
    enableBackHandler: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Back gesture support
    BackHandler(enabled = enableBackHandler) {
        onBack()
    }

    var showArchived by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    // Pre-calculate statistics, formatted strings, and cached colors outside LazyColumn for 120 FPS smoothness
    val uiCategories = remember(categories, expenses, showArchived, currencySymbol) {
        val countMap = HashMap<String, Int>()
        val totalMap = HashMap<String, Double>()
        for (exp in expenses) {
            countMap[exp.categoryId] = (countMap[exp.categoryId] ?: 0) + 1
            totalMap[exp.categoryId] = (totalMap[exp.categoryId] ?: 0.0) + exp.amount
        }

        val filtered = if (showArchived) {
            categories
        } else {
            categories.filter { !it.isArchived }
        }

        filtered.map { cat ->
            val subs = cat.subcategoriesJson
                .split(",")
                .mapNotNull { it.trim().takeIf { s -> s.isNotEmpty() } }

            val catColor = AppFormatters.parseColorHexCached(cat.colorHex, Color(0xFF10B981))
            val iconVector = resolveCategoryIcon(cat.id, cat.icon)
            val txCount = countMap[cat.id] ?: 0
            val totalAmount = totalMap[cat.id] ?: 0.0
            val txLabel = if (txCount == 1) "1 transaction" else "$txCount transactions"
            val amountStr = AppFormatters.formatAmount(totalAmount, currencySymbol)

            CategoryCardUiState(
                category = cat,
                subcategories = subs,
                txSummaryText = "$txLabel ($amountStr)",
                subcategoriesHeaderText = "SUBCATEGORIES (${subs.size})",
                color = catColor,
                icon = iconVector
            )
        }
    }

    val onRequestDeleteCategory = remember { { cat: CategoryEntity -> categoryToDelete = cat } }

    val mintGreen = if (isDarkMode) Color(0xFF10B981) else Color(0xFF047857)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val listState = rememberLazyListState(
        prefetchStrategy = remember { androidx.compose.foundation.lazy.LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Navigation & Header
            item(key = "header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    // Back button row (Liquid Glass)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .liquidGlassPill(isDarkMode, CatPillShape12)
                                .clickable(onClick = onBack)
                                .testTag("categories_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Classification Hierarchy Tag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = null,
                            tint = mintGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = AppStrings.pick(language, "CLASSIFICATION HIERARCHY", "ক্যাটাগরি বিভাগ", "श्रेणी वर्गीकरण"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = mintGreen,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Title
                    Text(
                        text = AppStrings.pick(language, "Category &\nSubcategory\nManagement", "ক্যাটাগরি ও\nসাব-ক্যাটাগরি\nম্যানেজমেন্ট", "श्रेणी और\nउप-श्रेणी\nप्रबंधन"),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        lineHeight = 36.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Subtitle
                    Text(
                        text = AppStrings.pick(language, "Organize spending, add custom groups, manage subcategories, and safely archive old categories", "খরচ সাজিয়ে রাখুন, নতুন ক্যাটাগরি তৈরি ও আর্কাইভ করুন", "खर्च व्यवस्थित करें, नई श्रेणियां जोड़ें और पुरानी आर्काइव करें"),
                        fontSize = 13.sp,
                        color = textSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Action buttons: Show Archived and Create Category (Liquid Glass)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = CatBtnShape14,
                                    isSelected = showArchived,
                                    accentColor = MintPrimary
                                )
                                .clickable { showArchived = !showArchived }
                                .testTag("toggle_archived_categories"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showArchived) AppStrings.pick(language, "Hide Archived", "আর্কাইভ লুকান", "आर्काइव छिपाएं") else AppStrings.pick(language, "Show Archived", "আর্কাইভ দেখুন", "आर्काइव दिखाएं"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showArchived) mintGreen else textPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .liquidGlassButton(isDarkMode, CatBtnShape14, MintPrimary)
                                .clickable(onClick = onOpenAddCategory)
                                .testTag("create_category_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(0xFF062322)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = AppStrings.t("add_category", language),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF062322)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // Category Cards
            items(
                items = uiCategories,
                key = { it.category.id },
                contentType = { "category_card" }
            ) { item ->
                CategoryManagementCard(
                    item = item,
                    isDarkMode = isDarkMode,
                    onEdit = onEditCategory,
                    onDelete = onRequestDeleteCategory
                )
            }
        }
    }

    // Confirmation / Action Dialog for Delete/Archive (Liquid Glass)
    categoryToDelete?.let { cat ->
        Dialog(onDismissRequest = { categoryToDelete = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassDialog(isDarkMode, CatDialogShape24)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (cat.isDefault) "Archive Category?" else "Manage Category",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    fontSize = 18.sp
                )
                Text(
                    text = if (cat.isDefault) {
                        "\"${cat.name}\" is a default category. You can archive it to hide it from your expense lists without losing historical records."
                    } else {
                        "Do you want to archive or permanently delete \"${cat.name}\"?"
                    },
                    color = textSecondary,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { categoryToDelete = null }) {
                        Text("Cancel", color = textSecondary)
                    }
                    if (!cat.isDefault) {
                        Box(
                            modifier = Modifier
                                .liquidGlassPill(isDarkMode, CatDialogBtnShape11, isSelected = true, accentColor = Color(0xFFEF4444))
                                .clickable {
                                    onDeleteCategory(cat.id)
                                    categoryToDelete = null
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .liquidGlassButton(isDarkMode, CatDialogBtnShape11, MintPrimary)
                            .clickable {
                                onArchiveCategory(cat.id, !cat.isArchived)
                                categoryToDelete = null
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            if (cat.isArchived) "Unarchive" else "Archive",
                            color = Color(0xFF062322),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryManagementCard(
    item: CategoryCardUiState,
    isDarkMode: Boolean,
    onEdit: (CategoryEntity) -> Unit,
    onDelete: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val dividerColor = remember(isDarkMode) { if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color(0xFFCBD5E1).copy(alpha = 0.55f) }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val textMuted = if (isDarkMode) Color(0xFF64748B) else Color(0xFF94A3B8)
    val textChip = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155)
    val archivedText = if (isDarkMode) Color(0xFFFDBA74) else Color(0xFFC2410C)

    val chipBg = remember(isDarkMode) { if (isDarkMode) Color(0x20FFFFFF) else Color(0xB8FFFFFF) }
    val chipBorder = remember(isDarkMode) { if (isDarkMode) Color(0x33FFFFFF) else Color(0x3D0F172A) }
    val archivedBg = remember(isDarkMode) { Color(0xFFF97316).copy(alpha = if (isDarkMode) 0.22f else 0.14f) }
    val archivedBorder = remember { Color(0xFFF97316).copy(alpha = 0.48f) }
    val deleteBg = remember(isDarkMode) { Color(0xFFEF4444).copy(alpha = if (isDarkMode) 0.16f else 0.10f) }
    val deleteBorder = remember(isDarkMode) { Color(0xFFEF4444).copy(alpha = if (isDarkMode) 0.42f else 0.34f) }
    val onEditClick = remember(item.category, onEdit) { { onEdit(item.category) } }
    val onDeleteClick = remember(item.category, onDelete) { { onDelete(item.category) } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassCard(isDarkMode, CatCardShape22, accentTint = item.color)
            .padding(16.dp)
    ) {
        // Header Row: Icon + Name/Transactions + Edit/Delete Icons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Liquid Glass Category Icon Box
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .liquidGlassIconBox(isDarkMode, item.color, CatBtnShape14),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.category.name,
                    tint = item.color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name, Default Badge, and Transaction count
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.category.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    if (item.category.isDefault) {
                        Box(
                            modifier = Modifier
                                .fastGlassBadge(chipBg, chipBorder, cornerRadius = 6.dp, borderWidth = 0.75.dp)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Default",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = textSecondary
                            )
                        }
                    }

                    if (item.category.isArchived) {
                        Box(
                            modifier = Modifier
                                .fastGlassBadge(archivedBg, archivedBorder, cornerRadius = 6.dp, borderWidth = 0.75.dp)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Archived",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = archivedText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = item.txSummaryText,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }

            // Edit pencil pill
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .fastGlassBadge(chipBg, chipBorder, cornerRadius = 10.dp, borderWidth = 0.8.dp)
                    .clickable(onClick = onEditClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit",
                    tint = textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Delete / Archive trash pill
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .fastGlassBadge(deleteBg, deleteBorder, cornerRadius = 10.dp, borderWidth = 0.8.dp)
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete or Archive",
                    tint = Color(0xFFEF4444),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Divider
        HorizontalDivider(
            color = dividerColor,
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // Subcategories header
        Text(
            text = item.subcategoriesHeaderText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textMuted,
            letterSpacing = 0.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Lightweight frosted subcategory chips (single-pass RRect draw, zero Outline allocs)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item.subcategories.forEach { sub ->
                Box(
                    modifier = Modifier
                        .fastGlassBadge(chipBg, chipBorder, cornerRadius = 10.dp, borderWidth = 0.75.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = sub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textChip
                    )
                }
            }
        }
    }
}

// Helper to resolve icon vectors matching category names/keys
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
        "cat_entertainment" -> Icons.Default.Movie
        "cat_travel" -> Icons.Default.Flight
        "cat_family" -> Icons.Default.People
        "cat_dokan" -> Icons.Default.Store
        "cat_other" -> Icons.Default.AttachMoney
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
            "circledollarsign", "attachmoney", "money" -> Icons.Default.AttachMoney
            else -> Icons.Default.Circle
        }
    }
}
