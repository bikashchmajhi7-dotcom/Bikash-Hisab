package com.example.ui.components

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.local.NotificationEntity
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassIconBox
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.util.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NOTIF_TIME_FORMAT = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.getDefault()) }
private val NotifRowShape16 = RoundedCornerShape(16.dp)

@Composable
fun NotificationsDialog(
    isOpen: Boolean,
    notifications: List<NotificationEntity>,
    language: String,
    isDarkMode: Boolean = true,
    notificationsEnabled: Boolean = true,
    budgetAlertsEnabled: Boolean = true,
    dailyReminderEnabled: Boolean = false,
    reminderHour: Int = 21,
    reminderMinute: Int = 0,
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onBudgetAlertsEnabledChange: (Boolean) -> Unit = {},
    onDailyReminderChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onClose: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onClearAll: () -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBudgets: () -> Unit
) {
    if (!isOpen) return

    val context = LocalContext.current
    val isBn = language == "bn"
    val dividerColor = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFF94A3B8).copy(alpha = 0.25f)
    val textPrimary = if (isDarkMode) Color.White else SlateTextPrimary
    val textSecondary = if (isDarkMode) Color(0xFF94A3B8) else SlateTextSecondary
    val textBody = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155)
    val accentMint = if (isDarkMode) MintPrimary else Color(0xFF047857)

    var showAlertSettings by remember { mutableStateOf(true) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    LaunchedEffect(isOpen) {
        hasPermission = NotificationHelper.hasNotificationPermission(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = NotificationHelper.hasNotificationPermission(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        val action = pendingPermissionAction
        pendingPermissionAction = null
        if (granted) {
            when (action) {
                "daily_reminder" -> {
                    onNotificationsEnabledChange(true)
                    onDailyReminderChange(true, reminderHour, reminderMinute)
                }
                "master" -> onNotificationsEnabledChange(true)
                else -> onSendTestNotification()
            }
        }
    }

    val formattedTime = remember(reminderHour, reminderMinute) {
        val amPm = if (reminderHour >= 12) "PM" else "AM"
        val hour12 = when (val h = reminderHour % 12) {
            0 -> 12
            else -> h
        }
        String.format(Locale.US, "%02d:%02d %s", hour12, reminderMinute, amPm)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .graphicsLayer()
                .liquidGlassDialog(
                    isDarkMode = isDarkMode,
                    shape = RoundedCornerShape(28.dp),
                    accentTint = MintPrimary
                )
                .testTag("notifications_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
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
                                .size(40.dp)
                                .liquidGlassIconBox(isDarkMode, MintPrimary, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Notifications",
                                tint = accentMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isBn) "নোটিফিকেশন ও অ্যালার্ট" else "Notifications & Alerts",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
                            Text(
                                text = if (isBn) "${unreadCount}টি অপঠিত বার্তা" else "$unreadCount unread alert(s)",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .liquidGlassPill(
                                    isDarkMode = isDarkMode,
                                    shape = CircleShape,
                                    isSelected = showAlertSettings,
                                    accentColor = MintPrimary
                                )
                                .clickable { showAlertSettings = !showAlertSettings }
                                .testTag("notifications_settings_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Toggle Alert Settings",
                                tint = if (showAlertSettings) accentMint else textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .liquidGlassPill(isDarkMode, CircleShape)
                                .clickable(onClick = onClose)
                                .testTag("notifications_close_btn"),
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
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Notifications & Alerts Settings + Alert History
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Android 13+ permission banner if not granted
                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item(key = "notif_perm_banner", contentType = "notif_perm") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassInset(isDarkMode, RoundedCornerShape(16.dp), accentTint = AmberAccent)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBn) "ফোন নোটিফিকেশন পেতে অনুমতি দিন"
                                    else "Allow notification permission for alerts",
                                    fontSize = 12.sp,
                                    color = textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .liquidGlassButton(isDarkMode, RoundedCornerShape(12.dp), MintPrimary)
                                        .clickable {
                                            pendingPermissionAction = "test"
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isBn) "অনুমতি দিন" else "Allow",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Notifications & Alerts Controls Card
                    item(key = "notif_settings_card", contentType = "notif_settings") {
                        AnimatedVisibility(
                            visible = showAlertSettings,
                            enter = appExpandPanelEnter(),
                            exit = appExpandPanelExit(),
                            modifier = Modifier.graphicsLayer()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlassInset(isDarkMode, RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                                    .testTag("settings_notifications_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBn) "নোটিফিকেশন ও রিমাইন্ডার" else "Notifications & Alerts",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = if (isBn) "বাজেট অ্যালার্ট ও দৈনিক খরচের রিমাইন্ডার"
                                            else "Budget limit warnings & daily reminders",
                                            fontSize = 11.sp,
                                            color = textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = notificationsEnabled && hasPermission,
                                        onCheckedChange = { checked ->
                                            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                                pendingPermissionAction = "master"
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onNotificationsEnabledChange(checked)
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color(0xFF062322),
                                            checkedTrackColor = MintPrimary
                                        ),
                                        modifier = Modifier.testTag("settings_notifications_master_switch")
                                    )
                                }

                                if (notificationsEnabled) {
                                    HorizontalDivider(color = dividerColor)

                                    // Budget Limit Alerts Switch
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) "বাজেট অ্যালার্ট" else "Budget Limit Alerts",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary
                                            )
                                            Text(
                                                text = if (isBn) "বাজেট সীমার কাছাকাছি বা অতিক্রম করলে জানাবে"
                                                else "Alert when spending reaches threshold or exceeds limit",
                                                fontSize = 11.sp,
                                                color = textSecondary
                                            )
                                        }
                                        Switch(
                                            checked = budgetAlertsEnabled,
                                            onCheckedChange = onBudgetAlertsEnabledChange,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF062322),
                                                checkedTrackColor = MintPrimary
                                            ),
                                            modifier = Modifier.testTag("settings_budget_alerts_switch")
                                        )
                                    }

                                    // Daily Expense Reminder Switch + Time Picker
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) "দৈনিক খরচ রিমাইন্ডার" else "Daily Reminder",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .liquidGlassPill(
                                                        isDarkMode = isDarkMode,
                                                        shape = RoundedCornerShape(10.dp),
                                                        isSelected = true,
                                                        accentColor = MintPrimary
                                                    )
                                                    .clickable {
                                                        TimePickerDialog(
                                                            context,
                                                            { _, h, m ->
                                                                onDailyReminderChange(true, h, m)
                                                            },
                                                            reminderHour,
                                                            reminderMinute,
                                                            false
                                                        ).show()
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Alarm,
                                                    contentDescription = null,
                                                    tint = accentMint,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (isBn) "সময়: $formattedTime (পরিবর্তন করুন)"
                                                    else "Time: $formattedTime (Tap to change)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentMint
                                                )
                                            }
                                        }

                                        Switch(
                                            checked = dailyReminderEnabled,
                                            onCheckedChange = { enabled ->
                                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                                    pendingPermissionAction = "daily_reminder"
                                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    onDailyReminderChange(enabled, reminderHour, reminderMinute)
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF062322),
                                                checkedTrackColor = MintPrimary
                                            ),
                                            modifier = Modifier.testTag("settings_daily_reminder_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Toolbar
                    item(key = "notif_toolbar", contentType = "notif_toolbar") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .liquidGlassPill(
                                        isDarkMode = isDarkMode,
                                        shape = RoundedCornerShape(12.dp),
                                        isSelected = true,
                                        accentColor = MintPrimary
                                    )
                                    .clickable {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                            pendingPermissionAction = "test"
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onSendTestNotification()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("send_test_notification_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = accentMint, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) "টেস্ট নোটিফিকেশন" else "Test Alert",
                                    fontSize = 11.5.sp,
                                    color = accentMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (notifications.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .liquidGlassPill(isDarkMode, RoundedCornerShape(12.dp))
                                        .clickable(onClick = onMarkAllRead)
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("mark_all_read_btn"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, tint = textBody, modifier = Modifier.size(15.dp))
                                    Text(if (isBn) "সব পঠিত" else "Read All", fontSize = 11.sp, color = textBody, fontWeight = FontWeight.SemiBold)
                                }

                                Box(
                                    modifier = Modifier
                                        .liquidGlassPill(
                                            isDarkMode = isDarkMode,
                                            shape = RoundedCornerShape(12.dp),
                                            isSelected = true,
                                            accentColor = RoseExpense
                                        )
                                        .clickable(onClick = onClearAll)
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("clear_all_notifications_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (isBn) "মুছুন" else "Clear", fontSize = 11.sp, color = RoseExpense, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item(key = "notif_divider", contentType = "notif_divider") {
                        HorizontalDivider(color = dividerColor)
                    }

                    if (notifications.isEmpty()) {
                        item(key = "notif_empty", contentType = "notif_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .liquidGlassIconBox(isDarkMode, MintPrimary, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = accentMint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (isBn) "কোনো নোটিফিকেশন নেই" else "No notifications yet",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isBn) "বাজেট অ্যালার্ট ও দৈনিক রিমাইন্ডার এখানে দেখাবে"
                                    else "Budget alerts & daily reminders appear here",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                        }
                    } else {
                        items(notifications, key = { it.id }, contentType = { "notif_row" }) { item ->
                            val (iconVec, tintColor) = when (item.type) {
                                "budget_exceeded" -> Icons.Default.Warning to RoseExpense
                                "budget_warning" -> Icons.Default.Warning to AmberAccent
                                "daily_reminder" -> Icons.Default.Alarm to Color(0xFF06B6D4)
                                else -> Icons.Default.Notifications to accentMint
                            }
                            val timeStr = remember(item.createdAt) {
                                NOTIF_TIME_FORMAT.get()!!.format(Date(item.createdAt))
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (item.isRead) {
                                            Modifier.liquidGlassInset(isDarkMode, NotifRowShape16)
                                        } else {
                                            Modifier.liquidGlassCard(
                                                isDarkMode = isDarkMode,
                                                shape = NotifRowShape16,
                                                accentTint = tintColor,
                                                highlighted = true,
                                                elevation = 4.dp
                                            )
                                        }
                                    )
                                    .clickable {
                                        onMarkRead(item.id)
                                        if (item.type == "budget_warning" || item.type == "budget_exceeded") {
                                            onClose()
                                            onOpenBudgets()
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .liquidGlassIconBox(isDarkMode, tintColor, RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = null,
                                        tint = tintColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!item.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(accentMint)
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.message,
                                        fontSize = 12.sp,
                                        color = textBody
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = timeStr,
                                        fontSize = 10.5.sp,
                                        color = textSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .liquidGlassPill(isDarkMode, CircleShape)
                                        .clickable { onDeleteNotification(item.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete alert",
                                        tint = textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
