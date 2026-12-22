package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class LocalBackupUiState(
    val isWorking: Boolean = false,
    val isBackingUp: Boolean = false,
    val isRestoring: Boolean = false,
    val lastLocalBackupMillis: Long? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

/**
 * Side-by-side Online | Offline controls:
 * Both Online (left) and Offline (right) are divided down the center by a vertical line into
 * [ Backup | Restore ] — direct clicks start Online or Offline backup/restore with NO mode popup.
 */
@Composable
fun SplitBackupRestoreSection(
    isSignedIn: Boolean,
    isOnlineBackingUp: Boolean,
    isOnlineRestoring: Boolean,
    localBackupUiState: LocalBackupUiState,
    currentLanguage: String,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    onOnlineBackupClick: () -> Unit,
    onOnlineRestoreClick: () -> Unit,
    onExportOfflineToUri: (Uri) -> Unit,
    onImportOfflineFromUri: (Uri) -> Unit,
    onDismissLocalMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            onExportOfflineToUri(uri)
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val isBn = currentLanguage == "bn"
    val isHi = currentLanguage == "hi"
    val mintText = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val errorText = if (isDarkMode) Color(0xFFFCA5A5) else Color(0xFFBE123C)
    val lineColor = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
    val backupBorderColor = if (isDarkMode) MintPrimary.copy(alpha = 0.40f) else Color(0xFF059669).copy(alpha = 0.35f)
    val restoreBorderColor = lineColor
    val anyBusy = isOnlineBackingUp || isOnlineRestoring || localBackupUiState.isWorking

    val onlineLabel = AppStrings.pick(currentLanguage, "Online", "অনলাইন", "ऑनलाइन")
    val offlineLabel = AppStrings.pick(currentLanguage, "Offline", "অফলাইন", "ऑफलाइन")
    val backupLabel = AppStrings.pick(currentLanguage, "Backup", "ব্যাকআপ", "बैकअप")
    val restoreLabel = AppStrings.pick(currentLanguage, "Restore", "রিস্টোর", "रीस्टोर")

    val lastOfflineLabel = remember(localBackupUiState.lastLocalBackupMillis, currentLanguage) {
        val ts = localBackupUiState.lastLocalBackupMillis ?: return@remember null
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(ts))
        when {
            isBn -> "অফলাইন ব্যাকআপ: $fmt"
            isHi -> "ऑफलाइन बैकअप: $fmt"
            else -> "Offline backup: $fmt"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. ONLINE BOX — divided down the center into Backup | Restore (NO popup)
            SplitOptionBox(
                title = onlineLabel,
                headerIcon = Icons.Default.Cloud,
                leftLabel = backupLabel,
                rightLabel = restoreLabel,
                leftIcon = Icons.Default.CloudUpload,
                rightIcon = Icons.Default.CloudDownload,
                headerColor = mintText,
                leftIconTint = mintText,
                rightIconTint = textSecondary,
                borderColor = backupBorderColor,
                lineColor = lineColor,
                mintText = mintText,
                textPrimary = textPrimary,
                contentAlpha = if (isSignedIn) 1f else 0.72f,
                isLeftLoading = isOnlineBackingUp,
                isRightLoading = isOnlineRestoring,
                enabled = !anyBusy,
                isDarkMode = isDarkMode,
                onLeftClick = onOnlineBackupClick,
                onRightClick = onOnlineRestoreClick,
                leftTestTag = "settings_cloud_backup_button",
                rightTestTag = "settings_cloud_restore_button",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // 2. OFFLINE BOX — divided down the center into Backup | Restore (NO popup)
            SplitOptionBox(
                title = offlineLabel,
                headerIcon = Icons.Default.CloudOff,
                leftLabel = backupLabel,
                rightLabel = restoreLabel,
                leftIcon = Icons.Default.CloudUpload,
                rightIcon = Icons.Default.CloudDownload,
                headerColor = textPrimary,
                leftIconTint = mintText,
                rightIconTint = textSecondary,
                borderColor = restoreBorderColor,
                lineColor = lineColor,
                mintText = mintText,
                textPrimary = textPrimary,
                contentAlpha = 1f,
                isLeftLoading = localBackupUiState.isBackingUp,
                isRightLoading = localBackupUiState.isRestoring,
                enabled = !anyBusy,
                isDarkMode = isDarkMode,
                onLeftClick = {
                    val dateStr = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
                    createBackupLauncher.launch("BikashHisab_Backup_$dateStr.zip")
                },
                onRightClick = {
                    openRestoreLauncher.launch(
                        arrayOf(
                            "application/zip",
                            "application/x-zip-compressed",
                            "application/octet-stream"
                        )
                    )
                },
                leftTestTag = "offline_backup_export_btn",
                rightTestTag = "offline_backup_restore_btn",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        if (lastOfflineLabel != null) {
            Text(
                text = lastOfflineLabel,
                fontSize = 11.sp,
                color = textSecondary
            )
        }

        // Offline backup/restore status banner
        localBackupUiState.statusMessage?.let { msg ->
            val bgColor = if (localBackupUiState.isError) RoseExpense.copy(alpha = 0.14f) else MintPrimary.copy(alpha = 0.14f)
            val fgColor = if (localBackupUiState.isError) errorText else mintText
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = msg,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = fgColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismissLocalMessage) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss message",
                        tint = fgColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        Dialog(onDismissRequest = { pendingRestoreUri = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassDialog(isDarkMode, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isBn -> "অফলাইন রিস্টোর নিশ্চিত করুন"
                        isHi -> "ऑफलाइन रीस्टोर की पुष्टि करें"
                        else -> "Confirm Offline Restore"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = when {
                        isBn -> "নির্বাচিত ব্যাকআপ ফাইল থেকে সব খরচ, বাজেট, ক্যাটাগরি, অ্যাটেনডেন্স, নোট, ছবি, সেটিংস ও পাসওয়ার্ড ফিরিয়ে আনা হবে। বর্তমান লোকাল ডেটা পরিবর্তন হয়ে যাবে।"
                        isHi -> "चुनी गई बैकअप फाइल से सभी खर्च, बजट, कैटेगरी, अटेंडेंस, नोट्स, फोटो, सेटिंग्स और पासवर्ड वापस आ जाएंगे। वर्तमान डेटा बदल जाएगा।"
                        else -> "All expenses, budgets, categories, attendance, notes, attachments, settings, and wipe password will be restored from the selected file. Current local data will be replaced."
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = textSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .liquidGlassPill(isDarkMode, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pendingRestoreUri = null }
                            .padding(vertical = 12.dp)
                            .testTag("offline_restore_cancel_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isBn -> "বাতিল"
                                isHi -> "रद्द करें"
                                else -> "Cancel"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .liquidGlassButton(
                                isDarkMode = isDarkMode,
                                shape = RoundedCornerShape(12.dp),
                                accentColor = MintPrimary,
                                secondaryAccent = Color(0xFF059669)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val chosen = uri
                                pendingRestoreUri = null
                                onImportOfflineFromUri(chosen)
                            }
                            .padding(vertical = 12.dp)
                            .testTag("offline_restore_confirm_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isBn -> "রিস্টোর করুন"
                                isHi -> "रीस्टोर करें"
                                else -> "Restore"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitOptionBox(
    title: String,
    headerIcon: ImageVector,
    leftLabel: String,
    rightLabel: String,
    leftIcon: ImageVector,
    rightIcon: ImageVector,
    headerColor: Color,
    leftIconTint: Color,
    rightIconTint: Color,
    borderColor: Color,
    lineColor: Color,
    mintText: Color,
    textPrimary: Color,
    contentAlpha: Float,
    isLeftLoading: Boolean,
    isRightLoading: Boolean,
    enabled: Boolean,
    isDarkMode: Boolean,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    leftTestTag: String,
    rightTestTag: String,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .liquidGlassInset(isDarkMode, cardShape)
            .border(1.dp, borderColor, cardShape)
            .clip(cardShape)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = headerIcon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = headerColor
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = headerColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Horizontal divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(lineColor)
        )

        // Split [ Backup | Restore ] Row with vertical divider down the center
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT HALF: Backup
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(enabled = enabled, onClick = onLeftClick)
                    .padding(horizontal = 3.dp, vertical = 10.dp)
                    .testTag(leftTestTag),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isLeftLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.6.dp,
                            color = mintText
                        )
                    } else {
                        Icon(
                            imageVector = leftIcon,
                            contentDescription = "$title $leftLabel",
                            modifier = Modifier.size(12.dp),
                            tint = leftIconTint
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = leftLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // CENTER VERTICAL LINE
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .background(lineColor)
            )

            // RIGHT HALF: Restore
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(enabled = enabled, onClick = onRightClick)
                    .padding(horizontal = 3.dp, vertical = 10.dp)
                    .testTag(rightTestTag),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isRightLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.6.dp,
                            color = mintText
                        )
                    } else {
                        Icon(
                            imageVector = rightIcon,
                            contentDescription = "$title $rightLabel",
                            modifier = Modifier.size(12.dp),
                            tint = rightIconTint
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = rightLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
