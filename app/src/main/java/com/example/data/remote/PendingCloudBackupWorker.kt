package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.AiMemoryStore
import com.example.data.preferences.NotesStore
import com.example.data.preferences.RecentlyDeletedStore
import com.example.data.preferences.SelfAttendanceStore
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ExpenseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit

private const val BACKUP_WORKER_TAG = "PendingCloudBackupWorker"
private const val MAX_RETRY_ATTEMPTS = 6
private const val MAX_SYNC_PASSES_PER_RUN = 3

/**
 * Process-wide mutex shared between [ExpenseViewModel] and [PendingCloudBackupWorker]
 * so foreground and background backups never run concurrently or race on snapshots.
 */
object CloudBackupSyncLock {
    val mutex = Mutex()
}

/**
 * Lightweight foreground tracker so a background backup worker knows whether the UI is active
 * and can cleanly finish a stopped background Activity once deferred backup completes.
 */
object AppForegroundTracker {
    @Volatile
    var isInForeground: Boolean = false
        private set

    private var activityRef: WeakReference<Activity>? = null

    fun onActivityStarted(activity: Activity) {
        isInForeground = true
        activityRef = WeakReference(activity)
    }

    fun onActivityStopped(activity: Activity) {
        val current = activityRef?.get()
        if (current == null || current === activity) {
            isInForeground = false
        }
    }

    fun onActivityDestroyed(activity: Activity) {
        val current = activityRef?.get()
        if (current === activity) {
            activityRef = null
            isInForeground = false
        }
    }

    fun finishStoppedActivityIfBackgrounded() {
        if (isInForeground) return
        val act = activityRef?.get() ?: return
        if (!act.isFinishing && !act.isDestroyed) {
            act.runOnUiThread {
                if (!isInForeground && !act.isFinishing && !act.isDestroyed) {
                    act.finish()
                }
            }
        }
    }
}

/**
 * Schedules a one-shot network-constrained JobScheduler task via WorkManager ONLY when
 * there is an unfinished offline backup. While offline, Android keeps the app completely
 * stopped; once internet turns on, the worker backs up automatically (even without opening
 * the app) and then shuts everything down cleanly.
 */
object PendingCloudBackupScheduler {
    const val UNIQUE_WORK_NAME = "bikash_pending_cloud_backup"

    fun scheduleWhenOnline(context: Context) {
        try {
            val appCtx = context.applicationContext
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<PendingCloudBackupWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10L, TimeUnit.SECONDS)
                .build()
            // KEEP prevents cancelling an already-queued/running backup or resetting its backoff;
            // generation counters in UserPreferences ensure newer edits are still uploaded.
            WorkManager.getInstance(appCtx).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
        } catch (e: Exception) {
            Log.w(BACKUP_WORKER_TAG, "Unable to schedule pending backup worker: ${e.message}")
        }
    }

    fun cancelScheduled(context: Context) {
        try {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(UNIQUE_WORK_NAME)
        } catch (e: Exception) {
            Log.w(BACKUP_WORKER_TAG, "Unable to cancel pending backup worker: ${e.message}")
        }
    }
}

/**
 * Executes any unfinished cloud backup as soon as network connectivity returns — even if the
 * user never reopens the app — uploading the encrypted/compressed archive into the user's
 * hidden Google Drive appDataFolder and finishing any lingering stopped background Activity.
 */
class PendingCloudBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val userPreferences = UserPreferences(ctx)
        val initialFlags = userPreferences.getPendingAutoBackupFlags()
        if (!initialFlags.hasAny) {
            if (!AppForegroundTracker.isInForeground) {
                AppForegroundTracker.finishStoppedActivityIfBackgrounded()
            }
            return@withContext Result.success()
        }

        val authManager = GoogleAuthManager(ctx)
        val currentUser = authManager.currentUser()
        if (currentUser == null || currentUser.uid.isBlank() || currentUser.email.isNullOrBlank()) {
            return@withContext Result.success()
        }

        val cloudSyncRepository = GoogleDriveBackupRepository(ctx, authManager)

        try {
            val selfAttendanceStore = SelfAttendanceStore(ctx)
            val notesStore = NotesStore(ctx)
            val recentlyDeletedStore = RecentlyDeletedStore(ctx)

            for (pass in 0 until MAX_SYNC_PASSES_PER_RUN) {
                val snapshot = userPreferences.getPendingAutoBackupFlags()
                if (!snapshot.hasAny) {
                    return@withContext Result.success()
                }

                val settings = userPreferences.settings.value

                val result = withTimeout(180_000L) {
                    CloudBackupSyncLock.mutex.withLock {
                        val attendanceSnapshot = selfAttendanceStore.exportBackupSnapshot()
                        val notesSnapshot = notesStore.exportBackupSnapshot()
                        val recentlyDeletedSnapshot = recentlyDeletedStore.exportBackupSnapshot()
                        val db = AppDatabase.getDatabase(ctx)
                        val repo = ExpenseRepository(db)
                        val aiMemoryStore = AiMemoryStore(ctx)
                        val appStateSnapshot = AppStateBackupSnapshot(
                            categories = repo.allCategories.first(),
                            recurring = repo.allRecurring.first(),
                            notifications = repo.allNotifications.first(),
                            aiMemory = aiMemoryStore.exportBackupSnapshot(),
                            settingsJson = userPreferences.exportSettingsJson(),
                            wipePassword = userPreferences.exportWipePasswordCredentials()
                        )
                        cloudSyncRepository.backupToCloud(
                            expenses = repo.allExpenses.first(),
                            budgets = repo.allBudgets.first(),
                            currencyCode = settings.currencyCode,
                            selfAttendance = attendanceSnapshot,
                            notes = notesSnapshot,
                            recentlyDeleted = recentlyDeletedSnapshot,
                            appState = appStateSnapshot,
                            allowInteractiveConsent = false
                        )
                    }
                }

                val failure = result.exceptionOrNull()
                if (failure != null) {
                    Log.w(BACKUP_WORKER_TAG, "Background Drive auto-backup failed (attempt=$runAttemptCount): ${failure.message}")
                    if (failure is DriveAuthorizationRequiredException || failure is DriveQuotaExceededException) {
                        return@withContext Result.failure()
                    }
                    return@withContext if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
                }

                val summary = result.getOrNull()
                summary?.lastSyncedMillis?.let { userPreferences.updateLastSyncedMillis(it) }
                val remaining = userPreferences.clearPendingBackupIfUnchanged(
                    clearedFull = snapshot.fullBackup,
                    clearedAtt = snapshot.attendanceBackup,
                    clearedNotes = snapshot.notesBackup,
                    snapshot = snapshot
                )
                if (!remaining.hasAny) {
                    return@withContext Result.success()
                }
            }

            return@withContext if (userPreferences.getPendingAutoBackupFlags().hasAny) {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.success()
            } else {
                Result.success()
            }
        } catch (_: TimeoutCancellationException) {
            Log.w(BACKUP_WORKER_TAG, "Background Drive auto-backup timed out (attempt=$runAttemptCount)")
            return@withContext if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(BACKUP_WORKER_TAG, "Background Drive auto-backup error (attempt=$runAttemptCount): ${e.message}")
            return@withContext if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
        } finally {
            if (!AppForegroundTracker.isInForeground) {
                AppForegroundTracker.finishStoppedActivityIfBackgrounded()
            }
        }
    }
}
