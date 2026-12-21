package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill

private val InstallDialogShape26 = RoundedCornerShape(26.dp)
private val InstallBannerShape16 = RoundedCornerShape(16.dp)
private val InstallStepShape14 = RoundedCornerShape(14.dp)
private val InstallIconShape12 = RoundedCornerShape(12.dp)

@Composable
fun InstallGuideDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    language: String,
    isDarkMode: Boolean = true
) {
    if (!isOpen) return

    val textPrimary = if (isDarkMode) Color.White else SlateTextPrimary
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else SlateTextSecondary
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)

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
                    shape = InstallDialogShape26,
                    accentTint = MintPrimary
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, InstallIconShape12),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = accentMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (language == "bn") "মোবাইলে ইনস্টল করার নিয়ম" else "Mobile Install Guide",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = textPrimary
                        )
                    }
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

                // Benefit Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, InstallBannerShape16, accentTint = MintPrimary)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = accentMint)
                        Text(
                            text = if (language == "bn") "১০০% অফলাইন এবং কোনো ইন্টারনেট ছাড়াই আপনার নিজস্ব ডিভাইসে সুরক্ষিতভাবে চলবে।"
                            else "100% offline, local database, perfectly safe and reliable on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val steps = if (language == "bn") listOf(
                    "১. APK ডাউনলোড করুন" to "অ্যাপটির APK ফাইলটি আপনার ফোনে ডাউনলোড বা ট্রান্সফার করে নিন।",
                    "২. মোবাইলে ফাইলটি ওপেন করুন" to "ডাউনলোড হওয়া APK ফাইলটির উপর ট্যাপ করুন। ফোনে প্রথমবারের জন্য 'Install from unknown sources' অনুমতি চাইলে Allow বা Enable করুন।",
                    "৩. ইন্সটল সম্পন্ন করুন" to "Install বাটনে চাপুন। কয়েক সেকেন্ডের মধ্যে আপনার ফোনের হোমস্ক্রিন ও অ্যাপ লিস্টে 'বিকাশ হিসাব' যুক্ত হয়ে যাবে।",
                    "৪. নিশ্চিন্তে ব্যবহার করুন" to "কোনো ধরনের এরর বা ঝামেলা ছাড়াই প্রতিদিনের বাজার, ভাড়া, বিল ও খরচ নির্ভুলভাবে ট্র্যাক করুন।"
                ) else listOf(
                    "1. Download APK" to "Download or transfer the Bikash Hisab APK file onto your Android device.",
                    "2. Tap to Install on Phone" to "Open the downloaded APK on your Android phone. If prompted, allow 'Install from Unknown Sources'.",
                    "3. Complete Setup" to "Tap 'Install'. In seconds, 'Bikash Hisab' will be added to your home screen and app launcher.",
                    "4. Enjoy 100% Offline" to "Track daily groceries, food, bills, rents and budgets with zero lag and zero errors."
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    steps.forEachIndexed { index, (title, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode, InstallStepShape14)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .liquidGlassButton(isDarkMode, CircleShape, MintPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = Color(0xFF062322),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .liquidGlassButton(isDarkMode, InstallStepShape14, MintPrimary)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (language == "bn") "বুঝেছি (Got It)" else "Close",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF062322),
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
