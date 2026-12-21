package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ExpenseRepository
import com.example.util.AppFormatters
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val RECURRING_WORKER_TAG = "RecurringAutoLogWorker"

object RecurringAutoLogScheduler {
    private const val UNIQUE_PERIODIC_WORK = "bikash_recurring_auto_log"

    fun schedulePeriodic(context: Context) {
        try {
            val request = PeriodicWorkRequestBuilder<RecurringAutoLogWorker>(12L, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (e: Exception) {
            Log.w(RECURRING_WORKER_TAG, "Unable to schedule recurring auto-log worker: ${e.message}")
        }
    }
}

class RecurringAutoLogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        try {
            val prefs = UserPreferences(ctx)
            val currentSettings = prefs.settings.value
            val db = AppDatabase.getDatabase(ctx)
            val repo = ExpenseRepository(db)
            val today = AppFormatters.getTodayDate()
            val time = AppFormatters.getCurrentTime()

            val recorded = repo.processDueRecurringBills(
                todayStr = today,
                currentTimeStr = time,
                currencyCode = currentSettings.currencyCode
            )
            if (recorded.isNotEmpty()) {
                val isBn = currentSettings.language == "bn"
                val isHi = currentSettings.language == "hi"
                val sym = currentSettings.currencySymbol
                if (currentSettings.notificationsEnabled) {
                    for (item in recorded) {
                        val amtText = AppFormatters.formatAmount(item.amount, sym, showDecimals = false)
                        val title = when {
                            isBn -> "অটো বিল যোগ হয়েছে: ${item.title}"
                            isHi -> "ऑटो बिल जोड़ा गया: ${item.title}"
                            else -> "Auto-logged bill: ${item.title}"
                        }
                        val msg = when {
                            isBn -> "${item.title} ($amtText) স্বয়ংক্রিয়ভাবে খরচে যোগ করা হয়েছে।"
                            isHi -> "${item.title} ($amtText) स्वचालित रूप से खर्च में जोड़ दिया गया है।"
                            else -> "${item.title} ($amtText) was automatically logged to your expenses."
                        }
                        val inserted = repo.insertNotificationIfNew(
                            title = title,
                            message = msg,
                            type = "system",
                            dedupeKey = "recurring_auto_${item.id}_$today"
                        )
                        if (inserted) {
                            NotificationHelper.showSystemNotification(
                                context = ctx,
                                channelId = NotificationHelper.CHANNEL_DAILY_REMINDERS,
                                notificationId = item.id.toInt() + 5000,
                                title = title,
                                message = msg
                            )
                        }
                    }
                }

                try {
                    val user = GoogleAuthManager(ctx).currentUser()
                    if (user != null && user.uid.isNotBlank()) {
                        prefs.markPendingAutoBackup()
                        PendingCloudBackupScheduler.scheduleWhenOnline(ctx)
                    }
                } catch (_: Exception) {
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(RECURRING_WORKER_TAG, "Recurring auto-log worker failed: ${e.message}")
            Result.retry()
        }
    }
}
