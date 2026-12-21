package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.RecurringEntity
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.fastGlassBadge
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import com.example.util.AppStrings

private val RecHeroShape22 = RoundedCornerShape(22.dp)
private val RecCardShape20 = RoundedCornerShape(20.dp)
private val RecBtnShape13 = RoundedCornerShape(13.dp)
private val RecPillShape12 = RoundedCornerShape(12.dp)

@Immutable
private data class RecurringCardUiState(
    val item: RecurringEntity,
    val subtitle: String,
    val formattedAmount: String,
    val isRecordedToday: Boolean
)

@Composable
fun RecurringScreen(
    recurringItems: List<RecurringEntity>,
    categories: List<CategoryEntity>,
    currencySymbol: String,
    language: String,
    isDarkMode: Boolean = true,
    onOpenAddRecurring: () -> Unit,
    onRecordNow: (RecurringEntity) -> Unit,
    onEditRecurring: (RecurringEntity) -> Unit,
    onDeleteRecurring: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val today = remember { AppFormatters.getTodayDate() }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    val uiItems = remember(recurringItems, categoryMap, today, currencySymbol) {
        recurringItems.map { item ->
            val catName = categoryMap[item.categoryId]?.name ?: "Other"
            val freqLabel = if (item.frequency.equals("monthly", ignoreCase = true) && item.dayOfMonth != null) {
                "Monthly (Day ${item.dayOfMonth})"
            } else {
                item.frequency.replaceFirstChar { it.uppercase() }
            }
            RecurringCardUiState(
                item = item,
                subtitle = "$catName • ${item.paymentMethod} • $freqLabel",
                formattedAmount = AppFormatters.formatAmount(item.amount, currencySymbol),
                isRecordedToday = item.lastRecordedDate == today
            )
        }
    }

    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val listState = rememberLazyListState(
        prefetchStrategy = remember { androidx.compose.foundation.lazy.LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "rec_header", contentType = "rec_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassHeroCard(isDarkMode, RecHeroShape22)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = AppStrings.t("recurring", language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = textPrimary
                    )
                    Text(
                        text = AppStrings.pick(
                            language,
                            "Bills auto-log on schedule or record in 1 tap",
                            "সময় হলেই বিল স্বয়ংক্রিয়ভাবে যোগ হবে, বা ১ ক্লিকে যোগ করুন",
                            "बिल तय समय पर ऑटो-लॉग होंगे, या 1 टैप में जोड़ें"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .liquidGlassButton(isDarkMode, RecBtnShape13, MintPrimary)
                        .clickable(onClick = onOpenAddRecurring)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("add_recurring_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = Color(0xFF062322),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            AppStrings.t("add_recurring", language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062322)
                        )
                    }
                }
            }
        }

        if (uiItems.isEmpty()) {
            item(key = "rec_empty", contentType = "rec_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassCard(isDarkMode, RecCardShape20)
                        .padding(vertical = 36.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AppStrings.pick(language, "No recurring bills set up yet. Tap 'New Bill' to add one.", "এখনো কোনো ফিক্সড বিল সেট করা হয়নি। যোগ করতে উপরের বাটনে ট্যাপ করুন।", "अभी कोई नियमित बिल सेट नहीं है। जोड़ने के लिए ऊपर के बटन पर टैप करें।"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textSecondary
                    )
                }
            }
        } else {
            items(uiItems, key = { it.item.id }, contentType = { "recurring_card" }) { state ->
                RecurringBillCard(
                    state = state,
                    isDarkMode = isDarkMode,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onRecordNow = onRecordNow,
                    onEditRecurring = onEditRecurring,
                    onDeleteRecurring = onDeleteRecurring
                )
            }
        }
    }
}

@Composable
private fun RecurringBillCard(
    state: RecurringCardUiState,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onRecordNow: (RecurringEntity) -> Unit,
    onEditRecurring: (RecurringEntity) -> Unit,
    onDeleteRecurring: (Long) -> Unit
) {
    val item = state.item
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassCard(isDarkMode, RecCardShape20)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    val autoBg = remember(isDarkMode) { MintPrimary.copy(alpha = if (isDarkMode) 0.16f else 0.12f) }
                    val autoBorder = remember(isDarkMode) { MintPrimary.copy(alpha = if (isDarkMode) 0.45f else 0.35f) }
                    val autoTint = if (isDarkMode) MintPrimary else Color(0xFF047857)
                    Box(
                        modifier = Modifier
                            .fastGlassBadge(autoBg, autoBorder, cornerRadius = 8.dp, borderWidth = 0.8.dp)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Auto",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = autoTint
                        )
                    }
                }
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val actionBg = remember(isDarkMode) { if (isDarkMode) Color(0x22FFFFFF) else Color(0xB8FFFFFF) }
                val actionBorder = remember(isDarkMode) { if (isDarkMode) Color(0x38FFFFFF) else Color(0x440F172A) }
                val deleteBg = remember(isDarkMode) { RoseExpense.copy(alpha = if (isDarkMode) 0.16f else 0.10f) }
                val deleteBorder = remember(isDarkMode) { RoseExpense.copy(alpha = if (isDarkMode) 0.42f else 0.34f) }
                val onEditClick = remember(item, onEditRecurring) { { onEditRecurring(item) } }
                val onDeleteClick = remember(item.id, onDeleteRecurring) { { onDeleteRecurring(item.id) } }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .fastGlassBadge(actionBg, actionBorder, cornerRadius = 9.dp, borderWidth = 0.8.dp)
                        .clickable(onClick = onEditClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(15.dp), tint = textSecondary)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .fastGlassBadge(deleteBg, deleteBorder, cornerRadius = 9.dp, borderWidth = 0.8.dp)
                        .clickable(onClick = onDeleteClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(15.dp), tint = RoseExpense)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = state.formattedAmount,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = textPrimary
            )

            // 1-Tap Record Now Liquid Glass Button (uniform modifier chain -> zero node teardown)
            val onRecordClick = remember(item, onRecordNow) { { onRecordNow(item) } }
            val recordTint = if (state.isRecordedToday) textSecondary else if (isDarkMode) MintPrimary else Color(0xFF047857)
            Box(
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = RecPillShape12,
                        isSelected = !state.isRecordedToday,
                        accentColor = MintPrimary
                    )
                    .clickable(onClick = onRecordClick)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = recordTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isRecordedToday) "Log Again" else "Record Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = recordTint
                    )
                }
            }
        }

        if (!item.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.notes,
                style = MaterialTheme.typography.bodySmall,
                color = textSecondary
            )
        }

        if (!item.lastRecordedDate.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Last recorded: ${item.lastRecordedDate}",
                fontSize = 11.sp,
                color = textSecondary
            )
        }
    }
}
