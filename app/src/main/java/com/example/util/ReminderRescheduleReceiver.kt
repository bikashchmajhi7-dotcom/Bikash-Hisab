package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.preferences.UserPreferences
import com.example.data.remote.RecurringAutoLogScheduler

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val appContext = context.applicationContext
        try {
            RecurringAutoLogScheduler.schedulePeriodic(appContext)
            val settings = UserPreferences(appContext).settings.value
            if (settings.notificationsEnabled && settings.dailyReminderEnabled) {
                NotificationHelper.scheduleDailyReminder(
                    context = appContext,
                    hour = settings.reminderHour,
                    minute = settings.reminderMinute
                )
            }
        } catch (e: Exception) {
            Log.w("ReminderReschedule", "Failed to reschedule reminders on $action", e)
        }
    }
}
