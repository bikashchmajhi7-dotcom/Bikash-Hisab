package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.preferences.DeletedItemType
import com.example.data.preferences.RecentlyDeletedItem
import com.example.data.preferences.RecentlyDeletedStore
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters

private val TrashCardShape20 = RoundedCornerShape(20.dp)
private val TrashHeaderShape22 = RoundedCornerShape(22.dp)
private val TrashDialogShape24 = RoundedCornerShape(24.dp)
private val TrashPillShape12 = RoundedCornerShape(12.dp)
private val TrashPillShape999 = RoundedCornerShape(999.dp)
private val TrashIconShape11 = RoundedCornerShape(11.dp)

private enum class TrashFilter(val key: String) {
    ALL("ALL"),
    EXPENSE("EXPENSE"),
    NOTE("NOTE"),
    BUDGET("BUDGET"),
    OTHER("OTHER")
}

@Composable
fun RecentlyDeletedOverlay(
    items: List<RecentlyDeletedItem>,
    language: String,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onRestoreItem: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onPermanentDeleteItem: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedFilter by remember { mutableStateOf(TrashFilter.ALL) }
    var pendingDeleteItem by remember { mutableStateOf<RecentlyDeletedItem?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val activeAccent = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val isBn = language == "bn"
    val isHi = language == "hi"

    val filteredItems = remember(items, selectedFilter) {
        when (selectedFilter) {
            TrashFilter.ALL -> items
            TrashFilter.EXPENSE -> items.filter { it.type == DeletedItemType.EXPENSE }
            TrashFilter.NOTE -> items.filter { it.type == DeletedItemType.NOTE }
            TrashFilter.BUDGET -> items.filter { it.type == DeletedItemType.BUDGET }
            TrashFilter.OTHER -> items.filter {
                it.type == DeletedItemType.CATEGORY || it.type == DeletedItemType.RECURRING
            }
        }
    }

    LiquidGlassBackdrop(
        isDarkMode = isDarkMode,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = TrashHeaderShape22, accentTint = MintPrimary)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("recently_deleted_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isBn) "ফিরে যান" else "Back",
                        tint = textPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isBn -> "সম্প্রতি মুছে ফেলা"
                            isHi -> "हाल ही में हटाए गए"
                            else -> "Recently Deleted"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isBn -> "${items.size}টি আইটেম · ৩০ দিন পর স্থায়ীভাবে মুছবে"
                            isHi -> "${items.size} आइटम · 30 दिन बाद स्थायी रूप से हटेंगे"
                            else -> "${items.size} items · Auto-deletes after 30 days"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (items.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = TrashPillShape12,
                                isSelected = true,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onRestoreAll)
                            .padding(horizontal = 10.dp)
                            .testTag("recently_deleted_restore_all_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isBn -> "সব রিস্টোর"
                                isHi -> "सभी वापस"
                                else -> "Restore All"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeAccent
                        )
                    }

                    IconButton(
                        onClick = { showEmptyConfirm = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("recently_deleted_empty_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = when {
                                isBn -> "সব স্থায়ীভাবে মুছুন"
                                isHi -> "सभी स्थायी हटाएं"
                                else -> "Empty Trash"
                            },
                            tint = RoseExpense
                        )
                    }
                }
            }

            // Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = TrashFilter.entries,
                    key = { it.key }
                ) { filter ->
                    val count = remember(items, filter) {
                        when (filter) {
                            TrashFilter.ALL -> items.size
                            TrashFilter.EXPENSE -> items.count { it.type == DeletedItemType.EXPENSE }
                            TrashFilter.NOTE -> items.count { it.type == DeletedItemType.NOTE }
                            TrashFilter.BUDGET -> items.count { it.type == DeletedItemType.BUDGET }
                            TrashFilter.OTHER -> items.count {
                                it.type == DeletedItemType.CATEGORY || it.type == DeletedItemType.RECURRING
                            }
                        }
                    }
                    val label = when (filter) {
                        TrashFilter.ALL -> if (isBn) "সব ($count)" else if (isHi) "सभी ($count)" else "All ($count)"
                        TrashFilter.EXPENSE -> if (isBn) "খরচ ($count)" else if (isHi) "खर्च ($count)" else "Expenses ($count)"
                        TrashFilter.NOTE -> if (isBn) "My Notes ($count)" else "My Notes ($count)"
                        TrashFilter.BUDGET -> if (isBn) "বাজেট ($count)" else if (isHi) "बजट ($count)" else "Budgets ($count)"
                        TrashFilter.OTHER -> if (isBn) "অন্যান্য ($count)" else if (isHi) "अन्य ($count)" else "Other ($count)"
                    }
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = TrashPillShape999,
                                isSelected = isSelected,
                                accentColor = MintPrimary
                            )
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 14.dp)
                            .testTag("trash_filter_${filter.key.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) activeAccent else textPrimary
                        )
                    }
                }
            }

            // Content List or Empty State
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassCard(isDarkMode = isDarkMode, shape = TrashHeaderShape22)
                            .padding(24.dp)
                            .testTag("recently_deleted_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, TrashPillShape12),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestoreFromTrash,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = when {
                                isBn -> "কোনো ডিলিট করা ডাটা নেই"
                                isHi -> "हाल ही में हटाया गया कोई डेटा नहीं"
                                else -> "Nothing in Recently Deleted"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = when {
                                isBn -> "খরচ, নোট, বাজেট বা অন্যান্য আইটেম ডিলিট করলে তা ৩০ দিন পর্যন্ত এখানে জমা থাকবে এবং চাইলে রিস্টোর করতে পারবেন।"
                                isHi -> "खर्च, नोट्स, बजट या अन्य आइटम हटाने पर वे 30 दिनों तक यहाँ सुरक्षित रहेंगे ताकि आप उन्हें वापस पा सकें।"
                                else -> "Deleted expenses, notes, budgets, or other items stay recoverable here for 30 days."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = filteredItems,
                        key = { it.id },
                        contentType = { "trash_item" }
                    ) { item ->
                        RecentlyDeletedItemCard(
                            item = item,
                            isBn = isBn,
                            isHi = isHi,
                            isDarkMode = isDarkMode,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            onRestore = { onRestoreItem(item.id) },
                            onDeleteForever = { pendingDeleteItem = item }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteItem?.let { target ->
        TrashConfirmDialog(
            title = when {
                isBn -> "স্থায়ীভাবে মুছবেন?"
                isHi -> "स्थायी रूप से हटाएं?"
                else -> "Delete Permanently?"
            },
            message = when {
                isBn -> "\"${target.title}\" স্থায়ীভাবে মুছে ফেলা হবে এবং আর রিস্টোর করা যাবে না।"
                isHi -> "\"${target.title}\" स्थायी रूप से हट जाएगा और वापस नहीं आ सकेगा।"
                else -> "\"${target.title}\" will be permanently removed and cannot be recovered."
            },
            confirmLabel = when {
                isBn -> "স্থায়ী মুছুন"
                isHi -> "स्थायी हटाएं"
                else -> "Delete Forever"
            },
            cancelLabel = if (isBn) "বাতিল" else if (isHi) "रद्द करें" else "Cancel",
            isDarkMode = isDarkMode,
            onConfirm = {
                onPermanentDeleteItem(target.id)
                pendingDeleteItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    if (showEmptyConfirm) {
        TrashConfirmDialog(
            title = when {
                isBn -> "সব আইটেম স্থায়ীভাবে মুছবেন?"
                isHi -> "सभी आइटम स्थायी रूप से हटाएं?"
                else -> "Empty Recently Deleted?"
            },
            message = when {
                isBn -> "${items.size}টি আইটেম চিরতরে মুছে ফেলা হবে।"
                isHi -> "${items.size} आइटम हमेशा के लिए हटा दिए जाएंगे।"
                else -> "All ${items.size} items in Recently Deleted will be permanently deleted."
            },
            confirmLabel = when {
                isBn -> "সব মুছুন"
                isHi -> "सभी हटाएं"
                else -> "Empty All"
            },
            cancelLabel = if (isBn) "বাতিল" else if (isHi) "रद्द करें" else "Cancel",
            isDarkMode = isDarkMode,
            onConfirm = {
                onEmptyTrash()
                showEmptyConfirm = false
            },
            onDismiss = { showEmptyConfirm = false }
        )
    }
}

@Composable
private fun RecentlyDeletedItemCard(
    item: RecentlyDeletedItem,
    isBn: Boolean,
    isHi: Boolean,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val (typeIcon, typeLabel, typeAccent) = remember(item.type, isBn, isHi) {
        typeMeta(item.type, isBn, isHi)
    }
    val daysLeft = remember(item.deletedAtMs) {
        RecentlyDeletedStore.daysRemaining(item.deletedAtMs)
    }
    val deletedTimeLabel = remember(item.deletedAtMs) {
        AppFormatters.formatDateTimeMillis(item.deletedAtMs)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = TrashCardShape20, accentTint = typeAccent)
            .padding(14.dp)
            .testTag("trash_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlassIconBox(isDarkMode, typeAccent, TrashIconShape11),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = typeLabel,
                    tint = typeAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = TrashPillShape999,
                                isSelected = true,
                                accentColor = typeAccent
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = typeAccent
                        )
                    }
                    Text(
                        text = when {
                            isBn -> "$daysLeft দিন বাকি"
                            isHi -> "$daysLeft दिन शेष"
                            else -> "$daysLeft d left"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (daysLeft <= 5) RoseExpense else textSecondary
                    )
                }

                Text(
                    text = item.title.ifBlank { typeLabel },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (item.amount != null) {
                val sym = item.currencySymbol ?: "₹"
                Text(
                    text = AppFormatters.formatAmount(item.amount, sym, showDecimals = false),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    isBn -> "ডিলিট: $deletedTimeLabel"
                    isHi -> "हटाया गया: $deletedTimeLabel"
                    else -> "Deleted: $deletedTimeLabel"
                },
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = TrashPillShape12,
                            isSelected = true,
                            accentColor = RoseExpense
                        )
                        .clickable(onClick = onDeleteForever)
                        .padding(horizontal = 12.dp)
                        .testTag("trash_delete_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = RoseExpense,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBn) "মুছুন" else if (isHi) "हटाएं" else "Delete",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoseExpense
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .liquidGlassButton(isDarkMode, TrashPillShape12, MintPrimary)
                        .clickable(onClick = onRestore)
                        .padding(horizontal = 14.dp)
                        .testTag("trash_restore_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            tint = Color(0xFF042013),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBn) "রিস্টোর" else if (isHi) "वापस" else "Restore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF042013)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    isDarkMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassDialog(isDarkMode = isDarkMode, shape = TrashDialogShape24, accentTint = RoseExpense)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(cancelLabel, color = textPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .liquidGlassButton(isDarkMode, TrashPillShape12, RoseExpense, Color(0xFFBE123C))
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 16.dp)
                        .testTag("trash_confirm_permanent_delete"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = confirmLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun typeMeta(
    type: DeletedItemType,
    isBn: Boolean,
    isHi: Boolean
): Triple<ImageVector, String, Color> = when (type) {
    DeletedItemType.EXPENSE -> Triple(
        Icons.AutoMirrored.Filled.ReceiptLong,
        if (isBn) "খরচ" else if (isHi) "खर्च" else "Expense",
        RoseExpense
    )
    DeletedItemType.NOTE -> Triple(
        Icons.Default.EditNote,
        "My Notes",
        Color(0xFFF59E0B)
    )
    DeletedItemType.ATTENDANCE -> Triple(
        Icons.Default.CalendarMonth,
        if (isBn) "অ্যাটেনডেন্স" else if (isHi) "अटेंडेंस" else "Attendance",
        TealSecondary
    )
    DeletedItemType.BUDGET -> Triple(
        Icons.Default.AccountBalanceWallet,
        if (isBn) "বাজেট" else if (isHi) "बजट" else "Budget",
        MintPrimary
    )
    DeletedItemType.CATEGORY -> Triple(
        Icons.Default.Category,
        if (isBn) "ক্যাটাগরি" else if (isHi) "श्रेणी" else "Category",
        Color(0xFF8B5CF6)
    )
    DeletedItemType.RECURRING -> Triple(
        Icons.Default.Repeat,
        if (isBn) "ফিক্সড বিল" else if (isHi) "बिल" else "Recurring",
        Color(0xFF38BDF8)
    )
    DeletedItemType.SALARY_ADJUSTMENT -> Triple(
        Icons.Default.Payments,
        if (isBn) "স্যালারি অ্যাডজাস্ট" else if (isHi) "सैलरी" else "Salary",
        Color(0xFF34D399)
    )
}
