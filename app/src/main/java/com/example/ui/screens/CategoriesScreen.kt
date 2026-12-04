package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.util.AppFormatters

@Immutable
private data class CategoryCardUiState(
    val category: CategoryEntity,
    val subcategories: List<String>,
    val txCount: Int,
    val totalAmount: Double,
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
    modifier: Modifier = Modifier
) {
    // Back gesture support
    BackHandler {
        onBack()
    }

    var showArchived by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    // Pre-calculate statistics and UI objects outside LazyColumn for 120 FPS smoothness
    val uiCategories = remember(categories, expenses, showArchived) {
        val countMap = mutableMapOf<String, Int>()
        val totalMap = mutableMapOf<String, Double>()
        for (exp in expenses) {
            countMap[exp.categoryId] = (countMap[exp.categoryId] ?: 0) + 1
            totalMap[exp.categoryId] = (totalMap[exp.categoryId] ?: 0.0) + exp.amount
        }

        val filtered = if (showArchived) {
            categories // Show all when showArchived is true
        } else {
            categories.filter { !it.isArchived }
        }

        filtered.map { cat ->
            val subs = cat.subcategoriesJson
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val catColor = try {
                Color(android.graphics.Color.parseColor(cat.colorHex))
            } catch (_: Exception) {
                Color(0xFF10B981)
            }

            val iconVector = resolveCategoryIcon(cat.id, cat.icon)

            CategoryCardUiState(
                category = cat,
                subcategories = subs,
                txCount = countMap[cat.id] ?: 0,
                totalAmount = totalMap[cat.id] ?: 0.0,
                color = catColor,
                icon = iconVector
            )
        }
    }

    // Palette matching screenshot
    val screenBg = Color(0xFF070C18)
    val cardBg = Color(0xFF0F172A)
    val cardBorder = Color(0xFF1E293B)
    val mintGreen = Color(0xFF10B981)
    val textPrimary = Color.White
    val textSecondary = Color(0xFF94A3B8)
    val textMuted = Color(0xFF64748B)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Navigation & Header
            item(key = "header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp)
                ) {
                    // Back button row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F172A))
                                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                .testTag("categories_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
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
                            text = "CLASSIFICATION HIERARCHY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = mintGreen,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Title
                    Text(
                        text = "Category &\nSubcategory\nManagement",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        lineHeight = 36.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Subtitle
                    Text(
                        text = "Organize spending, add custom groups, manage subcategories, and safely archive old categories",
                        fontSize = 13.sp,
                        color = textSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Action buttons: Show Archived and Create Category
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Show Archived Button
                        Button(
                            onClick = { showArchived = !showArchived },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("toggle_archived_categories"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (showArchived) Color(0xFF1E293B) else Color(0xFF0F172A),
                                contentColor = textPrimary
                            ),
                            border = BorderStroke(1.dp, if (showArchived) mintGreen else cardBorder)
                        ) {
                            Text(
                                text = if (showArchived) "Hide Archived" else "Show Archived",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                        }

                        // Create Category Button
                        Button(
                            onClick = onOpenAddCategory,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(44.dp)
                                .testTag("create_category_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = mintGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Create Category",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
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
                    currencySymbol = currencySymbol,
                    onEdit = { onEditCategory(item.category) },
                    onDelete = { categoryToDelete = item.category }
                )
            }

            // Bottom space for navigation bar
            item(key = "bottom_spacer", contentType = "spacer") {
                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }

    // Confirmation / Action Dialog for Delete/Archive
    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color(0xFF0F172A),
            title = {
                Text(
                    text = if (cat.isDefault) "Archive Category?" else "Manage Category",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = if (cat.isDefault) {
                        "\"${cat.name}\" is a default category. You can archive it to hide it from your expense lists without losing historical records."
                    } else {
                        "Do you want to archive or permanently delete \"${cat.name}\"?"
                    },
                    color = Color(0xFF94A3B8)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onArchiveCategory(cat.id, !cat.isArchived)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (cat.isArchived) "Unarchive" else "Archive", color = Color.White)
                }
            },
            dismissButton = {
                Row {
                    if (!cat.isDefault) {
                        TextButton(
                            onClick = {
                                onDeleteCategory(cat.id)
                                categoryToDelete = null
                            }
                        ) {
                            Text("Delete", color = Color(0xFFEF4444))
                        }
                    }
                    TextButton(onClick = { categoryToDelete = null }) {
                        Text("Cancel", color = Color(0xFF94A3B8))
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryManagementCard(
    item: CategoryCardUiState,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Icon + Name/Transactions + Edit/Delete Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category Icon Box
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(item.color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.category.name,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Name, Default Badge, and Transaction count
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.category.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        if (item.category.isDefault) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF1E293B)
                            ) {
                                Text(
                                    text = "Default",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF94A3B8),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (item.category.isArchived) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF7C2D12)
                            ) {
                                Text(
                                    text = "Archived",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFFDBA74),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    val txLabel = if (item.txCount == 1) "1 transaction" else "${item.txCount} transactions"
                    val amountStr = AppFormatters.formatAmount(item.totalAmount, currencySymbol)
                    Text(
                        text = "$txLabel ($amountStr)",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }

                // Edit pencil button
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Delete / Archive trash button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete or Archive",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Divider
            HorizontalDivider(
                color = Color(0xFF1E293B),
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Subcategories header
            Text(
                text = "SUBCATEGORIES (${item.subcategories.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subcategory pill chips in flow layout
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.subcategories.forEach { sub ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF162032),
                        border = BorderStroke(1.dp, Color(0xFF1E2E48))
                    ) {
                        Text(
                            text = sub,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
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
        "cat_other" -> Icons.Default.AttachMoney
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
            "circledollarsign", "attachmoney", "money" -> Icons.Default.AttachMoney
            else -> Icons.Default.Circle
        }
    }
}
