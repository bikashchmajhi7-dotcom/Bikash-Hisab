package com.example.ui.components

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.util.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsDialog(
    isOpen: Boolean,
    notifications: List<NotificationEntity>,
    language: String,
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
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(24.dp))
                .testTag("notifications_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1322))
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF042F2E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Notifications",
                                tint = MintPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isBn) "নোটিফিকেশন ও অ্যালার্ট" else "Notifications & Alerts",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            val unreadCount = notifications.count { !it.isRead }
                            Text(
                                text = if (isBn) "${unreadCount}টি অপঠিত বার্তা" else "$unreadCount unread alert(s)",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showAlertSettings = !showAlertSettings },
                            modifier = Modifier.testTag("notifications_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Toggle Alert Settings",
                                tint = if (showAlertSettings) MintPrimary else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("notifications_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Notifications & Alerts Settings + Alert History
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Android 13+ permission banner if not granted
                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AmberAccent.copy(alpha = 0.14f))
                                    .border(1.dp, AmberAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isBn) "ফোন নোটিফিকেশন পেতে অনুমতি দিন"
                                    else "Allow notification permission for alerts",
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        pendingPermissionAction = "test"
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color(0xFF062322)),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isBn) "অনুমতি দিন" else "Allow", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Notifications & Alerts Controls Card (Moved here from Settings)
                    item {
                        AnimatedVisibility(visible = showAlertSettings) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF101B2E))
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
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
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isBn) "বাজেট অ্যালার্ট ও দৈনিক খরচের রিমাইন্ডার"
                                            else "Budget limit warnings & daily reminders",
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A3B8)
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
                                    HorizontalDivider(color = Color(0xFF1E293B))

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
                                                color = Color.White
                                            )
                                            Text(
                                                text = if (isBn) "বাজেট সীমার কাছাকাছি বা অতিক্রম করলে জানাবে"
                                                else "Alert when spending reaches threshold or exceeds limit",
                                                fontSize = 11.sp,
                                                color = Color(0xFF94A3B8)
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
                                                color = Color.White
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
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
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Alarm,
                                                    contentDescription = null,
                                                    tint = MintPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (isBn) "সময়: $formattedTime (পরিবর্তন করুন)"
                                                    else "Time: $formattedTime (Tap to change)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MintPrimary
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
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                        pendingPermissionAction = "test"
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSendTestNotification()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("send_test_notification_btn")
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) "টেস্ট নোটিফিকেশন" else "Test Alert",
                                    fontSize = 11.5.sp,
                                    color = MintPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (notifications.isNotEmpty()) {
                                TextButton(
                                    onClick = onMarkAllRead,
                                    modifier = Modifier.testTag("mark_all_read_btn")
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isBn) "সব পঠিত" else "Read All", fontSize = 11.5.sp, color = Color(0xFFCBD5E1))
                                }

                                TextButton(
                                    onClick = onClearAll,
                                    modifier = Modifier.testTag("clear_all_notifications_btn")
                                ) {
                                    Text(if (isBn) "মুছুন" else "Clear", fontSize = 11.5.sp, color = RoseExpense)
                                }
                            }
                        }
                    }

                    item {
                        HorizontalDivider(color = Color(0xFF1E293B))
                    }

                    if (notifications.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF132235)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (isBn) "কোনো নোটিফিকেশন নেই" else "No notifications yet",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isBn) "বাজেট অ্যালার্ট ও দৈনিক রিমাইন্ডার এখানে দেখাবে"
                                    else "Budget alerts & daily reminders appear here",
                                    fontSize = 12.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    } else {
                        items(notifications, key = { it.id }) { item ->
                            val (iconVec, tintColor) = when (item.type) {
                                "budget_exceeded" -> Icons.Default.Warning to RoseExpense
                                "budget_warning" -> Icons.Default.Warning to AmberAccent
                                "daily_reminder" -> Icons.Default.Alarm to Color(0xFF06B6D4)
                                else -> Icons.Default.Notifications to MintPrimary
                            }
                            val timeStr = remember(item.createdAt) {
                                SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(item.createdAt))
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (item.isRead) Color(0xFF10192A) else Color(0xFF132235))
                                    .border(
                                        1.dp,
                                        if (item.isRead) Color(0xFF1E293B) else tintColor.copy(alpha = 0.45f),
                                        RoundedCornerShape(14.dp)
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
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tintColor.copy(alpha = 0.16f)),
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
                                                    .background(MintPrimary)
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.message,
                                        fontSize = 12.sp,
                                        color = Color(0xFFCBD5E1)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = timeStr,
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteNotification(item.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete alert",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(16.dp)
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
