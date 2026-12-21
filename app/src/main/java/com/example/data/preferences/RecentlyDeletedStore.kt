package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.RecurringEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DeletedItemType(val storageKey: String) {
    EXPENSE("EXPENSE"),
    NOTE("NOTE"),
    ATTENDANCE("ATTENDANCE"),
    BUDGET("BUDGET"),
    CATEGORY("CATEGORY"),
    RECURRING("RECURRING"),
    SALARY_ADJUSTMENT("SALARY_ADJUSTMENT");

    companion object {
        fun fromKey(raw: String?): DeletedItemType {
            return entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: EXPENSE
        }
    }
}

@Immutable
data class RecentlyDeletedItem(
    val id: String = UUID.randomUUID().toString(),
    val type: DeletedItemType,
    val title: String,
    val subtitle: String,
    val amount: Double? = null,
    val currencySymbol: String? = null,
    val payloadJson: String,
    val deletedAtMs: Long = System.currentTimeMillis()
)

data class RecentlyDeletedLoadResult(
    val activeItems: List<RecentlyDeletedItem>,
    val expiredItems: List<RecentlyDeletedItem>
)

@Immutable
data class RecentlyDeletedBackupSnapshot(
    val itemsJson: String = "[]",
    val itemCount: Int = 0
)

class RecentlyDeletedStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadWithExpiredCleanup(nowMs: Long = System.currentTimeMillis()): RecentlyDeletedLoadResult {
        synchronized(cacheLock) {
            val raw = prefs.getString(KEY_ITEMS, null)
            if (raw.isNullOrBlank()) {
                cachedItems = emptyList()
                return RecentlyDeletedLoadResult(emptyList(), emptyList())
            }
            val parsed = parseItemsJson(raw)
            val active = ArrayList<RecentlyDeletedItem>(parsed.size)
            val expired = ArrayList<RecentlyDeletedItem>()
            var droppedExcluded = false
            for (item in parsed) {
                if (item.type == DeletedItemType.ATTENDANCE || item.type == DeletedItemType.SALARY_ADJUSTMENT) {
                    droppedExcluded = true
                    continue
                }
                if (nowMs - item.deletedAtMs >= RETENTION_MS) {
                    expired.add(item)
                } else {
                    active.add(item)
                }
            }
            val sortedActive = active.sortedByDescending { it.deletedAtMs }
            cachedItems = sortedActive
            if (expired.isNotEmpty() || droppedExcluded) {
                prefs.edit().putString(KEY_ITEMS, serializeItems(sortedActive)).apply()
            }
            return RecentlyDeletedLoadResult(activeItems = sortedActive, expiredItems = expired)
        }
    }

    fun loadItems(nowMs: Long = System.currentTimeMillis()): List<RecentlyDeletedItem> {
        return loadWithExpiredCleanup(nowMs).activeItems
    }

    fun saveItems(items: List<RecentlyDeletedItem>): List<RecentlyDeletedItem> {
        val sorted = items
            .filterNot { it.type == DeletedItemType.ATTENDANCE || it.type == DeletedItemType.SALARY_ADJUSTMENT }
            .sortedByDescending { it.deletedAtMs }
        val json = serializeItems(sorted)
        synchronized(cacheLock) {
            cachedItems = sorted
        }
        prefs.edit().putString(KEY_ITEMS, json).apply()
        return sorted
    }

    fun addItem(item: RecentlyDeletedItem): List<RecentlyDeletedItem> {
        val current = loadItems().toMutableList()
        if (item.type == DeletedItemType.ATTENDANCE || item.type == DeletedItemType.SALARY_ADJUSTMENT) {
            return current
        }
        current.add(0, item)
        val trimmed = if (current.size > MAX_ITEMS) current.take(MAX_ITEMS) else current
        return saveItems(trimmed)
    }

    fun removeItem(
        id: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<RecentlyDeletedItem?, List<RecentlyDeletedItem>> {
        val current = loadItems(nowMs)
        val removed = current.firstOrNull { it.id == id }
        val remaining = current.filterNot { it.id == id }
        val saved = if (removed != null) saveItems(remaining) else current
        return removed to saved
    }

    fun clearAll(): List<RecentlyDeletedItem> {
        val current = loadItems()
        saveItems(emptyList())
        return current
    }

    fun exportBackupSnapshot(nowMs: Long = System.currentTimeMillis()): RecentlyDeletedBackupSnapshot {
        val active = loadItems(nowMs)
        var candidate = active
        var json = serializeItems(candidate)
        while (json.length > 480_000 && candidate.isNotEmpty()) {
            candidate = candidate.dropLast(1)
            json = serializeItems(candidate)
        }
        return RecentlyDeletedBackupSnapshot(
            itemsJson = json,
            itemCount = candidate.size
        )
    }

    fun importBackupSnapshot(
        snapshot: RecentlyDeletedBackupSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): List<RecentlyDeletedItem> {
        val parsed = parseItemsJson(snapshot.itemsJson)
        val activeOnly = parsed.filter { item ->
            item.type != DeletedItemType.ATTENDANCE &&
                item.type != DeletedItemType.SALARY_ADJUSTMENT &&
                (nowMs - item.deletedAtMs) < RETENTION_MS
        }
        return saveItems(activeOnly)
    }

    private fun serializeItems(items: List<RecentlyDeletedItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.storageKey)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    if (item.amount != null) put("amount", item.amount)
                    if (!item.currencySymbol.isNullOrBlank()) put("currencySymbol", item.currencySymbol)
                    put("payloadJson", item.payloadJson)
                    put("deletedAtMs", item.deletedAtMs)
                }
            )
        }
        return arr.toString()
    }

    private fun parseItemsJson(raw: String): List<RecentlyDeletedItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = ArrayList<RecentlyDeletedItem>(arr.length())
            val fallbackNow = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                val type = DeletedItemType.fromKey(obj.optString("type"))
                val title = obj.optString("title", "")
                val subtitle = obj.optString("subtitle", "")
                val amount = if (obj.has("amount") && !obj.isNull("amount")) obj.optDouble("amount") else null
                val currencySymbol = obj.optString("currencySymbol", "").ifBlank { null }
                val payloadJson = obj.optString("payloadJson", "")
                val deletedAtMs = obj.optLong("deletedAtMs", fallbackNow).takeIf { it > 0L } ?: fallbackNow
                if (payloadJson.isNotBlank()) {
                    result.add(
                        RecentlyDeletedItem(
                            id = id,
                            type = type,
                            title = title,
                            subtitle = subtitle,
                            amount = amount,
                            currencySymbol = currencySymbol,
                            payloadJson = payloadJson,
                            deletedAtMs = deletedAtMs
                        )
                    )
                }
            }
            result.sortedByDescending { it.deletedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "bikash_hisab_recently_deleted_v1"
        private const val KEY_ITEMS = "recently_deleted_items_json"
        private const val MAX_ITEMS = 250
        const val RETENTION_DAYS = 30L
        const val RETENTION_MS = RETENTION_DAYS * 24L * 60L * 60L * 1000L

        private val cacheLock = Any()
        @Volatile
        private var cachedItems: List<RecentlyDeletedItem>? = null

        fun clearInMemoryCacheForTest() {
            synchronized(cacheLock) {
                cachedItems = null
            }
        }

        fun daysRemaining(deletedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
            val elapsed = (nowMs - deletedAtMs).coerceAtLeast(0L)
            val remainingMs = (RETENTION_MS - elapsed).coerceAtLeast(0L)
            return ((remainingMs + 86_399_999L) / 86_400_000L).toInt().coerceIn(0, RETENTION_DAYS.toInt())
        }

        fun encodeExpense(expense: ExpenseEntity): String {
            return JSONObject().apply {
                put("id", expense.id)
                put("amount", expense.amount)
                put("currency", expense.currency)
                put("categoryId", expense.categoryId)
                put("subcategoryId", expense.subcategoryId ?: JSONObject.NULL)
                put("description", expense.description)
                put("expenseDate", expense.expenseDate)
                put("expenseTime", expense.expenseTime)
                put("paymentMethod", expense.paymentMethod)
                put("notes", expense.notes ?: JSONObject.NULL)
                put("photoPath", expense.photoPath ?: JSONObject.NULL)
                put("createdAt", expense.createdAt)
            }.toString()
        }

        fun decodeExpense(raw: String): ExpenseEntity? {
            return try {
                val obj = JSONObject(raw)
                ExpenseEntity(
                    id = obj.optLong("id", 0L),
                    amount = obj.optDouble("amount", 0.0),
                    currency = obj.optString("currency", "INR").ifBlank { "INR" },
                    categoryId = obj.optString("categoryId", "cat_other").ifBlank { "cat_other" },
                    subcategoryId = obj.optString("subcategoryId", "").takeIf { it.isNotBlank() && it != "null" },
                    description = obj.optString("description", "Expense"),
                    expenseDate = obj.optString("expenseDate", ""),
                    expenseTime = obj.optString("expenseTime", "12:00").ifBlank { "12:00" },
                    paymentMethod = obj.optString("paymentMethod", "Cash").ifBlank { "Cash" },
                    notes = obj.optString("notes", "").takeIf { it.isNotBlank() && it != "null" },
                    photoPath = obj.optString("photoPath", "").takeIf { it.isNotBlank() && it != "null" },
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeBudget(budget: BudgetEntity): String {
            return JSONObject().apply {
                put("id", budget.id)
                put("budgetType", budget.budgetType)
                put("categoryId", budget.categoryId ?: JSONObject.NULL)
                put("amount", budget.amount)
                put("periodStart", budget.periodStart)
                put("periodEnd", budget.periodEnd)
                put("warningThreshold", budget.warningThreshold)
                put("upiAmount", budget.upiAmount)
                put("cashAmount", budget.cashAmount)
            }.toString()
        }

        fun decodeBudget(raw: String): BudgetEntity? {
            return try {
                val obj = JSONObject(raw)
                BudgetEntity(
                    id = obj.optLong("id", 0L),
                    budgetType = obj.optString("budgetType", "monthly").ifBlank { "monthly" },
                    categoryId = obj.optString("categoryId", "").takeIf { it.isNotBlank() && it != "null" },
                    amount = obj.optDouble("amount", 0.0),
                    periodStart = obj.optString("periodStart", ""),
                    periodEnd = obj.optString("periodEnd", ""),
                    warningThreshold = obj.optInt("warningThreshold", 80),
                    upiAmount = obj.optDouble("upiAmount", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0,
                    cashAmount = obj.optDouble("cashAmount", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeCategory(category: CategoryEntity): String {
            return JSONObject().apply {
                put("id", category.id)
                put("name", category.name)
                put("nameBn", category.nameBn)
                put("icon", category.icon)
                put("colorHex", category.colorHex)
                put("subcategoriesJson", category.subcategoriesJson)
                put("isDefault", category.isDefault)
                put("isArchived", category.isArchived)
                put("sortOrder", category.sortOrder)
            }.toString()
        }

        fun decodeCategory(raw: String): CategoryEntity? {
            return try {
                val obj = JSONObject(raw)
                val id = obj.optString("id", "").trim()
                if (id.isEmpty()) return null
                CategoryEntity(
                    id = id,
                    name = obj.optString("name", "Category"),
                    nameBn = obj.optString("nameBn", "ক্যাটাগরি"),
                    icon = obj.optString("icon", "Category"),
                    colorHex = obj.optString("colorHex", "#10B981"),
                    subcategoriesJson = obj.optString("subcategoriesJson", "[]"),
                    isDefault = obj.optBoolean("isDefault", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    sortOrder = obj.optInt("sortOrder", 0)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeRecurring(item: RecurringEntity): String {
            return JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("amount", item.amount)
                put("categoryId", item.categoryId)
                put("paymentMethod", item.paymentMethod)
                put("frequency", item.frequency)
                if (item.dayOfMonth != null) put("dayOfMonth", item.dayOfMonth) else put("dayOfMonth", JSONObject.NULL)
                put("notes", item.notes ?: JSONObject.NULL)
                put("lastRecordedDate", item.lastRecordedDate ?: JSONObject.NULL)
            }.toString()
        }

        fun decodeRecurring(raw: String): RecurringEntity? {
            return try {
                val obj = JSONObject(raw)
                RecurringEntity(
                    id = obj.optLong("id", 0L),
                    title = obj.optString("title", "Recurring Bill"),
                    amount = obj.optDouble("amount", 0.0),
                    categoryId = obj.optString("categoryId", "cat_other").ifBlank { "cat_other" },
                    paymentMethod = obj.optString("paymentMethod", "Cash").ifBlank { "Cash" },
                    frequency = obj.optString("frequency", "monthly").ifBlank { "monthly" },
                    dayOfMonth = if (obj.has("dayOfMonth") && !obj.isNull("dayOfMonth")) obj.optInt("dayOfMonth") else null,
                    notes = obj.optString("notes", "").takeIf { it.isNotBlank() && it != "null" },
                    lastRecordedDate = obj.optString("lastRecordedDate", "").takeIf { it.isNotBlank() && it != "null" }
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeNote(note: UserNote): String {
            val checklistArr = JSONArray()
            note.checklistItems.forEach { item ->
                checklistArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("checked", item.checked)
                    }
                )
            }
            val imagesArr = JSONArray()
            note.imagePaths.forEach { path -> if (path.isNotBlank()) imagesArr.put(path) }
            val imageCaptionsObj = JSONObject()
            val imageSizesObj = JSONObject()
            note.imagePaths.forEach { path ->
                val cap = note.imageCaptions[path]
                if (path.isNotBlank() && !cap.isNullOrBlank()) {
                    imageCaptionsObj.put(path, cap)
                }
                val sz = note.imageSizes[path]
                if (path.isNotBlank() && !sz.isNullOrBlank()) {
                    imageSizesObj.put(path, normalizeNotePhotoSize(sz))
                }
            }
            val audioArr = JSONArray()
            note.audioClips.forEach { clip ->
                if (clip.filePath.isNotBlank()) {
                    audioArr.put(
                        JSONObject().apply {
                            put("id", clip.id)
                            put("filePath", clip.filePath)
                            put("durationMs", clip.durationMs)
                            if (clip.caption.isNotBlank()) put("caption", clip.caption)
                        }
                    )
                }
            }
            return JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("afterPhotosContent", note.afterPhotosContent)
                put("afterVoiceContent", note.afterVoiceContent)
                put("category", note.category)
                put("colorKey", note.colorKey)
                put("isPinned", note.isPinned)
                put("isChecklist", note.isChecklist)
                put("checklistItems", checklistArr)
                put("imagePaths", imagesArr)
                if (imageCaptionsObj.length() > 0) put("imageCaptions", imageCaptionsObj)
                if (imageSizesObj.length() > 0) put("imageSizes", imageSizesObj)
                put("audioClips", audioArr)
                put("bodyFontSize", note.bodyFontSize)
                put("bodyBold", note.bodyBold)
                put("bodyItalic", note.bodyItalic)
                put("bodyAlign", note.bodyAlign)
                put("photoSize", normalizeNotePhotoSize(note.photoSize))
                put("createdAtMs", note.createdAtMs)
                put("updatedAtMs", note.updatedAtMs)
            }.toString()
        }

        fun decodeNote(raw: String): UserNote? {
            return try {
                val obj = JSONObject(raw)
                val checklistArr = obj.optJSONArray("checklistItems")
                val checklist = if (checklistArr != null && checklistArr.length() > 0) {
                    ArrayList<NoteChecklistItem>(checklistArr.length()).apply {
                        for (j in 0 until checklistArr.length()) {
                            val itemObj = checklistArr.optJSONObject(j) ?: continue
                            add(
                                NoteChecklistItem(
                                    id = itemObj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
                                    text = itemObj.optString("text", ""),
                                    checked = itemObj.optBoolean("checked", false)
                                )
                            )
                        }
                    }
                } else emptyList()
                val imagesArr = obj.optJSONArray("imagePaths")
                val images = if (imagesArr != null && imagesArr.length() > 0) {
                    ArrayList<String>(imagesArr.length()).apply {
                        for (j in 0 until imagesArr.length()) {
                            val p = imagesArr.optString(j, "").trim()
                            if (p.isNotEmpty()) add(p)
                        }
                    }
                } else emptyList()
                val captionsObj = obj.optJSONObject("imageCaptions")
                val imageCaptions = if (captionsObj != null && captionsObj.length() > 0) {
                    LinkedHashMap<String, String>(captionsObj.length()).apply {
                        val keys = captionsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = captionsObj.optString(k, "")
                            if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                        }
                    }
                } else emptyMap()
                val sizesObj = obj.optJSONObject("imageSizes")
                val imageSizes = if (sizesObj != null && sizesObj.length() > 0) {
                    LinkedHashMap<String, String>(sizesObj.length()).apply {
                        val keys = sizesObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = sizesObj.optString(k, "")
                            if (k.isNotBlank() && v.isNotBlank()) put(k, normalizeNotePhotoSize(v))
                        }
                    }
                } else emptyMap()
                val audioArr = obj.optJSONArray("audioClips")
                val audioClips = if (audioArr != null && audioArr.length() > 0) {
                    ArrayList<NoteAudioClip>(audioArr.length()).apply {
                        for (j in 0 until audioArr.length()) {
                            val clipObj = audioArr.optJSONObject(j) ?: continue
                            val path = clipObj.optString("filePath", "").trim()
                            if (path.isNotEmpty()) {
                                add(
                                    NoteAudioClip(
                                        id = clipObj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
                                        filePath = path,
                                        durationMs = clipObj.optLong("durationMs", 0L).coerceAtLeast(0L),
                                        caption = clipObj.optString("caption", "")
                                    )
                                )
                            }
                        }
                    }
                } else emptyList()
                val now = System.currentTimeMillis()
                UserNote(
                    id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    afterPhotosContent = obj.optString("afterPhotosContent", ""),
                    afterVoiceContent = obj.optString("afterVoiceContent", ""),
                    category = obj.optString("category", "Personal").ifBlank { "Personal" },
                    colorKey = obj.optString("colorKey", "DEFAULT").ifBlank { "DEFAULT" },
                    isPinned = obj.optBoolean("isPinned", false),
                    isChecklist = obj.optBoolean("isChecklist", false),
                    checklistItems = checklist,
                    imagePaths = images,
                    imageCaptions = imageCaptions,
                    imageSizes = imageSizes,
                    audioClips = audioClips,
                    bodyFontSize = obj.optString("bodyFontSize", "MD").ifBlank { "MD" },
                    bodyBold = obj.optBoolean("bodyBold", false),
                    bodyItalic = obj.optBoolean("bodyItalic", false),
                    bodyAlign = obj.optString("bodyAlign", "LEFT").ifBlank { "LEFT" },
                    photoSize = normalizeNotePhotoSize(obj.optString("photoSize", "MD")),
                    createdAtMs = obj.optLong("createdAtMs", now).takeIf { it > 0L } ?: now,
                    updatedAtMs = obj.optLong("updatedAtMs", now).takeIf { it > 0L } ?: now
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeAttendanceDays(days: List<SelfAttendanceDay>): String {
            val arr = JSONArray()
            days.sortedBy { it.date }.forEach { day ->
                arr.put(
                    JSONObject().apply {
                        put("date", day.date)
                        put("status", day.status.code)
                        if (day.otHours > 0.0) put("ot", day.otHours)
                        if (day.shift.isNotBlank()) put("shift", day.shift)
                        if (day.workMode.isNotBlank()) put("workMode", day.workMode)
                        if (day.inTime.isNotBlank()) put("inTime", day.inTime)
                        if (day.outTime.isNotBlank()) put("outTime", day.outTime)
                        if (day.note.isNotBlank()) put("note", day.note)
                        if (day.leaveType.isNotBlank()) put("leaveType", day.leaveType)
                    }
                )
            }
            return arr.toString()
        }

        fun decodeAttendanceDays(raw: String): List<SelfAttendanceDay> {
            return try {
                val arr = JSONArray(raw)
                val out = ArrayList<SelfAttendanceDay>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val date = obj.optString("date").trim()
                    val status = SelfAttendanceStatus.fromCode(obj.optString("status")) ?: continue
                    if (date.isNotEmpty()) {
                        out.add(
                            SelfAttendanceDay(
                                date = date,
                                status = status,
                                otHours = obj.optDouble("ot", 0.0).coerceAtLeast(0.0),
                                shift = obj.optString("shift", ""),
                                workMode = obj.optString("workMode", ""),
                                inTime = obj.optString("inTime", ""),
                                outTime = obj.optString("outTime", ""),
                                note = obj.optString("note", ""),
                                leaveType = obj.optString("leaveType", "")
                            )
                        )
                    }
                }
                out
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun encodeSalaryAdjustment(entry: SalaryAdjustment): String {
            return JSONObject().apply {
                put("id", entry.id)
                put("type", entry.type)
                put("amount", entry.amount)
                put("date", entry.date)
                put("note", entry.note)
            }.toString()
        }

        fun decodeSalaryAdjustment(raw: String): SalaryAdjustment? {
            return try {
                val obj = JSONObject(raw)
                val id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                val type = obj.optString("type").trim()
                val amount = obj.optDouble("amount", 0.0)
                val date = obj.optString("date").trim()
                if (type.isBlank() || amount <= 0.0 || date.isBlank()) return null
                SalaryAdjustment(
                    id = id,
                    type = type,
                    amount = amount,
                    date = date,
                    note = obj.optString("note", "")
                )
            } catch (_: Exception) {
                null
            }
        }

        fun extractNoteMediaPaths(item: RecentlyDeletedItem): List<String> {
            if (item.type != DeletedItemType.NOTE) return emptyList()
            val note = decodeNote(item.payloadJson) ?: return emptyList()
            return buildList {
                addAll(note.imagePaths)
                addAll(note.audioClips.map { it.filePath })
            }.filter { it.isNotBlank() }
        }

        fun extractExpensePhotoPath(item: RecentlyDeletedItem): String? {
            if (item.type != DeletedItemType.EXPENSE) return null
            return decodeExpense(item.payloadJson)?.photoPath?.takeIf { it.isNotBlank() }
        }
    }
}
