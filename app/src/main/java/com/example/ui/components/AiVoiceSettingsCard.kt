package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Face3
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealSecondary
import com.example.util.AiVoiceCatalog
import com.example.util.AiVoiceModel
import com.example.util.VoiceGender

@Composable
fun AiVoiceSettingsCard(
    currentLanguage: String,
    isDarkMode: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    voiceFeedbackEnabled: Boolean,
    selectedVoiceId: String,
    isSpeaking: Boolean,
    isSynthesizing: Boolean = false,
    activeVoiceEngineLabel: String = "HD মানুষের কণ্ঠ · Gemini Neural",
    voiceError: String?,
    learnedFactsCount: Int,
    onVoiceFeedbackEnabledChange: (Boolean) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onStopVoice: () -> Unit,
    onClearMemory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBn = currentLanguage == "bn"
    val activeVoice = remember(selectedVoiceId) { AiVoiceCatalog.findById(selectedVoiceId) }
    var isExpanded by remember { mutableStateOf(false) }
    var selectedGenderTab by remember(activeVoice.gender) { mutableStateOf(activeVoice.gender) }
    var previewingVoiceId by remember { mutableStateOf<String?>(null) }

    if (!isSpeaking && !isSynthesizing && previewingVoiceId != null) {
        previewingVoiceId = null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isExpanded) MintPrimary.copy(alpha = 0.55f) else cardBorder,
                RoundedCornerShape(20.dp)
            )
            .testTag("settings_ai_voice_box"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Single compact clickable box header — opens multi-voice model selector on tap
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(16.dp)
                    .testTag("settings_ai_voice_expand_trigger"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MintPrimary.copy(alpha = 0.24f),
                                        TealSecondary.copy(alpha = 0.24f)
                                    )
                                )
                            )
                            .border(1.dp, MintPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = "AI Multi-Voice Model",
                            tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "AI মাল্টি-ভয়েস মডেল" else "AI Multi-Voice Model",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MintPrimary.copy(alpha = if (isDarkMode) 0.16f else 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isBn) {
                                        "${activeVoice.displayNameBn} · ${activeVoice.gender.labelBn}"
                                    } else {
                                        "${activeVoice.displayNameEn} · ${activeVoice.gender.labelEn}"
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!isExpanded) {
                                Text(
                                    text = if (isBn) "ট্যাপ করুন" else "Tap to open",
                                    fontSize = 10.5.sp,
                                    color = textSecondary
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDarkMode) Color(0xFF131D30) else Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = if (isExpanded) MintPrimary else textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = cardBorder)

                    // Voice Reply Toggle Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "বাংলা ভয়েস উত্তর চালু" else "Bengali Voice Replies",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                            Text(
                                text = if (isBn) "মানুষের মতো স্বাভাবিক পুরুষ ও মহিলা বাংলা কণ্ঠ"
                                else "Natural human-like Bengali male & female voices",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }
                        Switch(
                            checked = voiceFeedbackEnabled,
                            onCheckedChange = onVoiceFeedbackEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF062322),
                                checkedTrackColor = MintPrimary
                            ),
                            modifier = Modifier.testTag("settings_ai_voice_toggle")
                        )
                    }

                    // HD Human Voice Engine Badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF0E1B31) else Color(0xFFECFDF5))
                            .border(1.dp, MintPrimary.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isBn) activeVoiceEngineLabel else "HD Human Voice · Gemini Neural",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Male / Female Segmented Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDarkMode) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GenderTabButton(
                            label = if (isBn) "মহিলা কণ্ঠ (${AiVoiceCatalog.femaleVoices.size})" else "Female (${AiVoiceCatalog.femaleVoices.size})",
                            icon = Icons.Default.Face3,
                            selected = selectedGenderTab == VoiceGender.FEMALE,
                            isDarkMode = isDarkMode,
                            onClick = { selectedGenderTab = VoiceGender.FEMALE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_voice_tab_female")
                        )
                        GenderTabButton(
                            label = if (isBn) "পুরুষ কণ্ঠ (${AiVoiceCatalog.maleVoices.size})" else "Male (${AiVoiceCatalog.maleVoices.size})",
                            icon = Icons.Default.Face,
                            selected = selectedGenderTab == VoiceGender.MALE,
                            isDarkMode = isDarkMode,
                            onClick = { selectedGenderTab = VoiceGender.MALE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_voice_tab_male")
                        )
                    }

                    if (!voiceError.isNullOrBlank()) {
                        Text(
                            text = voiceError,
                            fontSize = 11.5.sp,
                            color = RoseExpense,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoseExpense.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    // Voices List
                    val shownVoices = if (selectedGenderTab == VoiceGender.FEMALE) {
                        AiVoiceCatalog.femaleVoices
                    } else {
                        AiVoiceCatalog.maleVoices
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shownVoices.forEach { voice ->
                            val isSelected = voice.id.equals(activeVoice.id, ignoreCase = true)
                            val isThisSynthesizing = isSynthesizing && previewingVoiceId == voice.id
                            val isThisPlaying = isSpeaking && previewingVoiceId == voice.id
                            VoiceModelRow(
                                voice = voice,
                                isBn = isBn,
                                isDarkMode = isDarkMode,
                                isSelected = isSelected,
                                isSynthesizing = isThisSynthesizing,
                                isPlaying = isThisPlaying,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                cardBorder = cardBorder,
                                onSelect = { onSelectVoice(voice.id) },
                                onTogglePreview = {
                                    if (isThisPlaying || isThisSynthesizing) {
                                        previewingVoiceId = null
                                        onStopVoice()
                                    } else {
                                        previewingVoiceId = voice.id
                                        onSelectVoice(voice.id)
                                        onPreviewVoice(voice.id)
                                    }
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = cardBorder)

                    // Learned Memory Summary & Clear Action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = MintPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (isBn) "AI-এর মনে রাখা তথ্য: $learnedFactsCount টি" else "AI Learned Memories: $learnedFactsCount",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary
                                )
                                Text(
                                    text = if (isBn) "বস, কথোপকথন থেকে AI আপনার পছন্দ শেখে" else "AI remembers your preferences & style",
                                    fontSize = 10.5.sp,
                                    color = textSecondary
                                )
                            }
                        }
                        if (learnedFactsCount > 0) {
                            OutlinedButton(
                                onClick = onClearMemory,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("settings_ai_clear_memory_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    tint = RoseExpense,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isBn) "মুছুন" else "Clear",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoseExpense
                                )
                            }
                        }
                    }

                    // Hint about center + button 0.05s trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintPrimary.copy(alpha = if (isDarkMode) 0.10f else 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBn) {
                                "টিপস: নিচের '+' বাটনে ০.০৫ সেকেন্ড চাপলেই লাইভ বাংলা AI চালু হয়ে যাবে!"
                            } else {
                                "Tip: Press '+' for 0.05s anytime to launch Live Bengali AI!"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenderTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) MintPrimary
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF062322) else if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF062322) else if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VoiceModelRow(
    voice: AiVoiceModel,
    isBn: Boolean,
    isDarkMode: Boolean,
    isSelected: Boolean,
    isSynthesizing: Boolean,
    isPlaying: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    cardBorder: Color,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    val rowBg = when {
        isSelected && isDarkMode -> MintPrimary.copy(alpha = 0.14f)
        isSelected -> Color(0xFFECFDF5)
        isDarkMode -> Color(0xFF131D30)
        else -> Color(0xFFF8FAFC)
    }
    val borderCol = if (isSelected) MintPrimary.copy(alpha = 0.7f) else cardBorder

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("settings_voice_item_${voice.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MintPrimary
                        else if (isDarkMode) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle
                    else if (voice.gender == VoiceGender.FEMALE) Icons.Default.Face3
                    else Icons.Default.Face,
                    contentDescription = null,
                    tint = if (isSelected) Color(0xFF062322) else textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isBn) voice.displayNameBn else voice.displayNameEn,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (voice.isFeaturedHuman) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(MintPrimary.copy(alpha = if (isDarkMode) 0.18f else 0.22f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (isBn) "HD বাস্তব" else "HD Human",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                            )
                        }
                    }
                }
                Text(
                    text = if (isBn) voice.toneDescBn else voice.toneDescEn,
                    fontSize = 11.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        isPlaying -> RoseExpense.copy(alpha = 0.16f)
                        isSynthesizing -> Color(0xFF38BDF8).copy(alpha = 0.18f)
                        else -> MintPrimary.copy(alpha = if (isDarkMode) 0.18f else 0.22f)
                    }
                )
                .clickable(onClick = onTogglePreview)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("settings_voice_preview_${voice.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSynthesizing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = Color(0xFF38BDF8)
                )
                Text(
                    text = if (isBn) "তৈরি..." else "Loading...",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Stop preview" else "Play preview",
                    tint = if (isPlaying) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isPlaying) {
                        if (isBn) "থামান" else "Stop"
                    } else {
                        if (isBn) "শুনুন" else "Play"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlaying) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857)
                )
            }
        }
    }
}
