package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OnEmeraldContainer

@Composable
fun InstallGuideDialog(
    isOpen: Boolean,
    onClose: () -> Unit,
    language: String
) {
    if (!isOpen) return

    Dialog(onDismissRequest = onClose) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = OnEmeraldContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (language == "bn") "মোবাইলে ইনস্টল করার নিয়ম" else "Mobile Install Guide",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Benefit Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldContainer)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = OnEmeraldContainer)
                        Text(
                            text = if (language == "bn") "১০০% অফলাইন এবং কোনো ইন্টারনেট ছাড়াই আপনার নিজস্ব ডিভাইসে সুরক্ষিতভাবে চলবে।"
                            else "100% offline, local database, perfectly safe and reliable on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Steps in Bengali
                val steps = if (language == "bn") listOf(
                    "১. APK ডাউনলোড করুন" to "AI Studio-এর উপরের ডানপাশের সেটিংস মেনু (Settings) থেকে 'Generate APK' অথবা 'Export as ZIP' এ ক্লিক করে ডাউনলোড করুন।",
                    "২. মোবাইলে ফাইলটি ওপেন করুন" to "ডাউনলোড হওয়া APK ফাইলটির উপর ট্যাপ করুন। ফোনে প্রথমবারের জন্য 'Install from unknown sources' অনুমতি চাইলে Allow বা Enable করুন।",
                    "৩. ইন্সটল সম্পন্ন করুন" to "Install বাটনে চাপুন। কয়েক সেকেন্ডের মধ্যে আপনার ফোনের হোমস্ক্রিন ও অ্যাপ লিস্টে 'বিকাশ হিসাব' যুক্ত হয়ে যাবে।",
                    "৪. নিশ্চিন্তে ব্যবহার করুন" to "কোনো ধরনের এরর বা ঝামেলা ছাড়াই প্রতিদিনের বাজার, ভাড়া, বিল ও খরচ নির্ভুলভাবে ট্র্যাক করুন।"
                ) else listOf(
                    "1. Download APK / Build" to "From the AI Studio top-right settings menu, click 'Generate APK' or 'Export Project' to get the APK.",
                    "2. Tap to Install on Phone" to "Open the downloaded APK on your Android phone. If prompted, allow 'Install from Unknown Sources'.",
                    "3. Complete Setup" to "Tap 'Install'. In seconds, 'Bikash Hisab' will be added to your home screen and app launcher.",
                    "4. Enjoy 100% Offline" to "Track daily groceries, food, bills, rents and budgets with zero lag and zero errors."
                )

                steps.forEachIndexed { index, (title, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (language == "bn") "বুঝেছি (Got It)" else "Close",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
