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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CategoryEntity
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors

import androidx.compose.ui.graphics.graphicsLayer
import com.example.util.AppFormatters

private val AVAILABLE_CATEGORY_COLOR_OPTIONS: List<Pair<String, Color>> = listOf(
    "#10B981" to Color(0xFF10B981),
    "#06B6D4" to Color(0xFF06B6D4),
    "#F59E0B" to Color(0xFFF59E0B),
    "#EF4444" to Color(0xFFEF4444),
    "#F97316" to Color(0xFFF97316),
    "#EC4899" to Color(0xFFEC4899),
    "#8B5CF6" to Color(0xFF8B5CF6),
    "#14B8A6" to Color(0xFF14B8A6),
    "#3B82F6" to Color(0xFF3B82F6),
    "#A855F7" to Color(0xFFA855F7),
    "#64748B" to Color(0xFF64748B)
)
private val AddCategoryDialogShape26 = RoundedCornerShape(26.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCategoryDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    language: String,
    isDarkMode: Boolean = true,
    editingCategory: CategoryEntity?,
    onSave: (id: String, name: String, nameBn: String, colorHex: String, icon: String, subcategories: String, isExisting: Boolean) -> Unit
) {
    if (!isOpen) return

    val textPrimary = if (isDarkMode) Color.White else SlateTextPrimary
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else SlateTextSecondary

    var nameText by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(AVAILABLE_CATEGORY_COLOR_OPTIONS[0].first) }
    var newSubcategoryInput by remember { mutableStateOf("") }
    val subcategoryList = remember { mutableStateListOf<String>() }
    var errorText by remember { mutableStateOf("") }

    LaunchedEffect(editingCategory) {
        subcategoryList.clear()
        if (editingCategory != null) {
            nameText = editingCategory.name
            selectedColor = editingCategory.colorHex
            val subs = editingCategory.subcategoriesJson.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            subcategoryList.addAll(subs)
        } else {
            nameText = ""
            selectedColor = AVAILABLE_CATEGORY_COLOR_OPTIONS.random().first
        }
        newSubcategoryInput = ""
        errorText = ""
    }

    val selectedAccent = remember(selectedColor) {
        AppFormatters.parseColorHexCached(selectedColor, MintPrimary)
    }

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
                    shape = AddCategoryDialogShape26,
                    accentTint = selectedAccent
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingCategory != null) "Edit Category" else "Add New Category",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = textPrimary
                    )
                    Box(
                        modifier = Modifier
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

                // Category Name
                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        errorText = ""
                    },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Gym & Fitness, Shopping, Pets") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = liquidGlassTextFieldColors(isDarkMode, selectedAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                if (errorText.isNotEmpty()) {
                    Text(
                        text = errorText,
                        color = RoseExpense,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Color Picker
                Text(
                    text = "Theme Color Accent",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0 until minOf(8, AVAILABLE_CATEGORY_COLOR_OPTIONS.size)) {
                        val (hex, color) = AVAILABLE_CATEGORY_COLOR_OPTIONS[i]
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex }
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) {
                                        if (isDarkMode) Color.White else Color(0xFF0F172A)
                                    } else {
                                        if (isDarkMode) Color.White.copy(alpha = 0.45f) else Color(0xFF94A3B8)
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Subcategories Management Section
                Text(
                    text = "Subcategories (${subcategoryList.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary
                )
                Text(
                    text = "Add sub-items to classify your expenses under this category",
                    style = MaterialTheme.typography.bodySmall,
                    color = textSecondary.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Input + Add Button for Subcategory
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSubcategoryInput,
                        onValueChange = { newSubcategoryInput = it },
                        placeholder = { Text("Type subcategory (e.g. Membership)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = liquidGlassTextFieldColors(isDarkMode, MintPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .liquidGlassButton(isDarkMode, RoundedCornerShape(14.dp), MintPrimary)
                            .clickable {
                                val trimmed = newSubcategoryInput.trim()
                                if (trimmed.isNotEmpty() && !subcategoryList.contains(trimmed)) {
                                    subcategoryList.add(trimmed)
                                    newSubcategoryInput = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Subcategory",
                            tint = Color(0xFF062322)
                        )
                    }
                }

                // Subcategory Chips List
                if (subcategoryList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subcategoryList.forEach { sub ->
                            Box(
                                modifier = Modifier
                                    .liquidGlassPill(isDarkMode, RoundedCornerShape(10.dp), isSelected = true, accentColor = selectedAccent)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $sub",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { subcategoryList.remove(sub) },
                                        tint = textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Actions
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
                            text = "Cancel",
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
                                if (nameText.isBlank()) {
                                    errorText = "Please enter category name"
                                    return@clickable
                                }
                                val id = editingCategory?.id ?: "cat_${System.currentTimeMillis()}"
                                val joinedSubs = subcategoryList.joinToString(",")
                                onSave(
                                    id,
                                    nameText.trim(),
                                    nameText.trim(),
                                    selectedColor,
                                    "Tag",
                                    joinedSubs,
                                    editingCategory != null
                                )
                                onClose()
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("save_category_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (editingCategory != null) "Update Category" else "Save Category",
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
