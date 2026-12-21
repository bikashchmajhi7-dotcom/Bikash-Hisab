package com.example.data.local

import android.content.Context
import android.net.Uri
import com.example.data.preferences.AiMemoryBackupSnapshot
import com.example.data.preferences.NotesBackupSnapshot
import com.example.data.preferences.RecentlyDeletedBackupSnapshot
import com.example.data.preferences.SelfAttendanceBackupSnapshot
import com.example.data.remote.AppStateBackupSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val BACKUP_FORMAT_ID = "bikash_hisab_offline_backup"
private const val BACKUP_FORMAT_VERSION = 1
private const val ENTRY_MANIFEST = "manifest.json"
private const val ENTRY_DATA = "backup_data.json"
private const val MEDIA_PREFIX_RECEIPTS = "media/receipts/"
private const val MEDIA_PREFIX_NOTES = "media/note_media/"
private const val MAX_JSON_BYTES = 64L * 1024L * 1024L
private const val MAX_MEDIA_TOTAL_BYTES = 512L * 1024L * 1024L

data class LocalBackupSummary(
    val expenseCount: Int = 0,
    val budgetCount: Int = 0,
    val attendanceDays: Int = 0,
    val noteCount: Int = 0,
    val recentlyDeletedCount: Int = 0,
    val categoryCount: Int = 0,
    val recurringCount: Int = 0,
    val notificationCount: Int = 0,
    val mediaCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class LocalRestorePayload(
    val expenses: List<ExpenseEntity>,
    val budgets: List<BudgetEntity>,
    val categories: List<CategoryEntity>?,
    val recurring: List<RecurringEntity>?,
    val notifications: List<NotificationEntity>?,
    val selfAttendanceSnapshot: SelfAttendanceBackupSnapshot?,
    val notesSnapshot: NotesBackupSnapshot?,
    val recentlyDeletedSnapshot: RecentlyDeletedBackupSnapshot?,
    val aiMemorySnapshot: AiMemoryBackupSnapshot?,
    val settingsJson: String?,
    val hasWipePasswordField: Boolean,
    val wipePasswordSalt: String?,
    val wipePasswordHash: String?,
    val restoredMediaCount: Int
)

/**
 * 100% offline ZIP backup & restore engine using Android Storage Access Framework (zero storage permissions).
 * Packages all Room tables, SharedPreferences snapshots (Self Attendance, Notes, Trash, AI Memory,
 * Settings, wipe password credentials), and raw binary media files (receipts & note attachments).
 */
class LocalBackupManager(context: Context) {

    private val appContext = context.applicationContext

    fun suggestBackupFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date(nowMillis))
        return "BikashHisab_Backup_$dateStr.zip"
    }

    fun exportToZip(
        targetUri: Uri,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        selfAttendance: SelfAttendanceBackupSnapshot,
        notes: NotesBackupSnapshot,
        recentlyDeleted: RecentlyDeletedBackupSnapshot,
        appState: AppStateBackupSnapshot
    ): Result<LocalBackupSummary> {
        return try {
            val rawOut = appContext.contentResolver.openOutputStream(targetUri)
                ?: return Result.failure(IllegalStateException("Could not open backup destination"))
            rawOut.use { stream ->
                writeBackupArchive(
                    outputStream = stream,
                    expenses = expenses,
                    budgets = budgets,
                    selfAttendance = selfAttendance,
                    notes = notes,
                    recentlyDeleted = recentlyDeleted,
                    appState = appState
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportToFile(
        destZipFile: File,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        selfAttendance: SelfAttendanceBackupSnapshot,
        notes: NotesBackupSnapshot,
        recentlyDeleted: RecentlyDeletedBackupSnapshot,
        appState: AppStateBackupSnapshot
    ): Result<LocalBackupSummary> {
        return try {
            destZipFile.parentFile?.mkdirs()
            FileOutputStream(destZipFile).use { stream ->
                writeBackupArchive(
                    outputStream = stream,
                    expenses = expenses,
                    budgets = budgets,
                    selfAttendance = selfAttendance,
                    notes = notes,
                    recentlyDeleted = recentlyDeleted,
                    appState = appState
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeBackupArchive(
        outputStream: OutputStream,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        selfAttendance: SelfAttendanceBackupSnapshot,
        notes: NotesBackupSnapshot,
        recentlyDeleted: RecentlyDeletedBackupSnapshot,
        appState: AppStateBackupSnapshot
    ): Result<LocalBackupSummary> {
        val nowMillis = System.currentTimeMillis()
        val mediaFiles = collectLocalMediaFiles()

        val dataJson = JSONObject().apply {
            put("format", BACKUP_FORMAT_ID)
            put("version", BACKUP_FORMAT_VERSION)
            put("createdAt", nowMillis)
            put("expenses", encodeExpenses(expenses))
            put("budgets", encodeBudgets(budgets))
            put("categories", encodeCategories(appState.categories))
            put("recurring", encodeRecurring(appState.recurring))
            put("notifications", encodeNotifications(appState.notifications))
            put("selfAttendance", JSONObject().apply {
                put("title", selfAttendance.title)
                put("targetPercent", selfAttendance.targetPercent)
                put("daysJson", selfAttendance.daysJson)
                put("quotasJson", selfAttendance.quotasJson)
                put("salaryRulesJson", selfAttendance.salaryRulesJson)
                put("salaryAdjustmentsJson", selfAttendance.salaryAdjustmentsJson)
                put("hideInsights", selfAttendance.hideInsights)
                put("dayCount", selfAttendance.dayCount)
            })
            put("notes", JSONObject().apply {
                put("notesJson", notes.notesJson)
                put("noteCount", notes.noteCount)
                put("customCategoriesJson", notes.customCategoriesJson)
            })
            put("recentlyDeleted", JSONObject().apply {
                put("itemsJson", recentlyDeleted.itemsJson)
                put("itemCount", recentlyDeleted.itemCount)
            })
            put("aiMemory", JSONObject().apply {
                put("historyJson", appState.aiMemory.historyJson)
                put("learnedFactsJson", appState.aiMemory.learnedFactsJson)
                put("recentMood", appState.aiMemory.recentMood)
            })
            put("settingsJson", appState.settingsJson)
            put("hasWipePassword", true)
            put("wipePasswordSalt", appState.wipePassword.saltHex ?: JSONObject.NULL)
            put("wipePasswordHash", appState.wipePassword.hashHex ?: JSONObject.NULL)
        }

        val manifestJson = JSONObject().apply {
            put("format", BACKUP_FORMAT_ID)
            put("version", BACKUP_FORMAT_VERSION)
            put("createdAt", nowMillis)
            put("expenseCount", expenses.size)
            put("budgetCount", budgets.size)
            put("attendanceDays", selfAttendance.dayCount)
            put("noteCount", notes.noteCount)
            put("recentlyDeletedCount", recentlyDeleted.itemCount)
            put("categoryCount", appState.categories.size)
            put("recurringCount", appState.recurring.size)
            put("notificationCount", appState.notifications.size)
            put("mediaCount", mediaFiles.size)
        }

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            writeZipBytes(zos, ENTRY_MANIFEST, manifestJson.toString().toByteArray(Charsets.UTF_8))
            writeZipBytes(zos, ENTRY_DATA, dataJson.toString().toByteArray(Charsets.UTF_8))
            val buffer = ByteArray(16 * 1024)
            mediaFiles.forEach { (entryPath, file) ->
                if (file.exists() && file.isFile && file.canRead()) {
                    zos.putNextEntry(ZipEntry(entryPath))
                    FileInputStream(file).use { fis ->
                        while (true) {
                            val read = fis.read(buffer)
                            if (read <= 0) break
                            zos.write(buffer, 0, read)
                        }
                    }
                    zos.closeEntry()
                }
            }
        }

        return Result.success(
            LocalBackupSummary(
                expenseCount = expenses.size,
                budgetCount = budgets.size,
                attendanceDays = selfAttendance.dayCount,
                noteCount = notes.noteCount,
                recentlyDeletedCount = recentlyDeleted.itemCount,
                categoryCount = appState.categories.size,
                recurringCount = appState.recurring.size,
                notificationCount = appState.notifications.size,
                mediaCount = mediaFiles.size,
                createdAtMillis = nowMillis
            )
        )
    }

    fun importFromZip(sourceUri: Uri): Result<LocalRestorePayload> {
        return try {
            val rawIn = appContext.contentResolver.openInputStream(sourceUri)
                ?: return Result.failure(IllegalStateException("Could not open selected backup file"))
            rawIn.use { stream -> readBackupArchive(stream) }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importFromFile(srcZipFile: File): Result<LocalRestorePayload> {
        return try {
            if (!srcZipFile.exists() || !srcZipFile.isFile) {
                return Result.failure(IllegalStateException("Backup archive file missing"))
            }
            FileInputStream(srcZipFile).use { stream -> readBackupArchive(stream) }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readBackupArchive(rawIn: InputStream): Result<LocalRestorePayload> {
        val stagingDir = File(appContext.cacheDir, "offline_restore_staging_${System.currentTimeMillis()}")
        return try {
            var dataJsonText: String? = null
            var totalMediaBytes = 0L
            val stagedMedia = mutableListOf<Triple<String, String, File>>() // relDir, fileName, stagedFile
            val buffer = ByteArray(16 * 1024)

            ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val name = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !name.contains("..")) {
                        when {
                            name == ENTRY_DATA -> {
                                dataJsonText = readStreamLimited(zis, MAX_JSON_BYTES, buffer)
                                    .toString(Charsets.UTF_8)
                            }
                            name.startsWith(MEDIA_PREFIX_RECEIPTS) || name.startsWith(MEDIA_PREFIX_NOTES) -> {
                                val relDir = if (name.startsWith(MEDIA_PREFIX_RECEIPTS)) "receipts" else "note_media"
                                val fileName = name.substringAfterLast('/').trim()
                                if (fileName.isNotEmpty() && !fileName.contains('/')) {
                                    val dir = File(stagingDir, relDir).apply { mkdirs() }
                                    val outFile = File(dir, fileName)
                                    if (!outFile.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
                                        throw SecurityException("Invalid media path in backup archive")
                                    }
                                    FileOutputStream(outFile).use { fos ->
                                        while (true) {
                                            val read = zis.read(buffer)
                                            if (read <= 0) break
                                            totalMediaBytes += read
                                            if (totalMediaBytes > MAX_MEDIA_TOTAL_BYTES) {
                                                throw IllegalStateException("Backup archive exceeds safe size limit")
                                            }
                                            fos.write(buffer, 0, read)
                                        }
                                    }
                                    stagedMedia.add(Triple(relDir, fileName, outFile))
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            val jsonStr = dataJsonText?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalArgumentException("INVALID_BACKUP_FILE"))

            val root = JSONObject(jsonStr)
            val format = root.optString("format")
            if (format.isNotBlank() && format != BACKUP_FORMAT_ID) {
                return Result.failure(IllegalArgumentException("INVALID_BACKUP_FILE"))
            }

            // Commit staged media only after backup_data.json parsed cleanly
            val restoredPathsByKey = HashMap<String, String>()
            var restoredMediaCount = 0
            stagedMedia.forEach { (relDir, fileName, stagedFile) ->
                val targetDir = File(appContext.filesDir, relDir).apply { mkdirs() }
                val destFile = File(targetDir, fileName)
                if (destFile.canonicalPath.startsWith(targetDir.canonicalPath + File.separator)) {
                    stagedFile.copyTo(destFile, overwrite = true)
                    restoredPathsByKey["$relDir/$fileName"] = destFile.absolutePath
                    restoredPathsByKey.putIfAbsent(fileName, destFile.absolutePath)
                    restoredMediaCount++
                }
            }

            val expenses = decodeExpenses(root.optJSONArray("expenses"), restoredPathsByKey)
            val budgets = decodeBudgets(root.optJSONArray("budgets"))
            val categories = if (root.has("categories")) decodeCategories(root.optJSONArray("categories")) else null
            val recurring = if (root.has("recurring")) decodeRecurring(root.optJSONArray("recurring")) else null
            val notifications = if (root.has("notifications")) decodeNotifications(root.optJSONArray("notifications")) else null

            val selfAttendance = root.optJSONObject("selfAttendance")?.let { obj ->
                SelfAttendanceBackupSnapshot(
                    title = obj.optString("title", "Attendance"),
                    targetPercent = obj.optInt("targetPercent", 81).coerceIn(1, 100),
                    daysJson = obj.optString("daysJson", "[]"),
                    quotasJson = obj.optString("quotasJson", "{}"),
                    salaryRulesJson = obj.optString("salaryRulesJson", "{}"),
                    salaryAdjustmentsJson = obj.optString("salaryAdjustmentsJson", "[]"),
                    hideInsights = obj.optBoolean("hideInsights", false),
                    dayCount = obj.optInt("dayCount", 0)
                )
            }

            val notes = root.optJSONObject("notes")?.let { obj ->
                val rawNotes = obj.optString("notesJson", "[]")
                NotesBackupSnapshot(
                    notesJson = remapNotesJsonMediaPaths(rawNotes, restoredPathsByKey),
                    noteCount = obj.optInt("noteCount", 0),
                    customCategoriesJson = obj.optString("customCategoriesJson", "[]")
                )
            }

            val recentlyDeleted = root.optJSONObject("recentlyDeleted")?.let { obj ->
                val rawItems = obj.optString("itemsJson", "[]")
                RecentlyDeletedBackupSnapshot(
                    itemsJson = remapRecentlyDeletedMediaPaths(rawItems, restoredPathsByKey),
                    itemCount = obj.optInt("itemCount", 0)
                )
            }

            val aiMemory = root.optJSONObject("aiMemory")?.let { obj ->
                AiMemoryBackupSnapshot(
                    historyJson = obj.optString("historyJson", "[]"),
                    learnedFactsJson = obj.optString("learnedFactsJson", "[]"),
                    recentMood = obj.optString("recentMood", "warm")
                )
            }

            val settingsJson = root.optString("settingsJson").takeIf { it.isNotBlank() && it != "null" }
            val hasWipePwd = root.optBoolean("hasWipePassword", false)
            val wipeSalt = if (root.isNull("wipePasswordSalt")) null else root.optString("wipePasswordSalt").takeIf { it.isNotBlank() }
            val wipeHash = if (root.isNull("wipePasswordHash")) null else root.optString("wipePasswordHash").takeIf { it.isNotBlank() }

            Result.success(
                LocalRestorePayload(
                    expenses = expenses,
                    budgets = budgets,
                    categories = categories,
                    recurring = recurring,
                    notifications = notifications,
                    selfAttendanceSnapshot = selfAttendance,
                    notesSnapshot = notes,
                    recentlyDeletedSnapshot = recentlyDeleted,
                    aiMemorySnapshot = aiMemory,
                    settingsJson = settingsJson,
                    hasWipePasswordField = hasWipePwd,
                    wipePasswordSalt = wipeSalt,
                    wipePasswordHash = wipeHash,
                    restoredMediaCount = restoredMediaCount
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                stagingDir.deleteRecursively()
            } catch (_: Exception) {
            }
        }
    }

    private fun collectLocalMediaFiles(): List<Pair<String, File>> {
        val result = mutableListOf<Pair<String, File>>()
        val dirs = listOf(
            MEDIA_PREFIX_RECEIPTS to File(appContext.filesDir, "receipts"),
            MEDIA_PREFIX_NOTES to File(appContext.filesDir, "note_media")
        )
        dirs.forEach { (prefix, dir) ->
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.canRead() && file.length() > 0L) {
                        result.add("$prefix${file.name}" to file)
                    }
                }
            }
        }
        return result
    }

    private fun writeZipBytes(zos: ZipOutputStream, entryName: String, bytes: ByteArray) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun readStreamLimited(
        zis: ZipInputStream,
        maxBytes: Long,
        buffer: ByteArray
    ): ByteArray {
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Backup JSON exceeds safe size limit")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun remapMediaPath(
        rawPath: String,
        preferredDir: String,
        restoredByKey: Map<String, String>
    ): String {
        val clean = rawPath.trim()
        if (clean.isEmpty() || clean == "null") return clean
        val name = File(clean.replace('\\', '/')).name
        return restoredByKey["$preferredDir/$name"]
            ?: restoredByKey[name]
            ?: clean
    }

    private fun remapNoteObjectPaths(noteObj: JSONObject, restoredByKey: Map<String, String>) {
        val oldImages = noteObj.optJSONArray("imagePaths")
        val remappedMap = HashMap<String, String>()
        if (oldImages != null) {
            val newImages = JSONArray()
            for (j in 0 until oldImages.length()) {
                val oldP = oldImages.optString(j)
                val newP = remapMediaPath(oldP, "note_media", restoredByKey)
                remappedMap[oldP] = newP
                newImages.put(newP)
            }
            noteObj.put("imagePaths", newImages)
        }
        remappedMap.forEach { (oldP, newP) ->
            if (oldP != newP) {
                noteObj.optJSONObject("imageCaptions")?.let { caps ->
                    if (caps.has(oldP)) {
                        val v = caps.optString(oldP)
                        caps.remove(oldP)
                        caps.put(newP, v)
                    }
                }
                noteObj.optJSONObject("imageSizes")?.let { sizes ->
                    if (sizes.has(oldP)) {
                        val v = sizes.optString(oldP)
                        sizes.remove(oldP)
                        sizes.put(newP, v)
                    }
                }
            }
        }
        val clips = noteObj.optJSONArray("audioClips")
        if (clips != null) {
            for (j in 0 until clips.length()) {
                val clipObj = clips.optJSONObject(j) ?: continue
                val oldAudio = clipObj.optString("filePath")
                if (oldAudio.isNotBlank()) {
                    clipObj.put("filePath", remapMediaPath(oldAudio, "note_media", restoredByKey))
                }
            }
        }
    }

    private fun remapNotesJsonMediaPaths(notesJson: String, restoredByKey: Map<String, String>): String {
        if (notesJson.isBlank() || restoredByKey.isEmpty()) return notesJson
        return try {
            val arr = JSONArray(notesJson)
            for (i in 0 until arr.length()) {
                val noteObj = arr.optJSONObject(i) ?: continue
                remapNoteObjectPaths(noteObj, restoredByKey)
            }
            arr.toString()
        } catch (_: Exception) {
            notesJson
        }
    }

    private fun remapRecentlyDeletedMediaPaths(itemsJson: String, restoredByKey: Map<String, String>): String {
        if (itemsJson.isBlank() || restoredByKey.isEmpty()) return itemsJson
        return try {
            val arr = JSONArray(itemsJson)
            for (i in 0 until arr.length()) {
                val itemObj = arr.optJSONObject(i) ?: continue
                val type = itemObj.optString("type")
                val payloadStr = itemObj.optString("payloadJson")
                if (payloadStr.isBlank()) continue
                if (type == "EXPENSE") {
                    val expObj = JSONObject(payloadStr)
                    val oldPhoto = expObj.optString("photoPath")
                    if (oldPhoto.isNotBlank() && oldPhoto != "null") {
                        expObj.put("photoPath", remapMediaPath(oldPhoto, "receipts", restoredByKey))
                        itemObj.put("payloadJson", expObj.toString())
                    }
                } else if (type == "NOTE") {
                    val noteObj = JSONObject(payloadStr)
                    remapNoteObjectPaths(noteObj, restoredByKey)
                    itemObj.put("payloadJson", noteObj.toString())
                }
            }
            arr.toString()
        } catch (_: Exception) {
            itemsJson
        }
    }

    private fun encodeExpenses(items: List<ExpenseEntity>): JSONArray = JSONArray().apply {
        items.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("amount", e.amount)
                put("currency", e.currency)
                put("categoryId", e.categoryId)
                put("subcategoryId", e.subcategoryId ?: JSONObject.NULL)
                put("description", e.description)
                put("expenseDate", e.expenseDate)
                put("expenseTime", e.expenseTime)
                put("paymentMethod", e.paymentMethod)
                put("notes", e.notes ?: JSONObject.NULL)
                put("photoPath", e.photoPath ?: JSONObject.NULL)
                put("createdAt", e.createdAt)
            })
        }
    }

    private fun decodeExpenses(arr: JSONArray?, restoredByKey: Map<String, String>): List<ExpenseEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<ExpenseEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rawPhoto = if (o.isNull("photoPath")) null else o.optString("photoPath").takeIf { it.isNotBlank() }
            list.add(
                ExpenseEntity(
                    id = o.optLong("id", 0L),
                    amount = o.optDouble("amount", 0.0),
                    currency = o.optString("currency", "INR"),
                    categoryId = o.optString("categoryId", "cat_other"),
                    subcategoryId = if (o.isNull("subcategoryId")) null else o.optString("subcategoryId").takeIf { it.isNotBlank() },
                    description = o.optString("description", ""),
                    expenseDate = o.optString("expenseDate", ""),
                    expenseTime = o.optString("expenseTime", "12:00"),
                    paymentMethod = o.optString("paymentMethod", "Cash"),
                    notes = if (o.isNull("notes")) null else o.optString("notes").takeIf { it.isNotBlank() },
                    photoPath = rawPhoto?.let { remapMediaPath(it, "receipts", restoredByKey) },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }

    private fun encodeBudgets(items: List<BudgetEntity>): JSONArray = JSONArray().apply {
        items.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("budgetType", b.budgetType)
                put("categoryId", b.categoryId ?: JSONObject.NULL)
                put("amount", b.amount)
                put("periodStart", b.periodStart)
                put("periodEnd", b.periodEnd)
                put("warningThreshold", b.warningThreshold)
                put("upiAmount", b.upiAmount)
                put("cashAmount", b.cashAmount)
            })
        }
    }

    private fun decodeBudgets(arr: JSONArray?): List<BudgetEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<BudgetEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                BudgetEntity(
                    id = o.optLong("id", 0L),
                    budgetType = o.optString("budgetType", "monthly"),
                    categoryId = if (o.isNull("categoryId")) null else o.optString("categoryId").takeIf { it.isNotBlank() },
                    amount = o.optDouble("amount", 0.0),
                    periodStart = o.optString("periodStart", ""),
                    periodEnd = o.optString("periodEnd", ""),
                    warningThreshold = o.optInt("warningThreshold", 85),
                    upiAmount = o.optDouble("upiAmount", 0.0),
                    cashAmount = o.optDouble("cashAmount", 0.0)
                )
            )
        }
        return list
    }

    private fun encodeCategories(items: List<CategoryEntity>): JSONArray = JSONArray().apply {
        items.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("nameBn", c.nameBn)
                put("icon", c.icon)
                put("colorHex", c.colorHex)
                put("subcategoriesJson", c.subcategoriesJson)
                put("isDefault", c.isDefault)
                put("isArchived", c.isArchived)
                put("sortOrder", c.sortOrder)
            })
        }
    }

    private fun decodeCategories(arr: JSONArray?): List<CategoryEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<CategoryEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
            list.add(
                CategoryEntity(
                    id = id,
                    name = o.optString("name", ""),
                    nameBn = o.optString("nameBn", ""),
                    icon = o.optString("icon", "Category"),
                    colorHex = o.optString("colorHex", "#10B981"),
                    subcategoriesJson = o.optString("subcategoriesJson", "[]"),
                    isDefault = o.optBoolean("isDefault", false),
                    isArchived = o.optBoolean("isArchived", false),
                    sortOrder = o.optInt("sortOrder", 0)
                )
            )
        }
        return list
    }

    private fun encodeRecurring(items: List<RecurringEntity>): JSONArray = JSONArray().apply {
        items.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("amount", r.amount)
                put("categoryId", r.categoryId)
                put("paymentMethod", r.paymentMethod)
                put("frequency", r.frequency)
                put("dayOfMonth", r.dayOfMonth ?: JSONObject.NULL)
                put("notes", r.notes ?: JSONObject.NULL)
                put("lastRecordedDate", r.lastRecordedDate ?: JSONObject.NULL)
            })
        }
    }

    private fun decodeRecurring(arr: JSONArray?): List<RecurringEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<RecurringEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                RecurringEntity(
                    id = o.optLong("id", 0L),
                    title = o.optString("title", ""),
                    amount = o.optDouble("amount", 0.0),
                    categoryId = o.optString("categoryId", "cat_other"),
                    paymentMethod = o.optString("paymentMethod", "Cash"),
                    frequency = o.optString("frequency", "monthly"),
                    dayOfMonth = if (o.isNull("dayOfMonth")) null else o.optInt("dayOfMonth", 1),
                    notes = if (o.isNull("notes")) null else o.optString("notes").takeIf { it.isNotBlank() },
                    lastRecordedDate = if (o.isNull("lastRecordedDate")) null else o.optString("lastRecordedDate").takeIf { it.isNotBlank() }
                )
            )
        }
        return list
    }

    private fun encodeNotifications(items: List<NotificationEntity>): JSONArray = JSONArray().apply {
        items.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("message", n.message)
                put("type", n.type)
                put("dedupeKey", n.dedupeKey ?: JSONObject.NULL)
                put("isRead", n.isRead)
                put("createdAt", n.createdAt)
            })
        }
    }

    private fun decodeNotifications(arr: JSONArray?): List<NotificationEntity> {
        if (arr == null) return emptyList()
        val list = ArrayList<NotificationEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                NotificationEntity(
                    id = o.optLong("id", 0L),
                    title = o.optString("title", ""),
                    message = o.optString("message", ""),
                    type = o.optString("type", "system"),
                    dedupeKey = if (o.isNull("dedupeKey")) null else o.optString("dedupeKey").takeIf { it.isNotBlank() },
                    isRead = o.optBoolean("isRead", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return list
    }
}
