package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationEntity
import com.example.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = UserPreferences(context).settings.value
        if (!prefs.notificationsEnabled || !prefs.dailyReminderEnabled) return

        val isBn = prefs.language == "bn"
        val title = if (isBn) "আজকের খরচ লিখেছেন?" else "Daily Expense Reminder"
        val message = if (isBn) {
            "আজকের সব খরচ Bikash Hisab-এ যোগ করে হিসাব ঠিক রাখুন।"
        } else {
            "Tap to record today's expenses and keep your budget on track."
        }

        NotificationHelper.showSystemNotification(
            context = context,
            channelId = NotificationHelper.CHANNEL_DAILY_REMINDERS,
            notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            title = title,
            message = message
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getDatabase(context).notificationDao()
                dao.insertNotification(
                    NotificationEntity(
                        title = title,
                        message = message,
                        type = "daily_reminder"
                    )
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
