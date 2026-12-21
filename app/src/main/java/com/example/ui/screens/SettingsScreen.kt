package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.BuildConfig
import com.example.data.remote.GmailAccountUser
import com.example.ui.components.LegalDocumentTab
import com.example.ui.components.LegalPolicyDialog
import com.example.ui.components.LocalBackupUiState
import com.example.ui.components.SplitBackupRestoreSection
import com.example.ui.viewmodel.AuthUiState
import com.example.util.AppFormatters
import com.example.util.AppStrings

private val SettingsDialogShape26 = RoundedCornerShape(26.dp)
private val SettingsCardShape24 = RoundedCornerShape(24.dp)
private val SettingsCardShape22 = RoundedCornerShape(22.dp)
private val SettingsInsetShape14 = RoundedCornerShape(14.dp)
private val SettingsBtnShape13 = RoundedCornerShape(13.dp)
private val SettingsPillShape12 = RoundedCornerShape(12.dp)
private val SettingsIconShape11 = RoundedCornerShape(11.dp)
private val SettingsIconShape10 = RoundedCornerShape(10.dp)
private val SettingsFullPillShape = RoundedCornerShape(999.dp)

private val SETTINGS_LANGUAGE_ITEMS = listOf(
    Triple("en", "EN", "English"),
    Triple("bn", "বাং", "বাংলা"),
    Triple("hi", "हिं", "हिंदी")
)

@Immutable
private data class GmailUserSummary(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: Uri?
)

@Composable
fun SettingsScreen(
    currentLanguage: String,
    isDarkMode: Boolean,
    isSystemTheme: Boolean = false,
    authUser: GmailAccountUser? = null,
    authUiState: AuthUiState = AuthUiState(),
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onBackupToCloud: () -> Unit = {},
    onRestoreFromCloud: () -> Unit = {},
    onDismissAuthMessage: () -> Unit = {},
    localBackupUiState: LocalBackupUiState = LocalBackupUiState(),
    onExportOfflineBackup: (Uri) -> Unit = {},
    onImportOfflineBackup: (Uri) -> Unit = {},
    onDismissLocalBackupMessage: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onSelectTheme: (Boolean) -> Unit = { desiredDark -> if (desiredDark != isDarkMode) onToggleTheme() },
    onSelectSystemTheme: () -> Unit = {},
    onLanguageChange: (String) -> Unit,
    onNavigateToTab: (String) -> Unit,
    onOpenInstallGuide: () -> Unit,
    onResetDemoData: () -> Unit,
    hasWipePassword: Boolean = false,
    onSetWipePassword: (String) -> Boolean = { false },
    onChangeWipePassword: (String, String) -> Boolean = { _, _ -> false },
    onWipeAllDataWithPassword: (String) -> Boolean = { false },
    notificationsEnabled: Boolean = true,
    budgetAlertsEnabled: Boolean = true,
    dailyReminderEnabled: Boolean = false,
    reminderHour: Int = 21,
    reminderMinute: Int = 0,
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onBudgetAlertsEnabledChange: (Boolean) -> Unit = {},
    onDailyReminderChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSendTestNotification: () -> Unit = {},
    onOpenNotificationsCenter: () -> Unit = {},
    voiceFeedbackEnabled: Boolean = true,
    selectedAiVoiceId: String = "Sulafat",
    isAiSpeaking: Boolean = false,
    isAiSynthesizing: Boolean = false,
    activeVoiceEngineLabel: String = "অফলাইন ভয়েস ইঞ্জিন · ১০০% লোকাল",
    aiVoiceError: String? = null,
    aiLearnedFactsCount: Int = 0,
    onVoiceFeedbackEnabledChange: (Boolean) -> Unit = {},
    onSelectAiVoice: (String) -> Unit = {},
    onPreviewAiVoice: (String) -> Unit = {},
    onStopAiVoice: () -> Unit = {},
    onClearAiMemory: () -> Unit = {},
    recentlyDeletedCount: Int = 0,
    onOpenRecentlyDeleted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val scrollState = rememberScrollState()
    val userSummary = remember(authUser?.uid, authUser?.displayName, authUser?.email, authUser?.photoUrl) {
        authUser?.let {
            GmailUserSummary(
                uid = it.uid,
                displayName = it.displayName,
                email = it.email,
                photoUrl = it.photoUrl
            )
        }
    }
    val onOpenCategories = remember(onNavigateToTab) { { onNavigateToTab("categories") } }
    val onOpenRecurring = remember(onNavigateToTab) { { onNavigateToTab("recurring") } }
    val onSelectDark = remember(onSelectTheme) { { onSelectTheme(true) } }
    val onSelectLight = remember(onSelectTheme) { { onSelectTheme(false) } }
    var activeLegalTab by remember { mutableStateOf<LegalDocumentTab?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Google / Gmail Account Login & Cloud Sync Card (Liquid Glass)
        GmailAccountCard(
            userSummary = userSummary,
            authUiState = authUiState,
            currentLanguage = currentLanguage,
            isDarkMode = isDarkMode,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onSignInClick = onGoogleSignIn,
            onSignOutClick = onGoogleSignOut,
            onBackupClick = onBackupToCloud,
            onRestoreClick = onRestoreFromCloud,
            onDismissMessage = onDismissAuthMessage,
            localBackupUiState = localBackupUiState,
            onExportOfflineBackup = onExportOfflineBackup,
            onImportOfflineBackup = onImportOfflineBackup,
            onDismissLocalBackupMessage = onDismissLocalBackupMessage
        )

        // 2. Light, Dark & System-wise Theme Selector (Liquid Glass Card + Segmented Pills)
        val activeAccentText = if (isDarkMode) MintPrimary else Color(0xFF047857)
        val themeAccent = when {
            isSystemTheme -> if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)
            isDarkMode -> MintPrimary
            else -> Color(0xFFD97706)
        }
        Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer()
                    .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .liquidGlassIconBox(isDarkMode, themeAccent, SettingsIconShape11),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isSystemTheme -> Icons.Default.SettingsBrightness
                                isDarkMode -> Icons.Default.DarkMode
                                else -> Icons.Default.LightMode
                            },
                            contentDescription = null,
                            tint = themeAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppStrings.t("theme_setting", currentLanguage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = when {
                                isSystemTheme -> AppStrings.t("theme_system_desc", currentLanguage)
                                isDarkMode -> AppStrings.t("theme_dark_desc", currentLanguage)
                                else -> AppStrings.t("theme_light_desc", currentLanguage)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary
                        )
                    }
                }

                // 3-way Liquid Glass Theme Pills: [ Dark ] [ Light ] [ System ]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDarkSelected = !isSystemTheme && isDarkMode
                    val isLightSelected = !isSystemTheme && !isDarkMode
                    val isSystemSelected = isSystemTheme

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SettingsBtnShape13,
                                isSelected = isDarkSelected,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onSelectDark)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("theme_btn_dark"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = AppStrings.t("theme_dark", currentLanguage),
                                tint = if (isDarkSelected) activeAccentText else textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppStrings.t("theme_dark", currentLanguage),
                                fontSize = 12.sp,
                                fontWeight = if (isDarkSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isDarkSelected) activeAccentText else textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SettingsBtnShape13,
                                isSelected = isLightSelected,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onSelectLight)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("theme_btn_light"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = AppStrings.t("theme_light", currentLanguage),
                                tint = if (isLightSelected) activeAccentText else textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppStrings.t("theme_light", currentLanguage),
                                fontSize = 12.sp,
                                fontWeight = if (isLightSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isLightSelected) activeAccentText else textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SettingsBtnShape13,
                                isSelected = isSystemSelected,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onSelectSystemTheme)
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("theme_btn_system"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SettingsBrightness,
                                contentDescription = AppStrings.t("theme_system", currentLanguage),
                                tint = if (isSystemSelected) activeAccentText else textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppStrings.t("theme_system", currentLanguage),
                                fontSize = 12.sp,
                                fontWeight = if (isSystemSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSystemSelected) activeAccentText else textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
        }

        // 3. Language Setting (Liquid Glass Card + Pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22)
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
                        .size(38.dp)
                        .liquidGlassIconBox(isDarkMode, MintPrimary, SettingsIconShape11),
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

            // Compact Liquid Glass Badges for Language: [ EN ] [ বাং ] [ हिं ]
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeTextColor = if (isDarkMode) MintPrimary else Color(0xFF047857)
                SETTINGS_LANGUAGE_ITEMS.forEach { (code, label, _) ->
                    val isSelected = currentLanguage == code
                    val onLangClick = remember(onLanguageChange, code) { { onLanguageChange(code) } }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SettingsPillShape12,
                                isSelected = isSelected,
                                accentColor = MintPrimary
                            )
                            .clickable(onClick = onLangClick)
                            .testTag("lang_btn_$code"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                            color = if (isSelected) activeTextColor else textPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // 4. Additional Management Modules: Categories & Recurring (Liquid Glass)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22)
                .padding(16.dp)
        ) {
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
                onClick = onOpenCategories
            )
            Spacer(modifier = Modifier.height(8.dp))
            SettingsNavRow(
                title = AppStrings.t("recurring", currentLanguage),
                subtitle = if (currentLanguage == "bn") "বাড়ি ভাড়া ও নিয়মিত বিল" else "Rent, subscriptions, and regular utilities",
                icon = Icons.Default.Repeat,
                isDarkMode = isDarkMode,
                onClick = onOpenRecurring
            )
        }

        // 7. Safe Offline Storage Card (Liquid Glass)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22, accentTint = MintPrimary)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .liquidGlassIconBox(isDarkMode, MintPrimary, SettingsIconShape11),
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

        // 7.5. Recently Deleted (Liquid Glass Recovery Hub)
        RecentlyDeletedSettingsRow(
            recentlyDeletedCount = recentlyDeletedCount,
            currentLanguage = currentLanguage,
            isDarkMode = isDarkMode,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onClick = onOpenRecentlyDeleted
        )

        // 8. Demo Data & Danger Zone (Liquid Glass — password-protected wipe)
        DataManagementCard(
            currentLanguage = currentLanguage,
            isDarkMode = isDarkMode,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            hasWipePassword = hasWipePassword,
            onSetWipePassword = onSetWipePassword,
            onChangeWipePassword = onChangeWipePassword,
            onWipeAllDataWithPassword = onWipeAllDataWithPassword
        )

        // 9. Privacy Policy & Terms and Conditions (Liquid Glass)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer()
                .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = AppStrings.t("legal_section", currentLanguage),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            SettingsNavRow(
                title = AppStrings.t("privacy_policy", currentLanguage),
                subtitle = AppStrings.t("privacy_policy_desc", currentLanguage),
                icon = Icons.Default.PrivacyTip,
                isDarkMode = isDarkMode,
                modifier = Modifier.testTag("settings_privacy_policy_btn"),
                onClick = { activeLegalTab = LegalDocumentTab.PRIVACY_POLICY }
            )
            SettingsNavRow(
                title = AppStrings.t("terms_conditions", currentLanguage),
                subtitle = AppStrings.t("terms_conditions_desc", currentLanguage),
                icon = Icons.Default.Description,
                isDarkMode = isDarkMode,
                modifier = Modifier.testTag("settings_terms_btn"),
                onClick = { activeLegalTab = LegalDocumentTab.TERMS_AND_CONDITIONS }
            )
            Text(
                text = "Bikash Hisab v${BuildConfig.VERSION_NAME} · bikashchmajhi7@gmail.com",
                style = MaterialTheme.typography.labelSmall,
                color = textSecondary
            )
        }
    }

    activeLegalTab?.let { initialTab ->
        LegalPolicyDialog(
            initialTab = initialTab,
            currentLanguage = currentLanguage,
            isDarkMode = isDarkMode,
            onDismiss = { activeLegalTab = null }
        )
    }
}

@Composable
private fun RecentlyDeletedSettingsRow(
    recentlyDeletedCount: Int,
    currentLanguage: String,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    val activeAccent = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val badgeAccent = if (recentlyDeletedCount > 0) RoseExpense else MintPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .graphicsLayer()
            .liquidGlassCard(
                isDarkMode = isDarkMode,
                shape = SettingsCardShape22,
                accentTint = if (recentlyDeletedCount > 0) RoseExpense else MintPrimary
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_recently_deleted_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .liquidGlassIconBox(isDarkMode, badgeAccent, SettingsIconShape11),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.RestoreFromTrash,
                contentDescription = AppStrings.t("recently_deleted", currentLanguage),
                tint = if (recentlyDeletedCount > 0) RoseExpense else activeAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = AppStrings.t("recently_deleted", currentLanguage),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
            Text(
                text = AppStrings.t("recently_deleted_desc", currentLanguage),
                style = MaterialTheme.typography.labelSmall,
                color = textSecondary
            )
        }

        Box(
            modifier = Modifier
                .liquidGlassPill(
                    isDarkMode = isDarkMode,
                    shape = SettingsFullPillShape,
                    isSelected = recentlyDeletedCount > 0,
                    accentColor = badgeAccent
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = recentlyDeletedCount.toString(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (recentlyDeletedCount > 0) RoseExpense else textSecondary
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = textSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

private enum class WipePasswordDialogMode {
    SET_FIRST,
    VERIFY_DELETE,
    CHANGE_PASSWORD
}

@Composable
private fun DataManagementCard(
    currentLanguage: String,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    hasWipePassword: Boolean,
    onSetWipePassword: (String) -> Boolean,
    onChangeWipePassword: (String, String) -> Boolean,
    onWipeAllDataWithPassword: (String) -> Boolean
) {
    var showPasswordDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassCard(isDarkMode = isDarkMode, shape = SettingsCardShape22, accentTint = RoseExpense)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (currentLanguage) {
                    "bn" -> "ডাটা ব্যবস্থাপনা"
                    "hi" -> "डेटा प्रबंधन"
                    else -> "Data Management"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )

            Row(
                modifier = Modifier
                    .liquidGlassPill(
                        isDarkMode = isDarkMode,
                        shape = SettingsFullPillShape,
                        isSelected = hasWipePassword,
                        accentColor = if (hasWipePassword) MintPrimary else RoseExpense
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (hasWipePassword) {
                        if (isDarkMode) MintPrimary else Color(0xFF047857)
                    } else {
                        RoseExpense
                    },
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = when {
                        hasWipePassword && currentLanguage == "bn" -> "পাসওয়ার্ড সুরক্ষিত"
                        hasWipePassword && currentLanguage == "hi" -> "पासवर्ड सुरक्षित"
                        hasWipePassword -> "Password Protected"
                        currentLanguage == "bn" -> "পাসওয়ার্ড আবশ্যক"
                        currentLanguage == "hi" -> "पासवर्ड आवश्यक"
                        else -> "Password Required"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasWipePassword) {
                        if (isDarkMode) MintPrimary else Color(0xFF047857)
                    } else {
                        RoseExpense
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    AppStrings.t("wipe_data", currentLanguage),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoseExpense
                )
                Text(
                    when (currentLanguage) {
                        "bn" -> "ডাটাবেসের সকল খরচ ও বাজেট স্থায়ীভাবে মুছে ফেলবে (পাসওয়ার্ড প্রয়োজন)"
                        "hi" -> "डेटाबेस के सभी खर्च और बजट स्थायी रूप से हटा देगा (पासवर्ड आवश्यक)"
                        else -> "Permanently deletes all expenses and budgets (password required)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .liquidGlassPill(isDarkMode, SettingsPillShape12, isSelected = true, accentColor = RoseExpense)
                    .clickable { showPasswordDialog = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("settings_wipe_data_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = RoseExpense,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        AppStrings.t("delete", currentLanguage),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoseExpense
                    )
                }
            }
        }
    }

    if (showPasswordDialog) {
        WipeDataPasswordDialog(
            currentLanguage = currentLanguage,
            isDarkMode = isDarkMode,
            hasWipePassword = hasWipePassword,
            onDismiss = { showPasswordDialog = false },
            onSetWipePassword = onSetWipePassword,
            onChangeWipePassword = onChangeWipePassword,
            onWipeAllDataWithPassword = onWipeAllDataWithPassword
        )
    }
}

@Composable
private fun WipeDataPasswordDialog(
    currentLanguage: String,
    isDarkMode: Boolean,
    hasWipePassword: Boolean,
    onDismiss: () -> Unit,
    onSetWipePassword: (String) -> Boolean,
    onChangeWipePassword: (String, String) -> Boolean,
    onWipeAllDataWithPassword: (String) -> Boolean
) {
    val isBn = currentLanguage == "bn"
    val isHi = currentLanguage == "hi"
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    var mode by remember(hasWipePassword) {
        mutableStateOf(
            if (hasWipePassword) WipePasswordDialogMode.VERIFY_DELETE
            else WipePasswordDialogMode.SET_FIRST
        )
    }
    var passwordInput by remember { mutableStateOf("") }
    var oldPasswordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showOldPassword by remember { mutableStateOf(false) }
    var showNewPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoBannerMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassDialog(isDarkMode = isDarkMode, shape = SettingsDialogShape26)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .liquidGlassIconBox(
                            isDarkMode = isDarkMode,
                            accentColor = if (mode == WipePasswordDialogMode.VERIFY_DELETE) RoseExpense else MintPrimary,
                            shape = SettingsIconShape11
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (mode == WipePasswordDialogMode.VERIFY_DELETE) {
                            RoseExpense
                        } else if (isDarkMode) {
                            MintPrimary
                        } else {
                            Color(0xFF047857)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = when (mode) {
                        WipePasswordDialogMode.SET_FIRST -> when {
                            isBn -> "ডাটা ডিলিট পাসওয়ার্ড সেট করুন"
                            isHi -> "डेटा डिलीट पासवर्ड सेट करें"
                            else -> "Set Data Delete Password"
                        }
                        WipePasswordDialogMode.VERIFY_DELETE -> when {
                            isBn -> "ডিলিট করতে পাসওয়ার্ড দিন"
                            isHi -> "डिलीट करने के लिए पासवर्ड दर्ज करें"
                            else -> "Enter Password to Delete"
                        }
                        WipePasswordDialogMode.CHANGE_PASSWORD -> when {
                            isBn -> "ডিলিট পাসওয়ার্ড পরিবর্তন"
                            isHi -> "डिलीट पासवर्ड बदलें"
                            else -> "Change Delete Password"
                        }
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            if (infoBannerMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode, SettingsPillShape12, accentTint = MintPrimary)
                        .padding(10.dp)
                ) {
                    Text(
                        text = infoBannerMessage!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInset(
                        isDarkMode = isDarkMode,
                        shape = SettingsPillShape12,
                        accentTint = if (mode == WipePasswordDialogMode.VERIFY_DELETE) RoseExpense else MintPrimary
                    )
                    .padding(10.dp)
            ) {
                Text(
                    text = when (mode) {
                        WipePasswordDialogMode.SET_FIRST -> when {
                            isBn -> "প্রথমে একটি পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর) সেট করুন। পাসওয়ার্ড ছাড়া ডাটা ডিলিট করা যাবে না।"
                            isHi -> "पहले कम से कम 4 अक्षरों का पासवर्ड सेट करें। बिना पासवर्ड के डेटा डिलीट नहीं होगा।"
                            else -> "Create a password (at least 4 characters). Data cannot be deleted without entering this password."
                        }
                        WipePasswordDialogMode.VERIFY_DELETE -> when {
                            isBn -> "সতর্কতা: এটি সকল খরচ ও বাজেট স্থায়ীভাবে মুছে ফেলবে। ডিলিট করতে পাসওয়ার্ড লিখুন।"
                            isHi -> "चेतावनी: यह सभी खर्च और बजट स्थायी रूप से हटा देगा। पुष्टि के लिए पासवर्ड दर्ज करें।"
                            else -> "Warning: This permanently deletes all expenses and budgets. Enter your password to confirm."
                        }
                        WipePasswordDialogMode.CHANGE_PASSWORD -> when {
                            isBn -> "পুরানো পাসওয়ার্ড ও নতুন পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর) দিন।"
                            isHi -> "पुराना पासवर्ड और नया पासवर्ड (कम से कम 4 अक्षर) दर्ज करें।"
                            else -> "Enter your current password and choose a new password (at least 4 characters)."
                        }
                    },
                    fontSize = 12.sp,
                    color = if (mode == WipePasswordDialogMode.VERIFY_DELETE) RoseExpense else textSecondary
                )
            }

            when (mode) {
                WipePasswordDialogMode.SET_FIRST -> {
                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = {
                            newPasswordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "নতুন পাসওয়ার্ড"
                                    isHi -> "नया पासवर्ड"
                                    else -> "New Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                Icon(
                                    imageVector = if (showNewPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_setup_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = {
                            confirmPasswordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "পাসওয়ার্ড আবার লিখুন"
                                    isHi -> "पासवर्ड फिर से लिखें"
                                    else -> "Confirm Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_setup_confirm_input")
                    )
                }

                WipePasswordDialogMode.VERIFY_DELETE -> {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "পাসওয়ার্ড লিখুন"
                                    isHi -> "पासवर्ड दर्ज करें"
                                    else -> "Enter Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_data_password_input")
                    )
                }

                WipePasswordDialogMode.CHANGE_PASSWORD -> {
                    OutlinedTextField(
                        value = oldPasswordInput,
                        onValueChange = {
                            oldPasswordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "পুরানো পাসওয়ার্ড"
                                    isHi -> "पुराना पासवर्ड"
                                    else -> "Current Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showOldPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showOldPassword = !showOldPassword }) {
                                Icon(
                                    imageVector = if (showOldPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_change_old_password_input")
                    )

                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = {
                            newPasswordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "নতুন পাসওয়ার্ড"
                                    isHi -> "नया पासवर्ड"
                                    else -> "New Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                Icon(
                                    imageVector = if (showNewPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_change_new_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = {
                            confirmPasswordInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                when {
                                    isBn -> "নতুন পাসওয়ার্ড আবার লিখুন"
                                    isHi -> "नया पासवर्ड फिर से लिखें"
                                    else -> "Confirm New Password"
                                }
                            )
                        },
                        singleLine = true,
                        shape = SettingsInsetShape14,
                        colors = liquidGlassTextFieldColors(isDarkMode),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wipe_change_confirm_password_input")
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RoseExpense,
                    modifier = Modifier.testTag("wipe_data_password_error")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mode == WipePasswordDialogMode.VERIFY_DELETE) {
                    TextButton(
                        onClick = {
                            oldPasswordInput = ""
                            newPasswordInput = ""
                            confirmPasswordInput = ""
                            errorMessage = null
                            infoBannerMessage = null
                            mode = WipePasswordDialogMode.CHANGE_PASSWORD
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = when {
                                isBn -> "পাসওয়ার্ড বদলান"
                                isHi -> "पासवर्ड बदलें"
                                else -> "Change Password"
                            },
                            fontSize = 11.5.sp,
                            color = textSecondary
                        )
                    }
                } else if (mode == WipePasswordDialogMode.CHANGE_PASSWORD) {
                    TextButton(
                        onClick = {
                            passwordInput = ""
                            errorMessage = null
                            mode = WipePasswordDialogMode.VERIFY_DELETE
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = when {
                                isBn -> "পিছনে যান"
                                isHi -> "वापस"
                                else -> "Back"
                            },
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wipe_data_cancel_btn")
                    ) {
                        Text(
                            text = when {
                                isBn -> "বাতিল"
                                isHi -> "रद्द करें"
                                else -> "Cancel"
                            },
                            color = textSecondary
                        )
                    }

                    when (mode) {
                        WipePasswordDialogMode.SET_FIRST -> {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .liquidGlassButton(isDarkMode, SettingsPillShape12, MintPrimary)
                                    .clickable {
                                        when {
                                            newPasswordInput.isBlank() || newPasswordInput.length < 4 -> {
                                                errorMessage = when {
                                                    isBn -> "কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন।"
                                                    isHi -> "कम से कम 4 अक्षरों का पासवर्ड दर्ज करें।"
                                                    else -> "Password must be at least 4 characters."
                                                }
                                            }
                                            newPasswordInput != confirmPasswordInput -> {
                                                errorMessage = when {
                                                    isBn -> "দুটি পাসওয়ার্ড মেলেনি!"
                                                    isHi -> "दोनों पासवर्ड मेल नहीं खाते!"
                                                    else -> "Passwords do not match."
                                                }
                                            }
                                            !onSetWipePassword(newPasswordInput) -> {
                                                errorMessage = when {
                                                    isBn -> "পাসওয়ার্ড সেট করা যায়নি।"
                                                    isHi -> "पासवर्ड सेव नहीं हो सका।"
                                                    else -> "Could not save password."
                                                }
                                            }
                                            else -> {
                                                newPasswordInput = ""
                                                confirmPasswordInput = ""
                                                passwordInput = ""
                                                errorMessage = null
                                                infoBannerMessage = when {
                                                    isBn -> "পাসওয়ার্ড সেট হয়েছে! ডিলিট করতে নিচে পাসওয়ার্ড দিন।"
                                                    isHi -> "पासवर्ड सेट हो गया! डिलीट करने के लिए नीचे पासवर्ड लिखें।"
                                                    else -> "Password saved! Enter it below to confirm deletion."
                                                }
                                                mode = WipePasswordDialogMode.VERIFY_DELETE
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("wipe_setup_save_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isBn -> "সেট করুন"
                                        isHi -> "सेव करें"
                                        else -> "Set Password"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF062322)
                                )
                            }
                        }

                        WipePasswordDialogMode.VERIFY_DELETE -> {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .liquidGlassButton(isDarkMode, SettingsPillShape12, RoseExpense, Color(0xFFBE123C))
                                    .clickable {
                                        if (passwordInput.isEmpty()) {
                                            errorMessage = when {
                                                isBn -> "পাসওয়ার্ড না দিলে ডাটা ডিলিট হবে না।"
                                                isHi -> "बिना पासवर्ड डाले डेटा डिलीट नहीं होगा।"
                                                else -> "Please enter your password to delete."
                                            }
                                        } else if (onWipeAllDataWithPassword(passwordInput)) {
                                            onDismiss()
                                        } else {
                                            errorMessage = when {
                                                isBn -> "ভুল পাসওয়ার্ড! ডাটা ডিলিট করা হয়নি।"
                                                isHi -> "गलत पासवर्ड! डेटा डिलीट नहीं किया गया।"
                                                else -> "Incorrect password. Data was not deleted."
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("wipe_data_confirm_delete_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isBn -> "ডিলিট করুন"
                                        isHi -> "डिलीट करें"
                                        else -> "Delete"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        WipePasswordDialogMode.CHANGE_PASSWORD -> {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .liquidGlassButton(isDarkMode, SettingsPillShape12, MintPrimary)
                                    .clickable {
                                        when {
                                            oldPasswordInput.isEmpty() -> {
                                                errorMessage = when {
                                                    isBn -> "পুরানো পাসওয়ার্ড লিখুন।"
                                                    isHi -> "पुराना पासवर्ड दर्ज करें।"
                                                    else -> "Enter your current password."
                                                }
                                            }
                                            newPasswordInput.isBlank() || newPasswordInput.length < 4 -> {
                                                errorMessage = when {
                                                    isBn -> "নতুন পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"
                                                    isHi -> "नया पासवर्ड कम से कम 4 अक्षरों का होना चाहिए।"
                                                    else -> "New password must be at least 4 characters."
                                                }
                                            }
                                            newPasswordInput != confirmPasswordInput -> {
                                                errorMessage = when {
                                                    isBn -> "নতুন পাসওয়ার্ড দুটি মেলেনি।"
                                                    isHi -> "नया पासवर्ड मेल नहीं खा रहा।"
                                                    else -> "New passwords do not match."
                                                }
                                            }
                                            !onChangeWipePassword(oldPasswordInput, newPasswordInput) -> {
                                                errorMessage = when {
                                                    isBn -> "পুরানো পাসওয়ার্ড ভুল হয়েছে।"
                                                    isHi -> "पुराना पासवर्ड गलत है।"
                                                    else -> "Current password is incorrect."
                                                }
                                            }
                                            else -> {
                                                oldPasswordInput = ""
                                                newPasswordInput = ""
                                                confirmPasswordInput = ""
                                                passwordInput = ""
                                                errorMessage = null
                                                infoBannerMessage = when {
                                                    isBn -> "পাসওয়ার্ড পরিবর্তন হয়েছে! ডিলিট করতে নতুন পাসওয়ার্ড দিন।"
                                                    isHi -> "पासवर्ड बदल दिया गया! डिलीट करने के लिए नया पासवर्ड डालें।"
                                                    else -> "Password updated! Enter the new password to delete."
                                                }
                                                mode = WipePasswordDialogMode.VERIFY_DELETE
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("wipe_change_save_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        isBn -> "আপডেট"
                                        isHi -> "अपडेट"
                                        else -> "Update"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF062322)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .liquidGlassInset(isDarkMode, SettingsInsetShape14)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .liquidGlassIconBox(isDarkMode, MintPrimary, SettingsIconShape10),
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
    userSummary: GmailUserSummary?,
    authUiState: AuthUiState,
    currentLanguage: String,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDismissMessage: () -> Unit,
    localBackupUiState: LocalBackupUiState = LocalBackupUiState(),
    onExportOfflineBackup: (Uri) -> Unit = {},
    onImportOfflineBackup: (Uri) -> Unit = {},
    onDismissLocalBackupMessage: () -> Unit = {}
) {
    val lastSyncedText = remember(authUiState.lastSyncedMillis, currentLanguage) {
        authUiState.lastSyncedMillis?.let { millis ->
            val formatted = AppFormatters.formatDateTimeMillis(millis)
            AppStrings.pick(currentLanguage, "Online backup: $formatted", "অনলাইন ব্যাকআপ: $formatted", "ऑनलाइन बैकअप: $formatted")
        }
    }

    val isOnlineBright = userSummary != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer()
            .liquidGlassCard(
                isDarkMode = isDarkMode,
                shape = SettingsCardShape24,
                accentTint = if (userSummary != null) MintPrimary else null,
                highlighted = userSummary != null
            )
            .padding(16.dp)
            .testTag("settings_gmail_account_card"),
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
                    if (userSummary != null && userSummary.photoUrl != null) {
                        val context = LocalContext.current
                        val avatarPx = with(LocalDensity.current) { 44.dp.roundToPx() }
                        val photoRequest = remember(context, userSummary.photoUrl, avatarPx) {
                            ImageRequest.Builder(context)
                                .data(userSummary.photoUrl)
                                .size(avatarPx)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = photoRequest,
                            contentDescription = userSummary.displayName ?: "Profile Photo",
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
                                .then(
                                    if (userSummary != null) Modifier.liquidGlassButton(isDarkMode, CircleShape, MintPrimary)
                                    else Modifier.liquidGlassIconBox(isDarkMode, MintPrimary, CircleShape)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (userSummary != null) {
                                val initials = (userSummary.displayName ?: userSummary.email ?: "G")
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
                            text = if (userSummary != null) {
                                userSummary.displayName?.takeIf { it.isNotBlank() }
                                    ?: AppStrings.pick(currentLanguage, "Google Account", "জিমেইল অ্যাকাউন্ট", "गूगल अकाउंट")
                            } else {
                                AppStrings.pick(currentLanguage, "Google / Gmail Account", "জিমেইল দিয়ে লগইন", "जीमेल से लॉगिन करें")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (userSummary != null) {
                                userSummary.email?.takeIf { it.isNotBlank() } ?: userSummary.uid
                            } else {
                                AppStrings.pick(
                                    currentLanguage,
                                    "Tap Sign In to sync your records online",
                                    "অনলাইনে সিঙ্ক করতে সাইন ইনে ট্যাপ করুন",
                                    "ऑनलाइन सिंक के लिए साइन इन पर टैप करें"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Direct Sign In (when signed out) / Sign Out (when signed in) Pill
                val pillAccent = if (isOnlineBright) RoseExpense else MintPrimary
                val pillFg = if (isOnlineBright) {
                    RoseExpense
                } else if (isDarkMode) {
                    MintPrimary
                } else {
                    Color(0xFF047857)
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(SettingsFullPillShape)
                        .clickable(enabled = !authUiState.isSigningIn && !authUiState.isSyncing) {
                            if (userSummary == null) onSignInClick() else onSignOutClick()
                        }
                        .testTag("gmail_online_status_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SettingsFullPillShape,
                                isSelected = true,
                                accentColor = pillAccent
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (authUiState.isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.6.dp,
                                color = pillFg
                            )
                        } else {
                            Icon(
                                imageVector = if (isOnlineBright) Icons.AutoMirrored.Filled.Logout else Icons.Default.AccountCircle,
                                contentDescription = if (isOnlineBright) {
                                    AppStrings.pick(currentLanguage, "Sign Out", "সাইন আউট", "साइन आउट")
                                } else {
                                    AppStrings.pick(currentLanguage, "Sign In", "সাইন ইন", "साइन इन")
                                },
                                tint = pillFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (authUiState.isSigningIn) {
                                AppStrings.pick(currentLanguage, "Signing in...", "লগইন হচ্ছে...", "लॉगिन...")
                            } else if (isOnlineBright) {
                                AppStrings.pick(currentLanguage, "Sign Out", "সাইন আউট", "साइन आउट")
                            } else {
                                AppStrings.pick(currentLanguage, "Sign In", "সাইন ইন", "साइन इन")
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = pillFg,
                            maxLines = 1
                        )
                    }
                }
            }

            if (authUiState.statusMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (authUiState.isError) RoseExpense.copy(alpha = 0.14f)
                            else MintPrimary.copy(alpha = 0.14f),
                            SettingsPillShape12
                        )
                        .border(
                            1.dp,
                            if (authUiState.isError) RoseExpense.copy(alpha = 0.35f)
                            else MintPrimary.copy(alpha = 0.35f),
                            SettingsPillShape12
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
                    IconButton(onClick = onDismissMessage) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (userSummary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (authUiState.isAutoBackingUp) {
                            AppStrings.pick(currentLanguage, "Auto-backing up changes...", "পরিবর্তন অটো ব্যাকআপ হচ্ছে...", "बदलाव ऑटो बैकअप हो रहे हैं...")
                        } else if (authUiState.hasPendingOfflineBackup) {
                            AppStrings.pick(
                                currentLanguage,
                                "Offline changes queued — will auto-backup when online",
                                "অফলাইন পরিবর্তন সেভ আছে — ইন্টারনেট পেলেই অটো ব্যাকআপ হবে",
                                "ऑफ़लाइन बदलाव सेव हैं — इंटरनेट आने पर ऑटो बैकअप होगा"
                            )
                        } else {
                            AppStrings.pick(
                                currentLanguage,
                                "Auto-backup ON for everything (Data, Trash & Password)",
                                "সব ডাটা, Recently Deleted ও পাসওয়ার্ড অটো ব্যাকআপ চালু",
                                "सभी डेटा, ट्रैश और पासवर्ड का ऑटो बैकअप चालू"
                            )
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (authUiState.hasPendingOfflineBackup && !authUiState.isAutoBackingUp) {
                            Color(0xFFF59E0B)
                        } else if (isDarkMode) MintPrimary else Color(0xFF047857)
                    )
                    if (authUiState.isAutoBackingUp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = if (isDarkMode) MintPrimary else Color(0xFF047857)
                        )
                    }
                }
                if (lastSyncedText != null) {
                    Text(
                        text = lastSyncedText,
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
            }

            // Two-button Backup | Restore controls (each split into Online | Offline)
            SplitBackupRestoreSection(
                isSignedIn = userSummary != null,
                isOnlineBackingUp = authUiState.isBackingUp || (authUiState.isSyncing && !authUiState.isRestoring),
                isOnlineRestoring = authUiState.isRestoring,
                localBackupUiState = localBackupUiState,
                currentLanguage = currentLanguage,
                isDarkMode = isDarkMode,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                onOnlineBackupClick = if (userSummary != null) onBackupClick else onSignInClick,
                onOnlineRestoreClick = if (userSummary != null) onRestoreClick else onSignInClick,
                onExportOfflineToUri = onExportOfflineBackup,
                onImportOfflineFromUri = onImportOfflineBackup,
                onDismissLocalMessage = onDismissLocalBackupMessage
            )
    }
}


