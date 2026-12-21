package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID

@Immutable
data class NoteChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false
)

@Immutable
data class NoteAudioClip(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String = "",
    val durationMs: Long = 0L,
    val caption: String = ""
)

@Immutable
data class NoteRupeeSumResult(
    val total: Double = 0.0,
    val matchCount: Int = 0
)

@Immutable
data class UserNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String = "",
    val afterPhotosContent: String = "",
    val afterVoiceContent: String = "",
    val category: String = "Personal",
    val colorKey: String = "DEFAULT",
    val isPinned: Boolean = false,
    val isChecklist: Boolean = false,
    val checklistItems: List<NoteChecklistItem> = emptyList(),
    val imagePaths: List<String> = emptyList(),
    val imageCaptions: Map<String, String> = emptyMap(),
    val imageSizes: Map<String, String> = emptyMap(),
    val audioClips: List<NoteAudioClip> = emptyList(),
    val bodyFontSize: String = "MD",
    val bodyBold: Boolean = false,
    val bodyItalic: Boolean = false,
    val bodyAlign: String = "LEFT",
    val photoSize: String = "MD",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class NoteEditorSnapshot(
    val title: String,
    val content: String,
    val category: String,
    val colorKey: String,
    val isPinned: Boolean,
    val isChecklist: Boolean,
    val checklistItems: List<NoteChecklistItem>,
    val imagePaths: List<String>,
    val imageCaptions: Map<String, String>,
    val imageSizes: Map<String, String> = emptyMap(),
    val audioClips: List<NoteAudioClip>,
    val photoSize: String,
    val actionLabel: String = "Change",
    val showBanner: Boolean = false
)

class NoteUndoHistory(private val maxSteps: Int = 50) {
    private val stack = ArrayList<NoteEditorSnapshot>()
    private var lastTextFieldKey: String? = null
    private var lastTextWasDeletion: Boolean? = null
    private var lastTextTimeMs: Long = 0L

    val canUndo: Boolean get() = stack.isNotEmpty()
    val count: Int get() = stack.size
    val latestLabel: String? get() = stack.lastOrNull()?.actionLabel

    fun pushStructural(snapshot: NoteEditorSnapshot) {
        lastTextFieldKey = null
        lastTextWasDeletion = null
        lastTextTimeMs = 0L
        stack.add(snapshot.copy(showBanner = true))
        trimToMax()
    }

    fun recordTextEdit(
        beforeSnapshot: NoteEditorSnapshot,
        fieldKey: String,
        oldText: String,
        newText: String,
        nowMs: Long = System.currentTimeMillis()
    ): NoteEditorSnapshot? {
        if (oldText == newText) return null
        val isDeletion = newText.length < oldText.length
        val deltaChars = kotlin.math.abs(oldText.length - newText.length)
        val sameBurst = lastTextFieldKey == fieldKey &&
            lastTextWasDeletion == isDeletion &&
            (nowMs - lastTextTimeMs) < 900L &&
            deltaChars < 4

        val label = if (isDeletion) "Text erased" else "Text edited"
        val bannerTrigger = isDeletion && deltaChars >= 3

        if (!sameBurst || stack.isEmpty()) {
            stack.add(beforeSnapshot.copy(actionLabel = label, showBanner = bannerTrigger))
            trimToMax()
        } else if (bannerTrigger) {
            val top = stack.last()
            stack[stack.lastIndex] = top.copy(actionLabel = label, showBanner = true)
        }

        lastTextFieldKey = fieldKey
        lastTextWasDeletion = isDeletion
        lastTextTimeMs = nowMs
        return if (bannerTrigger) stack.lastOrNull() else null
    }

    fun popUndo(): NoteEditorSnapshot? {
        lastTextFieldKey = null
        lastTextWasDeletion = null
        lastTextTimeMs = 0L
        return if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) else null
    }

    fun clear() {
        stack.clear()
        lastTextFieldKey = null
        lastTextWasDeletion = null
        lastTextTimeMs = 0L
    }

    private fun trimToMax() {
        while (stack.size > maxSteps) {
            stack.removeAt(0)
        }
    }
}

fun normalizeNotePhotoSize(raw: String?): String {
    return when (raw?.trim()?.uppercase()) {
        "SM", "SMALL" -> "SM"
        "LG", "LARGE" -> "LG"
        else -> "MD"
    }
}

private val NOTE_RUPEE_NUMBER_REGEX = Regex(
    """₹\s*([0-9০-৯०-९]+(?:,[0-9০-৯०-९]+)*(?:\.[0-9০-৯०-९]+)?|\.[0-9০-৯०-९]+)"""
)

private fun normalizeLocalizedDigits(raw: String): String {
    if (raw.isEmpty()) return raw
    val sb = StringBuilder(raw.length)
    for (i in 0 until raw.length) {
        val ch = raw[i]
        when {
            ch == ',' -> Unit
            ch in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
            ch in '०'..'९' -> sb.append(('0'.code + (ch.code - '०'.code)).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun computeNoteRupeeSum(
    vararg textParts: String,
    checklistTexts: List<String> = emptyList(),
    extraTexts: List<String> = emptyList()
): NoteRupeeSumResult {
    var sum = BigDecimal.ZERO
    var matches = 0

    fun scan(text: String) {
        if (!text.contains('₹')) return
        NOTE_RUPEE_NUMBER_REGEX.findAll(text).forEach { m ->
            val rawNum = m.groupValues.getOrNull(1).orEmpty()
            val normalized = normalizeLocalizedDigits(rawNum)
            if (normalized.isNotEmpty()) {
                normalized.toBigDecimalOrNull()?.let { bd ->
                    sum = sum.add(bd)
                    matches++
                }
            }
        }
    }

    textParts.forEach(::scan)
    checklistTexts.forEach(::scan)
    extraTexts.forEach(::scan)
    return NoteRupeeSumResult(
        total = if (matches > 0) sum.toDouble() else 0.0,
        matchCount = matches
    )
}

fun computeUserNoteRupeeSum(note: UserNote): NoteRupeeSumResult =
    computeNoteRupeeSum(
        note.title,
        note.content,
        note.afterPhotosContent,
        note.afterVoiceContent,
        checklistTexts = note.checklistItems.map { it.text },
        extraTexts = note.imagePaths.mapNotNull { note.imageCaptions[it] } +
            note.audioClips.map { it.caption }
    )

private data class CanonicalNoteSnapshot(
    val id: String,
    val title: String,
    val content: String,
    val afterPhotosFallback: String,
    val afterVoiceFallback: String,
    val category: String,
    val colorKey: String,
    val isPinned: Boolean,
    val isChecklist: Boolean,
    val checklistItems: List<NoteChecklistItem>,
    val imagePaths: List<String>,
    val imageCaptions: Map<String, String>,
    val imageSizes: Map<String, String>,
    val audioClips: List<NoteAudioClip>,
    val bodyFontSize: String,
    val bodyBold: Boolean,
    val bodyItalic: Boolean,
    val bodyAlign: String,
    val photoSize: String
)

private fun canonicalizeNoteForCompare(note: UserNote): CanonicalNoteSnapshot {
    val activePaths = note.imagePaths.filter { it.isNotBlank() }
    val defaultPhotoSize = normalizeNotePhotoSize(note.photoSize)
    val captions = LinkedHashMap<String, String>(activePaths.size)
    val sizes = LinkedHashMap<String, String>(activePaths.size)
    activePaths.forEach { path ->
        val cap = note.imageCaptions[path]?.trimEnd().orEmpty()
        if (cap.isNotBlank()) captions[path] = cap
        sizes[path] = normalizeNotePhotoSize(note.imageSizes[path] ?: defaultPhotoSize)
    }
    val legacyAfterPhotos = note.afterPhotosContent.trimEnd()
    val afterPhotosFallback = if (activePaths.isNotEmpty() && legacyAfterPhotos.isNotBlank()) {
        val lastPath = activePaths.last()
        if (!captions.containsKey(lastPath)) {
            captions[lastPath] = legacyAfterPhotos
        }
        ""
    } else {
        legacyAfterPhotos
    }

    val activeAudio = note.audioClips
        .filter { it.filePath.isNotBlank() }
        .map { it.copy(caption = it.caption.trimEnd()) }
        .toMutableList()
    val legacyAfterVoice = note.afterVoiceContent.trimEnd()
    val afterVoiceFallback = if (activeAudio.isNotEmpty() && legacyAfterVoice.isNotBlank()) {
        val last = activeAudio.last()
        if (last.caption.isBlank()) {
            activeAudio[activeAudio.lastIndex] = last.copy(caption = legacyAfterVoice)
        }
        ""
    } else {
        legacyAfterVoice
    }

    val activeChecklist = note.checklistItems
        .filter { it.text.isNotBlank() }
        .map { it.copy(text = it.text) }

    return CanonicalNoteSnapshot(
        id = note.id,
        title = note.title.trim(),
        content = note.content.trimEnd(),
        afterPhotosFallback = afterPhotosFallback,
        afterVoiceFallback = afterVoiceFallback,
        category = note.category.trim().ifBlank { "Personal" },
        colorKey = note.colorKey.trim().uppercase().ifBlank { "DEFAULT" },
        isPinned = note.isPinned,
        isChecklist = note.isChecklist && activeChecklist.isNotEmpty(),
        checklistItems = activeChecklist,
        imagePaths = activePaths,
        imageCaptions = captions,
        imageSizes = sizes,
        audioClips = activeAudio,
        bodyFontSize = note.bodyFontSize.trim().uppercase().ifBlank { "MD" },
        bodyBold = note.bodyBold,
        bodyItalic = note.bodyItalic,
        bodyAlign = note.bodyAlign.trim().uppercase().ifBlank { "LEFT" },
        photoSize = defaultPhotoSize
    )
}

fun areNotesEquivalentIgnoringTimestamps(a: UserNote, b: UserNote): Boolean {
    return canonicalizeNoteForCompare(a) == canonicalizeNoteForCompare(b)
}

@Immutable
data class NotesBackupSnapshot(
    val notesJson: String,
    val noteCount: Int,
    val customCategoriesJson: String = "[]"
)

class NotesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun warmUp(): List<UserNote> = loadNotes()

    fun loadNotes(): List<UserNote> {
        cachedNotes?.let { return it }
        synchronized(cacheLock) {
            cachedNotes?.let { return it }
            val raw = prefs.getString(KEY_NOTES, null)
            if (raw.isNullOrBlank()) {
                cachedNotesJson = "[]"
                cachedNotes = emptyList()
                return emptyList()
            }
            val parsed = parseNotesJson(raw)
            cachedNotesJson = raw
            cachedNotes = parsed
            return parsed
        }
    }

    fun saveNotes(notes: List<UserNote>, commitNow: Boolean = false) {
        val sorted = sortNotes(notes)
        val json = serializeNotes(sorted)
        synchronized(cacheLock) {
            cachedNotes = sorted
            cachedNotesJson = json
        }
        val editor = prefs.edit().putString(KEY_NOTES, json)
        if (commitNow) editor.commit() else editor.apply()
    }

    fun clearAll() {
        synchronized(cacheLock) {
            cachedNotes = emptyList()
            cachedNotesJson = "[]"
        }
        prefs.edit().remove(KEY_NOTES).apply()
    }

    fun loadCustomCategories(): List<String> {
        cachedCustomCategories?.let { return it }
        synchronized(cacheLock) {
            cachedCustomCategories?.let { return it }
            val raw = prefs.getString(KEY_CUSTOM_CATEGORIES, null)
            if (raw.isNullOrBlank()) {
                cachedCustomCategories = emptyList()
                return emptyList()
            }
            val parsed = parseCustomCategoriesJson(raw)
            cachedCustomCategories = parsed
            return parsed
        }
    }

    fun saveCustomCategories(categories: List<String>): List<String> {
        val cleaned = normalizeCustomCategoryList(categories)
        val arr = JSONArray()
        cleaned.forEach { arr.put(it) }
        synchronized(cacheLock) {
            cachedCustomCategories = cleaned
        }
        prefs.edit().putString(KEY_CUSTOM_CATEGORIES, arr.toString()).commit()
        return cleaned
    }

    fun addCustomCategory(rawName: String): List<String> {
        val clean = cleanCategoryName(rawName) ?: return loadCustomCategories()
        val current = loadCustomCategories()
        if (current.any { it.equals(clean, ignoreCase = true) }) return current
        return saveCustomCategories(current + clean)
    }

    fun renameCustomCategory(oldName: String, newName: String): List<String> {
        val cleanNew = cleanCategoryName(newName) ?: return loadCustomCategories()
        val current = loadCustomCategories()
        val replaced = current.map { if (it.equals(oldName, ignoreCase = true)) cleanNew else it }
        return saveCustomCategories(if (replaced.any { it.equals(cleanNew, ignoreCase = true) }) replaced else replaced + cleanNew)
    }

    fun removeCustomCategory(name: String): List<String> {
        val current = loadCustomCategories()
        return saveCustomCategories(current.filterNot { it.equals(name, ignoreCase = true) })
    }

    fun exportBackupSnapshot(): NotesBackupSnapshot {
        val notes = loadNotes()
        val json = cachedNotesJson ?: serializeNotes(notes).also { cachedNotesJson = it }
        val customCats = loadCustomCategories()
        val catsArr = JSONArray()
        customCats.forEach { catsArr.put(it) }
        return NotesBackupSnapshot(
            notesJson = json,
            noteCount = notes.size,
            customCategoriesJson = catsArr.toString()
        )
    }

    fun importBackupSnapshot(snapshot: NotesBackupSnapshot): List<UserNote> {
        val parsed = parseNotesJson(snapshot.notesJson)
        saveNotes(parsed)
        val parsedCategories = parseCustomCategoriesJson(snapshot.customCategoriesJson)
        saveCustomCategories(parsedCategories)
        return parsed
    }

    private fun sortNotes(notes: List<UserNote>): List<UserNote> {
        return notes.sortedWith(
            compareByDescending<UserNote> { it.isPinned }
                .thenByDescending { it.updatedAtMs }
        )
    }

    private fun serializeNotes(notes: List<UserNote>): String {
        val arr = JSONArray()
        notes.forEach { note ->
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
            note.imagePaths.forEach { path ->
                if (path.isNotBlank()) imagesArr.put(path)
            }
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
            arr.put(
                JSONObject().apply {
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
                }
            )
        }
        return arr.toString()
    }

    private fun parseNotesJson(raw: String): List<UserNote> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = ArrayList<UserNote>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                val title = obj.optString("title", "")
                val content = obj.optString("content", "")
                val afterPhotosContent = obj.optString("afterPhotosContent", "")
                val afterVoiceContent = obj.optString("afterVoiceContent", "")
                val category = obj.optString("category", "Personal").ifBlank { "Personal" }
                val colorKey = obj.optString("colorKey", "DEFAULT").ifBlank { "DEFAULT" }
                val isPinned = obj.optBoolean("isPinned", false)
                val isChecklist = obj.optBoolean("isChecklist", false)
                val checklistArr = obj.optJSONArray("checklistItems")
                val checklist = if (checklistArr != null && checklistArr.length() > 0) {
                    ArrayList<NoteChecklistItem>(checklistArr.length()).apply {
                        for (j in 0 until checklistArr.length()) {
                            val itemObj = checklistArr.optJSONObject(j) ?: continue
                            val itemId = itemObj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                            val text = itemObj.optString("text", "")
                            val checked = itemObj.optBoolean("checked", false)
                            add(NoteChecklistItem(id = itemId, text = text, checked = checked))
                        }
                    }
                } else {
                    emptyList()
                }
                val imagesArr = obj.optJSONArray("imagePaths")
                val imagePaths = if (imagesArr != null && imagesArr.length() > 0) {
                    ArrayList<String>(imagesArr.length()).apply {
                        for (j in 0 until imagesArr.length()) {
                            val p = imagesArr.optString(j, "").trim()
                            if (p.isNotEmpty()) add(p)
                        }
                    }
                } else {
                    emptyList()
                }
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
                } else {
                    emptyMap()
                }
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
                } else {
                    emptyMap()
                }
                val audioArr = obj.optJSONArray("audioClips")
                val audioClips = if (audioArr != null && audioArr.length() > 0) {
                    ArrayList<NoteAudioClip>(audioArr.length()).apply {
                        for (j in 0 until audioArr.length()) {
                            val clipObj = audioArr.optJSONObject(j) ?: continue
                            val clipPath = clipObj.optString("filePath", "").trim()
                            if (clipPath.isEmpty()) continue
                            val clipId = clipObj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
                            val durationMs = clipObj.optLong("durationMs", 0L).coerceAtLeast(0L)
                            val caption = clipObj.optString("caption", "")
                            add(NoteAudioClip(id = clipId, filePath = clipPath, durationMs = durationMs, caption = caption))
                        }
                    }
                } else {
                    emptyList()
                }
                val bodyFontSize = obj.optString("bodyFontSize", "MD").ifBlank { "MD" }
                val bodyBold = obj.optBoolean("bodyBold", false)
                val bodyItalic = obj.optBoolean("bodyItalic", false)
                val bodyAlign = obj.optString("bodyAlign", "LEFT").ifBlank { "LEFT" }
                val photoSize = normalizeNotePhotoSize(obj.optString("photoSize", "MD"))
                val now = System.currentTimeMillis()
                val createdAtMs = obj.optLong("createdAtMs", now).takeIf { it > 0L } ?: now
                val updatedAtMs = obj.optLong("updatedAtMs", createdAtMs).takeIf { it > 0L } ?: createdAtMs
                result.add(
                    UserNote(
                        id = id,
                        title = title,
                        content = content,
                        afterPhotosContent = afterPhotosContent,
                        afterVoiceContent = afterVoiceContent,
                        category = category,
                        colorKey = colorKey,
                        isPinned = isPinned,
                        isChecklist = isChecklist,
                        checklistItems = checklist,
                        imagePaths = imagePaths,
                        imageCaptions = imageCaptions,
                        imageSizes = imageSizes,
                        audioClips = audioClips,
                        bodyFontSize = bodyFontSize,
                        bodyBold = bodyBold,
                        bodyItalic = bodyItalic,
                        bodyAlign = bodyAlign,
                        photoSize = photoSize,
                        createdAtMs = createdAtMs,
                        updatedAtMs = updatedAtMs
                    )
                )
            }
            sortNotes(result)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeCustomCategoryList(list: List<String>): List<String> {
        val seen = HashSet<String>()
        val result = ArrayList<String>(list.size)
        list.forEach { raw ->
            val clean = cleanCategoryName(raw) ?: return@forEach
            val lower = clean.lowercase()
            if (seen.add(lower)) {
                result.add(clean)
            }
        }
        return result
    }

    private fun parseCustomCategoriesJson(raw: String): List<String> {
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "")
                cleanCategoryName(item)?.let { list.add(it) }
            }
            normalizeCustomCategoryList(list)
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val PREFS_NAME = "bikash_hisab_notes"
        private const val KEY_NOTES = "notes_json"
        private const val KEY_CUSTOM_CATEGORIES = "custom_categories_json"

        private val RESERVED_CATEGORY_NAMES = setOf(
            "all", "pinned", "checklist", "custom",
            "personal", "work", "finance", "ideas", "shopping", "other"
        )

        fun cleanCategoryName(raw: String): String? {
            val trimmed = raw.trim().take(24).trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.lowercase() in RESERVED_CATEGORY_NAMES) return null
            return trimmed
        }

        private val cacheLock = Any()
        @Volatile private var cachedNotes: List<UserNote>? = null
        @Volatile private var cachedNotesJson: String? = null
        @Volatile private var cachedCustomCategories: List<String>? = null
    }
}
