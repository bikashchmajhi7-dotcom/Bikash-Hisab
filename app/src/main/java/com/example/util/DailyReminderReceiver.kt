package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.AppDatabase
import com.example.data.local.NotificationEntity
import com.example.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val prefs = UserPreferences(appContext).settings.value
        if (!prefs.notificationsEnabled || !prefs.dailyReminderEnabled) return

        val isBn = prefs.language == "bn"
        val title = if (isBn) "আজকের খরচ লিখেছেন?" else "Daily Expense Reminder"
        val message = if (isBn) {
            "আজকের সব খরচ Bikash Hisab-এ যোগ করে হিসাব ঠিক রাখুন।"
        } else {
            "Tap to record today's expenses and keep your budget on track."
        }

        NotificationHelper.showSystemNotification(
            context = appContext,
            channelId = NotificationHelper.CHANNEL_DAILY_REMINDERS,
            notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            title = title,
            message = message
        )

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dao = AppDatabase.getDatabase(appContext).notificationDao()
                dao.insertNotification(
                    NotificationEntity(
                        title = title,
                        message = message,
                        type = "daily_reminder"
                    )
                )
            } catch (e: Exception) {
                Log.w("DailyReminderReceiver", "Failed to save reminder notification", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
