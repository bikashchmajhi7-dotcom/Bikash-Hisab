package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.DarkChipBg
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Slate400

@Composable
fun AppHeader(
    title: String,
    isDarkMode: Boolean,
    unreadNotificationCount: Int = 0,
    onAiVoiceClick: (() -> Unit)? = null,
    wakeWordEnabled: Boolean = true,
    isWakeWordListening: Boolean = false,
    onWakeWordToggle: (() -> Unit)? = null,
    onNotificationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isDarkMode) DarkBackground else MaterialTheme.colorScheme.background
    val titleColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onBackground
    val buttonBg = if (isDarkMode) DarkChipBg else MaterialTheme.colorScheme.surface
    val buttonBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val bellTint = if (isDarkMode) Slate400 else Color(0xFF475569)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Green Badge with ₹ + Screen Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MintPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        color = Color(0xFF062322),
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            }

            // Right: Hey বেবী Wake Pill + AI Voice Pill + Notification Bell
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onWakeWordToggle != null) {
                    val activeColor = if (isWakeWordListening) MintPrimary else if (wakeWordEnabled) Color(0xFFF59E0B) else bellTint
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isWakeWordListening) MintPrimary.copy(alpha = 0.14f) else buttonBg
                            )
                            .border(
                                1.dp,
                                if (isWakeWordListening) MintPrimary.copy(alpha = 0.55f) else buttonBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onWakeWordToggle() }
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                            .testTag("header_wake_baby_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Hey Baby Wake Word",
                            tint = activeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isWakeWordListening) "বেবী" else if (wakeWordEnabled) "বেবী!" else "OFF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isWakeWordListening) MintPrimary else bellTint
                        )
                    }
                }

                if (onAiVoiceClick != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MintPrimary, Color(0xFF06B6D4))
                                )
                            )
                            .clickable { onAiVoiceClick() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("header_ai_voice_btn"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Voice Expense",
                            tint = Color(0xFF062322),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = Color(0xFF062322),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "AI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF062322)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(buttonBg)
                        .border(1.dp, buttonBorder, RoundedCornerShape(10.dp))
                        .clickable { onNotificationClick() }
                        .testTag("header_notifications_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = if (unreadNotificationCount > 0) MintPrimary else bellTint,
                            modifier = Modifier.size(19.dp)
                        )
                        if (unreadNotificationCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(RoseExpense)
                            )
                        }
                    }
                }
            }
        }
    }
}
