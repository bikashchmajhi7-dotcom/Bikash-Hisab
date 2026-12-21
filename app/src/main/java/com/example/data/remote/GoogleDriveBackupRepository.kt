package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.LocalBackupManager
import com.example.data.local.NotificationEntity
import com.example.data.local.RecurringEntity
import com.example.data.preferences.AiMemoryBackupSnapshot
import com.example.data.preferences.NotesBackupSnapshot
import com.example.data.preferences.RecentlyDeletedBackupSnapshot
import com.example.data.preferences.SelfAttendanceBackupSnapshot
import com.example.data.preferences.WipePasswordCredentials
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val DRIVE_REPO_TAG = "GoogleDriveBackupRepo"
private const val DRIVE_FILES_ENDPOINT = "https://www.googleapis.com/drive/v3/files"
private const val DRIVE_UPLOAD_ENDPOINT = "https://www.googleapis.com/upload/drive/v3/files"
private const val DRIVE_BACKUP_FILE_NAME = "bikash_hisab_backup_v1.zip"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
private val ZIP_MEDIA_TYPE = "application/zip".toMediaType()

data class AppStateBackupSnapshot(
    val categories: List<CategoryEntity> = emptyList(),
    val recurring: List<RecurringEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val aiMemory: AiMemoryBackupSnapshot = AiMemoryBackupSnapshot(),
    val settingsJson: String = "{}",
    val wipePassword: WipePasswordCredentials = WipePasswordCredentials()
)

data class CloudSyncSummary(
    val syncedExpenseCount: Int = 0,
    val syncedBudgetCount: Int = 0,
    val syncedAttendanceDays: Int = 0,
    val syncedNoteCount: Int = 0,
    val syncedRecentlyDeletedCount: Int = 0,
    val syncedCategoryCount: Int = 0,
    val syncedRecurringCount: Int = 0,
    val syncedNotificationCount: Int = 0,
    val syncedMediaCount: Int = 0,
    val hasWipePasswordSynced: Boolean = false,
    val lastSyncedMillis: Long? = null
)

data class CloudRestorePayload(
    val expenses: List<ExpenseEntity>,
    val budgets: List<BudgetEntity>,
    val selfAttendanceSnapshot: SelfAttendanceBackupSnapshot? = null,
    val notesSnapshot: NotesBackupSnapshot? = null,
    val recentlyDeletedSnapshot: RecentlyDeletedBackupSnapshot? = null,
    val categories: List<CategoryEntity>? = null,
    val recurring: List<RecurringEntity>? = null,
    val notifications: List<NotificationEntity>? = null,
    val aiMemorySnapshot: AiMemoryBackupSnapshot? = null,
    val settingsJson: String? = null,
    val hasAppStateDoc: Boolean = false,
    val wipePasswordSalt: String? = null,
    val wipePasswordHash: String? = null,
    val restoredMediaCount: Int = 0
)

class DriveBackupNotFoundException : NoSuchElementException("NO_DRIVE_BACKUP_FOUND")

class DriveQuotaExceededException : IOException("DRIVE_QUOTA_EXCEEDED")

private class DriveHttpException(
    val code: Int,
    message: String,
    val rawBody: String = ""
) : IOException(message)

private data class DriveFileMeta(
    val id: String,
    val name: String,
    val modifiedTimeMillis: Long?
)

class GoogleDriveBackupRepository(
    context: Context,
    private val authManager: GoogleAuthManager = GoogleAuthManager(context)
) {
    private val appContext = context.applicationContext
    private val localBackupManager = LocalBackupManager(appContext)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25L, TimeUnit.SECONDS)
            .readTimeout(90L, TimeUnit.SECONDS)
            .writeTimeout(120L, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchSyncStatus(): Result<Long?> = withContext(Dispatchers.IO) {
        withFreshDriveToken(allowInteractiveConsent = false) { token ->
            val files = listDriveBackups(token)
            files.firstOrNull()?.modifiedTimeMillis
        }
    }

    suspend fun backupToCloud(
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        currencyCode: String,
        selfAttendance: SelfAttendanceBackupSnapshot,
        notes: NotesBackupSnapshot,
        recentlyDeleted: RecentlyDeletedBackupSnapshot,
        appState: AppStateBackupSnapshot = AppStateBackupSnapshot(),
        allowInteractiveConsent: Boolean = true
    ): Result<CloudSyncSummary> = withContext(Dispatchers.IO) {
        val tempZip = File(appContext.cacheDir, "drive_backup_${System.currentTimeMillis()}.zip")
        try {
            val exportResult = localBackupManager.exportToFile(
                destZipFile = tempZip,
                expenses = expenses,
                budgets = budgets,
                selfAttendance = selfAttendance,
                notes = notes,
                recentlyDeleted = recentlyDeleted,
                appState = appState
            )
            val localSummary = exportResult.getOrElse { return@withContext Result.failure(it) }

            withFreshDriveToken(allowInteractiveConsent = allowInteractiveConsent) { token ->
                val existingFiles = listDriveBackups(token)
                val primaryId = existingFiles.firstOrNull()?.id
                val uploadedMeta = uploadZipResumable(
                    accessToken = token,
                    existingFileId = primaryId,
                    zipFile = tempZip
                )

                // Clean up any duplicate backup files if created earlier
                if (existingFiles.size > 1) {
                    existingFiles.drop(1).forEach { duplicate ->
                        if (duplicate.id != uploadedMeta.id) {
                            runCatching { deleteDriveFile(token, duplicate.id) }
                        }
                    }
                }

                CloudSyncSummary(
                    syncedExpenseCount = localSummary.expenseCount,
                    syncedBudgetCount = localSummary.budgetCount,
                    syncedAttendanceDays = localSummary.attendanceDays,
                    syncedNoteCount = localSummary.noteCount,
                    syncedRecentlyDeletedCount = localSummary.recentlyDeletedCount,
                    syncedCategoryCount = localSummary.categoryCount,
                    syncedRecurringCount = localSummary.recurringCount,
                    syncedNotificationCount = localSummary.notificationCount,
                    syncedMediaCount = localSummary.mediaCount,
                    hasWipePasswordSynced = !appState.wipePassword.saltHex.isNullOrBlank() &&
                        !appState.wipePassword.hashHex.isNullOrBlank(),
                    lastSyncedMillis = uploadedMeta.modifiedTimeMillis ?: localSummary.createdAtMillis
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { tempZip.delete() }
        }
    }

    suspend fun restoreFromCloud(
        allowInteractiveConsent: Boolean = true
    ): Result<CloudRestorePayload> = withContext(Dispatchers.IO) {
        val tempZip = File(appContext.cacheDir, "drive_restore_${System.currentTimeMillis()}.zip")
        try {
            withFreshDriveToken(allowInteractiveConsent = allowInteractiveConsent) { token ->
                val existingFiles = listDriveBackups(token)
                val latestFile = existingFiles.firstOrNull()
                    ?: throw DriveBackupNotFoundException()

                downloadDriveFile(
                    accessToken = token,
                    fileId = latestFile.id,
                    destFile = tempZip
                )

                val localPayload = localBackupManager.importFromFile(tempZip).getOrThrow()
                CloudRestorePayload(
                    expenses = localPayload.expenses,
                    budgets = localPayload.budgets,
                    selfAttendanceSnapshot = localPayload.selfAttendanceSnapshot,
                    notesSnapshot = localPayload.notesSnapshot,
                    recentlyDeletedSnapshot = localPayload.recentlyDeletedSnapshot,
                    categories = localPayload.categories,
                    recurring = localPayload.recurring,
                    notifications = localPayload.notifications,
                    aiMemorySnapshot = localPayload.aiMemorySnapshot,
                    settingsJson = localPayload.settingsJson,
                    hasAppStateDoc = localPayload.hasWipePasswordField,
                    wipePasswordSalt = localPayload.wipePasswordSalt,
                    wipePasswordHash = localPayload.wipePasswordHash,
                    restoredMediaCount = localPayload.restoredMediaCount
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { tempZip.delete() }
        }
    }

    private suspend fun <T> withFreshDriveToken(
        allowInteractiveConsent: Boolean,
        block: suspend (String) -> T
    ): Result<T> {
        val initialToken = authManager.obtainDriveAccessToken(allowInteractiveConsent)
            .getOrElse { return Result.failure(it) }

        return try {
            Result.success(block(initialToken))
        } catch (e: DriveHttpException) {
            if (e.code == 401) {
                authManager.invalidateAccessToken(initialToken)
                val refreshedToken = authManager.obtainDriveAccessToken(allowInteractiveConsent)
                    .getOrElse { return Result.failure(it) }
                try {
                    Result.success(block(refreshedToken))
                } catch (retryErr: CancellationException) {
                    throw retryErr
                } catch (retryErr: Exception) {
                    Result.failure(retryErr)
                }
            } else {
                Result.failure(e)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun listDriveBackups(accessToken: String): List<DriveFileMeta> {
        val query = URLEncoder.encode("name='$DRIVE_BACKUP_FILE_NAME' and trashed=false", "UTF-8")
        val fields = URLEncoder.encode("files(id,name,modifiedTime,size)", "UTF-8")
        val orderBy = URLEncoder.encode("modifiedTime desc", "UTF-8")
        val url = "$DRIVE_FILES_ENDPOINT?spaces=appDataFolder&q=$query&fields=$fields&orderBy=$orderBy&pageSize=10"

        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $accessToken")
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw mapDriveHttpFailure(response.code, bodyStr)
            }
            val root = JSONObject(bodyStr.ifBlank { "{}" })
            val filesArr = root.optJSONArray("files") ?: return emptyList()
            val out = ArrayList<DriveFileMeta>(filesArr.length())
            for (i in 0 until filesArr.length()) {
                val obj = filesArr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name", DRIVE_BACKUP_FILE_NAME)
                val modIso = obj.optString("modifiedTime").takeIf { it.isNotBlank() }
                out.add(
                    DriveFileMeta(
                        id = id,
                        name = name,
                        modifiedTimeMillis = parseIsoUtcMillis(modIso)
                    )
                )
            }
            return out
        }
    }

    private fun uploadZipResumable(
        accessToken: String,
        existingFileId: String?,
        zipFile: File
    ): DriveFileMeta {
        val fields = URLEncoder.encode("id,name,modifiedTime,size", "UTF-8")
        val sessionUrl = if (!existingFileId.isNullOrBlank()) {
            try {
                initiateResumableSession(
                    accessToken = accessToken,
                    url = "$DRIVE_UPLOAD_ENDPOINT/$existingFileId?uploadType=resumable&fields=$fields",
                    isPatch = true,
                    zipLength = zipFile.length()
                )
            } catch (e: DriveHttpException) {
                if (e.code == 404) {
                    initiateResumableSession(
                        accessToken = accessToken,
                        url = "$DRIVE_UPLOAD_ENDPOINT?uploadType=resumable&fields=$fields",
                        isPatch = false,
                        zipLength = zipFile.length()
                    )
                } else {
                    throw e
                }
            }
        } else {
            initiateResumableSession(
                accessToken = accessToken,
                url = "$DRIVE_UPLOAD_ENDPOINT?uploadType=resumable&fields=$fields",
                isPatch = false,
                zipLength = zipFile.length()
            )
        }

        val uploadReq = Request.Builder()
            .url(sessionUrl)
            .put(zipFile.asRequestBody(ZIP_MEDIA_TYPE))
            .header("Authorization", "Bearer $accessToken")
            .build()

        httpClient.newCall(uploadReq).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw mapDriveHttpFailure(response.code, bodyStr)
            }
            val obj = JSONObject(bodyStr.ifBlank { "{}" })
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: (existingFileId ?: "")
            val modIso = obj.optString("modifiedTime").takeIf { it.isNotBlank() }
            return DriveFileMeta(
                id = id,
                name = obj.optString("name", DRIVE_BACKUP_FILE_NAME),
                modifiedTimeMillis = parseIsoUtcMillis(modIso) ?: System.currentTimeMillis()
            )
        }
    }

    private fun initiateResumableSession(
        accessToken: String,
        url: String,
        isPatch: Boolean,
        zipLength: Long
    ): String {
        val metadataJson = JSONObject().apply {
            put("name", DRIVE_BACKUP_FILE_NAME)
            put("mimeType", "application/zip")
            if (!isPatch) {
                put("parents", org.json.JSONArray().put("appDataFolder"))
            }
        }.toString()

        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("X-Upload-Content-Type", "application/zip")
            .header("X-Upload-Content-Length", zipLength.toString())

        val reqBody = metadataJson.toRequestBody(JSON_MEDIA_TYPE)
        val request = if (isPatch) builder.patch(reqBody).build() else builder.post(reqBody).build()

        httpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw mapDriveHttpFailure(response.code, bodyStr)
            }
            return response.header("Location")
                ?.takeIf { it.isNotBlank() }
                ?: throw IOException("Google Drive did not return an upload session URL")
        }
    }

    private fun downloadDriveFile(
        accessToken: String,
        fileId: String,
        destFile: File
    ) {
        val url = "$DRIVE_FILES_ENDPOINT/$fileId?alt=media"
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $accessToken")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw mapDriveHttpFailure(response.code, errBody)
            }
            val bodyStream = response.body?.byteStream()
                ?: throw IOException("Empty download stream from Google Drive")
            destFile.parentFile?.mkdirs()
            val buffer = ByteArray(16 * 1024)
            bodyStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
        }
    }

    private fun deleteDriveFile(accessToken: String, fileId: String) {
        val request = Request.Builder()
            .url("$DRIVE_FILES_ENDPOINT/$fileId")
            .delete()
            .header("Authorization", "Bearer $accessToken")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful && response.code != 404) {
                Log.w(DRIVE_REPO_TAG, "Failed to remove duplicate Drive file $fileId: HTTP ${response.code}")
            }
        }
    }

    private fun mapDriveHttpFailure(code: Int, rawBody: String): Exception {
        val lower = rawBody.lowercase(Locale.US)
        if (code == 403 && ("storagequotaexceeded" in lower || "quota" in lower && "storage" in lower)) {
            return DriveQuotaExceededException()
        }
        if (code == 403 && ("insufficient" in lower || "accessnotconfigured" in lower || "permission" in lower)) {
            return DriveAuthorizationRequiredException()
        }
        val apiMessage = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return DriveHttpException(
            code = code,
            message = apiMessage.ifBlank { "Google Drive HTTP $code" },
            rawBody = rawBody
        )
    }

    private fun parseIsoUtcMillis(rawIso: String?): Long? {
        val clean = rawIso?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val normalized = clean.replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(normalized)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
