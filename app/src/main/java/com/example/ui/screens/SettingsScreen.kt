package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.viewmodel.AuthUiState
import com.example.util.AppStrings
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    currentCurrencyCode: String,
    currentCurrencySymbol: String,
    currentLanguage: String,
    isDarkMode: Boolean,
    authUser: FirebaseUser? = null,
    authUiState: AuthUiState = AuthUiState(),
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onBackupToCloud: () -> Unit = {},
    onRestoreFromCloud: () -> Unit = {},
    onDismissAuthMessage: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onCurrencyChange: (code: String, symbol: String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenInstallGuide: () -> Unit,
    onResetDemoData: () -> Unit,
    onWipeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showWipeConfirm by remember { mutableStateOf(false) }

    val cardBg = if (isDarkMode) DarkCardBg else Color.White
    val cardBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    val currencies = listOf(
        Triple("INR", "₹", "Indian Rupee (INR ₹)"),
        Triple("BDT", "৳", "Bangladeshi Taka (BDT ৳)"),
        Triple("USD", "$", "US Dollar (USD $)"),
        Triple("EUR", "€", "Euro (EUR €)"),
        Triple("GBP", "£", "British Pound (GBP £)"),
        Triple("SAR", "﷼", "Saudi Riyal (SAR ﷼)"),
        Triple("AED", "د.إ", "UAE Dirham (AED)")
    )

    val languages = listOf(
        "en" to "English",
        "bn" to "বাংলা (Bengali)",
        "hi" to "हिंदी (Hindi)"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = AppStrings.t("settings", currentLanguage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (currentLanguage == "bn") "জিমেইল লগইন, মডিউল শর্টকাট, থিম ও ব্যাকআপ সেটিংস"
                        else "Gmail account, quick modules, theme mode, language, and backup",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }
        }

        // 0. Google / Gmail Account Login & Cloud Sync Card
        item {
            GmailAccountCard(
                authUser = authUser,
                authUiState = authUiState,
                currentLanguage = currentLanguage,
                isDarkMode = isDarkMode,
                cardBg = cardBg,
                cardBorder = cardBorder,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onSignInClick = onGoogleSignIn,
                onSignOutClick = onGoogleSignOut,
                onBackupClick = onBackupToCloud,
                onRestoreClick = onRestoreFromCloud,
                onDismissMessage = onDismissAuthMessage
            )
        }

        // 1. Featured Quick Navigation Tiles: Analytics & Budgets
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (currentLanguage == "bn") "দ্রুত অ্যাক্সেস মডিউল" else "FEATURED MODULES",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textSecondary,
                    letterSpacing = 0.6.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tile 1: Analytics
                    QuickModuleTile(
                        title = "Analytics",
                        subtitle = if (currentLanguage == "bn") "গ্রাফ ও ট্রেন্ড দেখুন" else "Trends & Charts",
                        icon = Icons.Default.QueryStats,
                        iconTint = Color(0xFF06B6D4),
                        iconBg = Color(0xFF082F3B),
                        isDarkMode = isDarkMode,
                        onClick = { onNavigateToTab("analytics") },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_tile_analytics"
                    )

                    // Tile 2: Budgets
                    QuickModuleTile(
                        title = "Budgets",
                        subtitle = if (currentLanguage == "bn") "মাসিক বাজেট সীমা" else "Limits & Targets",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = MintPrimary,
                        iconBg = Color(0xFF062A24),
                        isDarkMode = isDarkMode,
                        onClick = { onNavigateToTab("budgets") },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_tile_budgets"
                    )
                }
            }
        }

        // 2. Light & Dark Theme Toggle (Compact Icon Selector)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDarkMode) Color(0xFF131D30) else Color(0xFFE2E8F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = if (isDarkMode) MintPrimary else Color(0xFFD97706),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = AppStrings.t("theme_setting", currentLanguage),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = if (isDarkMode) "Dark (Obsidian)" else "Light Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }
                    }

                    // Compact Icon Buttons: [ 🌙 ] [ ☀️ ]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Dark mode small icon button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isDarkMode) MintPrimary
                                    else if (isDarkMode) Color(0xFF131D30)
                                    else Color(0xFFF1F5F9)
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (isDarkMode) MintPrimary else if (isDarkMode) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { if (!isDarkMode) onToggleTheme() }
                                .testTag("theme_btn_dark"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = "Dark Mode",
                                tint = if (isDarkMode) Color(0xFF062322) else textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Light mode small icon button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (!isDarkMode) Color(0xFF00966D)
                                    else Color(0xFF131D30)
                                )
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (!isDarkMode) Color(0xFF00966D) else Color(0xFF1E293B)
                                    ),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { if (isDarkMode) onToggleTheme() }
                                .testTag("theme_btn_light"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = "Light Mode",
                                tint = if (!isDarkMode) Color.White else textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Language Setting (Compact Icon / Badge Selector)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isDarkMode) Color(0xFF09332C) else Color(0xFFD1FAE5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Language,
                                contentDescription = null,
                                tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = AppStrings.t("language_setting", currentLanguage),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = when (currentLanguage) {
                                    "bn" -> "বাংলা"
                                    "hi" -> "हिंदी"
                                    else -> "English"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }
                    }

                    // Compact Icon / Badges for Language: [ EN ] [ বাং ] [ हिं ]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val languageItems = listOf(
                            "en" to "EN",
                            "bn" to "বাং",
                            "hi" to "हिं"
                        )
                        languageItems.forEach { (code, label) ->
                            val isSelected = currentLanguage == code
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MintPrimary
                                        else if (isDarkMode) Color(0xFF131D30)
                                        else Color(0xFFF1F5F9)
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (isSelected) MintPrimary else if (isDarkMode) Color(0xFF1E293B) else Color(0xFFCBD5E1)
                                        ),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onLanguageChange(code) }
                                    .testTag("lang_btn_$code"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    color = if (isSelected) Color(0xFF062322) else textPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Base Currency Setting (Defaulted to INR ₹)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = AppStrings.t("currency_setting", currentLanguage),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = if (currentLanguage == "bn") "ডিফল্ট মুদ্রা হিসেবে INR (₹) সেট করা রয়েছে"
                        else "Default standard currency set to INR (₹ Indian Rupee)",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currencies.forEach { (code, symbol, _) ->
                            val isSelected = currentCurrencyCode == code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MintPrimary
                                        else if (isDarkMode) Color(0xFF131D30)
                                        else Color(0xFFF1F5F9)
                                    )
                                    .clickable { onCurrencyChange(code, symbol) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "$symbol $code",
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal,
                                    color = if (isSelected) Color(0xFF062322) else textPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Additional Management Modules: Categories & Recurring
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (currentLanguage == "bn") "অন্যান্য ক্যাটাগরি ও বিলিং" else "Categories & Subscriptions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsNavRow(
                        title = AppStrings.t("categories", currentLanguage),
                        subtitle = if (currentLanguage == "bn") "ক্যাটাগরি এডিট ও নতুন যোগ করুন" else "Customize categories & subcategories",
                        icon = Icons.Default.Category,
                        isDarkMode = isDarkMode,
                        onClick = { onNavigateToTab("categories") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsNavRow(
                        title = AppStrings.t("recurring", currentLanguage),
                        subtitle = if (currentLanguage == "bn") "বাড়ি ভাড়া ও নিয়মিত বিল" else "Rent, subscriptions, and regular utilities",
                        icon = Icons.Default.Repeat,
                        isDarkMode = isDarkMode,
                        onClick = { onNavigateToTab("recurring") }
                    )
                }
            }
        }

        // 6. Mobile Install Guide Action Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenInstallGuide() },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkMode) Color(0xFF09332C) else Color(0xFFD1FAE5)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color(0xFF062322))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t("install_guide", currentLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) MintPrimary else Color(0xFF064E3B)
                        )
                        Text(
                            text = AppStrings.t("install_guide_desc", currentLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDarkMode) MintPrimary.copy(alpha = 0.8f) else Color(0xFF064E3B).copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // 7. Safe Offline Storage Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDarkMode) Color(0xFF09332C) else Color(0xFFD1FAE5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = AppStrings.t("safe_offline", currentLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = if (currentLanguage == "bn") "আপনার সকল খরচের হিসাব ডিভাইসের নিজস্ব Room ডাটাবেসে সুরক্ষিত।"
                            else "All expenses and budgets are saved locally in on-device Room database.",
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary
                        )
                    }
                }
            }
        }

        // 8. Demo Data & Danger Zone
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (currentLanguage == "bn") "ডাটা ব্যবস্থাপনা" else "Data Management",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                AppStrings.t("reset_demo", currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                if (currentLanguage == "bn") "বাজার, ভাড়া, খাবার ইত্যাদি ডেমো রেকর্ড যোগ করবে" else "Adds realistic sample expense records for testing",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }
                        Button(
                            onClick = onResetDemoData,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDarkMode) Color(0xFF131D30) else Color(0xFFF1F5F9),
                                contentColor = textPrimary
                            )
                        ) {
                            Text("Reload", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                AppStrings.t("wipe_data", currentLanguage),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoseExpense
                            )
                            Text(
                                if (currentLanguage == "bn") "ডাটাবেসের সকল খরচ ও বাজেট স্থায়ীভাবে মুছে ফেলবে" else "Permanently deletes all expenses and budgets",
                                style = MaterialTheme.typography.labelSmall,
                                color = textSecondary
                            )
                        }

                        if (showWipeConfirm) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { showWipeConfirm = false }) {
                                    Text("No", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        onWipeAllData()
                                        showWipeConfirm = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense)
                                ) {
                                    Text("Yes, Clear", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showWipeConfirm = true }
                            ) {
                                Text(AppStrings.t("delete", currentLanguage), fontSize = 11.sp, color = RoseExpense)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val cardBg = if (isDarkMode) DarkCardBg else Color.White
    val cardBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isDarkMode) Color(0xFF09332C) else Color(0xFFD1FAE5)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = textSecondary)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = textSecondary,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun GmailAccountCard(
    authUser: FirebaseUser?,
    authUiState: AuthUiState,
    currentLanguage: String,
    isDarkMode: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val isBn = currentLanguage == "bn"
    val lastSyncedText = remember(authUiState.lastSyncedMillis, currentLanguage) {
        authUiState.lastSyncedMillis?.let { millis ->
            val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            val formatted = fmt.format(Date(millis))
            if (isBn) "সর্বশেষ ব্যাকআপ: $formatted" else "Last backup: $formatted"
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (authUser != null) MintPrimary.copy(alpha = 0.45f) else cardBorder,
                RoundedCornerShape(20.dp)
            )
            .testTag("settings_gmail_account_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (authUser != null && authUser.photoUrl != null) {
                        AsyncImage(
                            model = authUser.photoUrl,
                            contentDescription = authUser.displayName ?: "Profile Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, MintPrimary, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (authUser != null) MintPrimary
                                    else if (isDarkMode) Color(0xFF131D30) else Color(0xFFE2E8F0)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (authUser != null) {
                                val initials = (authUser.displayName ?: authUser.email ?: "G")
                                    .trim()
                                    .take(1)
                                    .uppercase()
                                Text(
                                    text = initials,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF062322)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Mail,
                                    contentDescription = null,
                                    tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (authUser != null) {
                                authUser.displayName?.takeIf { it.isNotBlank() }
                                    ?: if (isBn) "জিমেইল অ্যাকাউন্ট" else "Google Account"
                            } else {
                                if (isBn) "জিমেইল দিয়ে লগইন" else "Google / Gmail Account"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (authUser != null) {
                                authUser.email?.takeIf { it.isNotBlank() } ?: authUser.uid
                            } else {
                                if (isBn) "আপনার হিসাব ক্লাউডে সেভ ও সিঙ্ক করতে লগইন করুন"
                                else "Sign in with Gmail to back up & sync your records"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (authUser != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDarkMode) Color(0xFF09332C) else Color(0xFFD1FAE5))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Signed in",
                            tint = if (isDarkMode) MintPrimary else Color(0xFF047857),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isBn) "লগইন" else "Active",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                        )
                    }
                }
            }

            if (authUiState.statusMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (authUiState.isError) RoseExpense.copy(alpha = 0.14f)
                            else MintPrimary.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (authUiState.isError) RoseExpense.copy(alpha = 0.35f)
                            else MintPrimary.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = authUiState.statusMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (authUiState.isError) RoseExpense else if (isDarkMode) MintPrimary else Color(0xFF047857),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissMessage,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (authUser == null) {
                Button(
                    onClick = onSignInClick,
                    enabled = !authUiState.isSigningIn,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintPrimary,
                        contentColor = Color(0xFF062322)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_google_signin_button")
                ) {
                    if (authUiState.isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF062322)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "লগইন হচ্ছে..." else "Signing in...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF062322)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFF062322)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "জিমেইল দিয়ে লগইন করুন" else "Sign in with Gmail (Google)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color(0xFF062322)
                        )
                    }
                }
            } else {
                if (lastSyncedText != null) {
                    Text(
                        text = lastSyncedText,
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onBackupClick,
                        enabled = !authUiState.isSyncing,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintPrimary,
                            contentColor = Color(0xFF062322)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_cloud_backup_button")
                    ) {
                        if (authUiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF062322)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF062322)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ব্যাকআপ" else "Backup",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062322)
                        )
                    }

                    OutlinedButton(
                        onClick = onRestoreClick,
                        enabled = !authUiState.isSyncing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_cloud_restore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = textPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "রিস্টোর" else "Restore",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSignOutClick,
                    enabled = !authUiState.isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoseExpense.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_google_signout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = RoseExpense
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "সাইন আউট" else "Sign Out",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoseExpense
                    )
                }
            }
        }
    }
}
