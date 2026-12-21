package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.preferences.NoteAudioClip
import com.example.data.preferences.NoteChecklistItem
import com.example.data.preferences.NoteEditorSnapshot
import com.example.data.preferences.NoteUndoHistory
import com.example.data.preferences.UserNote
import com.example.data.preferences.computeNoteRupeeSum
import com.example.data.preferences.normalizeNotePhotoSize
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.util.AppFormatters
import com.example.util.NoteMediaHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal data class NoteAccentSpec(
    val key: String,
    val label: String,
    val color: Color?
)

internal val NoteAccentOptions = buildList {
    add(NoteAccentSpec("DEFAULT", "Auto", null))
    NotesNeonPalettes.forEach { pal ->
        add(NoteAccentSpec(pal.key, pal.label, pal.primary))
    }
}

internal val NoteCategories = listOf(
    "Personal",
    "Work",
    "Finance",
    "Ideas",
    "Shopping",
    "Other"
)

private val NoteEditorChecklistRowShape = RoundedCornerShape(16.dp)
private val NoteEditorChecklistBorderColor = Color.White.copy(alpha = 0.14f)
private val NoteEditorChecklistBgColor = Color.White.copy(alpha = 0.06f)

internal fun noteAccentColor(colorKey: String): Color? {
    return NoteAccentOptions.firstOrNull { it.key == colorKey }?.color
}

private val noteDayKeyFmtTl = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd", Locale.US) }
private val noteTimeOnlyFmtTl = ThreadLocal.withInitial { SimpleDateFormat("h:mm a", Locale.US) }
private val noteDayTimeFmtTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy, h:mm a", Locale.US) }
private val noteFullDateFmtTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy", Locale.US) }

internal fun formatNoteTimestamp(millis: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - millis
    return when {
        diff < 60_000L -> "Just now"
        diff < 86_400_000L -> {
            val todayFmt = noteDayKeyFmtTl.get()!!
            val targetDate = Date(millis)
            if (todayFmt.format(Date(now)) == todayFmt.format(targetDate)) {
                noteTimeOnlyFmtTl.get()!!.format(targetDate)
            } else {
                noteDayTimeFmtTl.get()!!.format(targetDate)
            }
        }
        else -> noteFullDateFmtTl.get()!!.format(Date(millis))
    }
}

internal fun buildNoteShareText(note: UserNote): String {
    return buildString {
        if (note.title.isNotBlank()) {
            append(note.title.trim())
            append("\n\n")
        }
        val textBlocks = ArrayList<String>()
        if (note.content.isNotBlank()) textBlocks.add(note.content.trim())
        note.imagePaths.forEach { path ->
            val cap = note.imageCaptions[path]?.trim()
            if (!cap.isNullOrEmpty()) textBlocks.add(cap)
        }
        if (note.afterPhotosContent.isNotBlank()) textBlocks.add(note.afterPhotosContent.trim())
        note.audioClips.forEach { clip ->
            val cap = clip.caption.trim()
            if (cap.isNotEmpty()) textBlocks.add(cap)
        }
        if (note.afterVoiceContent.isNotBlank()) textBlocks.add(note.afterVoiceContent.trim())
        if (textBlocks.isNotEmpty()) {
            append(textBlocks.joinToString("\n\n"))
        }
        if (note.checklistItems.isNotEmpty()) {
            if (textBlocks.isNotEmpty()) append("\n\n")
            note.checklistItems.forEachIndexed { idx, item ->
                if (item.text.isNotBlank()) {
                    append(if (item.checked) "[x] " else "[ ] ")
                    append(item.text.trim())
                    if (idx < note.checklistItems.lastIndex) append("\n")
                }
            }
        }
    }.trim()
}

private sealed interface NoteActiveTarget {
    data object MainBody : NoteActiveTarget
    data class PhotoCaption(val path: String) : NoteActiveTarget
    data class VoiceCaption(val clipId: String) : NoteActiveTarget
}

private fun countWordsZeroAlloc(text: String): Int {
    var count = 0
    var inWord = false
    for (i in 0 until text.length) {
        if (text[i].isWhitespace()) {
            inWord = false
        } else if (!inWord) {
            inWord = true
            count++
        }
    }
    return count
}

@Composable
internal fun NoteEditorOverlay(
    existingNote: UserNote?,
    startAsChecklist: Boolean,
    initialCategory: String = "Personal",
    customCategories: List<String> = emptyList(),
    onAddCustomCategory: (String) -> Unit = {},
    isDarkMode: Boolean,
    onSave: (UserNote) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF9FB0C2) else Color(0xFF475569)
    val emeraldUiColor = if (isDarkMode) NeonEmerald else NeonEmeraldLightText
    val goldUiColor = if (isDarkMode) NeonGold else NeonGoldLightText
    val coralUiColor = if (isDarkMode) NeonCoral else NeonCoralLightText
    val deleteIconTint = if (isDarkMode) Color(0xFFFF4D6D) else Color(0xFFE11D48)
    val subtleDivider = if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color(0xFFCBD5E1)
    val dialogContainer = if (isDarkMode) Color(0xFF0E131B) else Color.White

    var title by remember(existingNote?.id) { mutableStateOf(existingNote?.title ?: "") }
    var content by remember(existingNote?.id) { mutableStateOf(existingNote?.content ?: "") }
    var activeTarget by remember { mutableStateOf<NoteActiveTarget>(NoteActiveTarget.MainBody) }
    var category by remember(existingNote?.id, initialCategory) {
        mutableStateOf(existingNote?.category ?: initialCategory)
    }
    var showCustomEditorCatDialog by remember { mutableStateOf(false) }
    var customEditorCatInput by remember { mutableStateOf("") }
    var colorKey by remember(existingNote?.id) { mutableStateOf(existingNote?.colorKey ?: "DEFAULT") }
    var isPinned by remember(existingNote?.id) { mutableStateOf(existingNote?.isPinned ?: false) }
    var isChecklist by remember(existingNote?.id, startAsChecklist) {
        mutableStateOf(existingNote?.isChecklist ?: startAsChecklist)
    }
    val checklistItems = remember(existingNote?.id, startAsChecklist) {
        mutableStateListOf<NoteChecklistItem>().apply {
            val initial = existingNote?.checklistItems.orEmpty()
            if (initial.isNotEmpty()) {
                addAll(initial)
            } else if (startAsChecklist) {
                add(NoteChecklistItem(text = ""))
            }
        }
    }
    val imagePaths = remember(existingNote?.id) {
        mutableStateListOf<String>().apply {
            addAll(existingNote?.imagePaths.orEmpty())
        }
    }
    val imageCaptions = remember(existingNote?.id) {
        mutableStateMapOf<String, String>().apply {
            existingNote?.imageCaptions?.forEach { (path, caption) ->
                if (caption.isNotEmpty()) put(path, caption)
            }
            val legacyAfterPhotos = existingNote?.afterPhotosContent.orEmpty()
            val lastPath = existingNote?.imagePaths?.lastOrNull()
            if (legacyAfterPhotos.isNotBlank() && lastPath != null && !containsKey(lastPath)) {
                put(lastPath, legacyAfterPhotos)
            }
        }
    }
    val imageSizes = remember(existingNote?.id) {
        mutableStateMapOf<String, String>().apply {
            val defaultSz = normalizeNotePhotoSize(existingNote?.photoSize)
            existingNote?.imageSizes?.forEach { (path, sz) ->
                put(path, normalizeNotePhotoSize(sz))
            }
            existingNote?.imagePaths?.forEach { path ->
                if (!containsKey(path) && defaultSz != "MD") {
                    put(path, defaultSz)
                }
            }
        }
    }
    val audioClips = remember(existingNote?.id) {
        mutableStateListOf<NoteAudioClip>().apply {
            val initial = existingNote?.audioClips.orEmpty()
            val legacyAfterVoice = existingNote?.afterVoiceContent.orEmpty()
            if (legacyAfterVoice.isNotBlank() && initial.isNotEmpty() && initial.last().caption.isBlank()) {
                addAll(initial.dropLast(1))
                add(initial.last().copy(caption = legacyAfterVoice))
            } else {
                addAll(initial)
            }
        }
    }
    var bodyFontSize by remember(existingNote?.id) { mutableStateOf(existingNote?.bodyFontSize ?: "MD") }
    var bodyBold by remember(existingNote?.id) { mutableStateOf(existingNote?.bodyBold ?: false) }
    var bodyItalic by remember(existingNote?.id) { mutableStateOf(existingNote?.bodyItalic ?: false) }
    var bodyAlign by remember(existingNote?.id) { mutableStateOf(existingNote?.bodyAlign ?: "LEFT") }
    var photoSize by remember(existingNote?.id) { mutableStateOf(normalizeNotePhotoSize(existingNote?.photoSize)) }

    val undoHistory = remember(existingNote?.id, startAsChecklist) { NoteUndoHistory(maxSteps = 50) }
    var undoCount by remember(existingNote?.id, startAsChecklist) { mutableStateOf(0) }
    var undoBannerMessage by remember(existingNote?.id, startAsChecklist) { mutableStateOf<String?>(null) }
    var undoBannerVersion by remember(existingNote?.id, startAsChecklist) { mutableStateOf(0) }

    LaunchedEffect(undoBannerVersion) {
        if (undoBannerMessage != null) {
            delay(5_000L)
            undoBannerMessage = null
        }
    }

    var showColorPicker by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showToolsMenu by remember { mutableStateOf(false) }
    var showTextFormatPanel by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var showDrawingPad by remember { mutableStateOf(false) }
    var activePhotoWindowPath by remember(existingNote?.id) { mutableStateOf<String?>(null) }
    var hiddenThumbPhotoPath by remember(existingNote?.id) { mutableStateOf<String?>(null) }
    val photoBoundsMap = remember(existingNote?.id) { HashMap<String, Rect>() }
    var isAttachingImage by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isAttachingImage = true
                val savedPath = NoteMediaHelper.copyImageToNoteMedia(context, uri)
                isAttachingImage = false
                if (savedPath != null) {
                    imagePaths.add(savedPath)
                } else {
                    Toast.makeText(context, "Could not attach photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showTextFormatPanel = false
            isRecordingVoice = true
        } else {
            Toast.makeText(context, "Microphone permission is required for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

    val previewPalette = remember(colorKey, category, existingNote?.id) {
        resolveNoteNeonPalette(
            UserNote(
                id = existingNote?.id ?: "new_note",
                category = category,
                colorKey = colorKey
            ),
            fallbackIndex = if (colorKey == "DEFAULT") 0 else -1
        )
    }
    val accentColor = noteAccentColor(colorKey) ?: previewPalette.primary
    val accentUiColor = if (isDarkMode) accentColor else previewPalette.lightAccent

    fun captureSnapshot(actionLabel: String = "Change"): NoteEditorSnapshot {
        return NoteEditorSnapshot(
            title = title,
            content = content,
            category = category,
            colorKey = colorKey,
            isPinned = isPinned,
            isChecklist = isChecklist,
            checklistItems = checklistItems.toList(),
            imagePaths = imagePaths.toList(),
            imageCaptions = imageCaptions.toMap(),
            imageSizes = imageSizes.toMap(),
            audioClips = audioClips.toList(),
            photoSize = photoSize,
            actionLabel = actionLabel
        )
    }

    fun pushStructuralUndo(actionLabel: String) {
        undoHistory.pushStructural(captureSnapshot(actionLabel))
        undoCount = undoHistory.count
        undoBannerMessage = actionLabel
        undoBannerVersion++
    }

    fun recordTextUndo(fieldKey: String, oldText: String, newText: String) {
        val banner = undoHistory.recordTextEdit(
            beforeSnapshot = captureSnapshot(),
            fieldKey = fieldKey,
            oldText = oldText,
            newText = newText
        )
        undoCount = undoHistory.count
        if (banner != null) {
            undoBannerMessage = banner.actionLabel
            undoBannerVersion++
        }
    }

    fun performUndo() {
        val snap = undoHistory.popUndo() ?: return
        title = snap.title
        content = snap.content
        category = snap.category
        colorKey = snap.colorKey
        isPinned = snap.isPinned
        isChecklist = snap.isChecklist
        checklistItems.clear()
        checklistItems.addAll(snap.checklistItems)
        imagePaths.clear()
        imagePaths.addAll(snap.imagePaths)
        imageCaptions.clear()
        imageCaptions.putAll(snap.imageCaptions)
        imageSizes.clear()
        imageSizes.putAll(snap.imageSizes)
        audioClips.clear()
        audioClips.addAll(snap.audioClips)
        photoSize = snap.photoSize
        activePhotoWindowPath = null
        hiddenThumbPhotoPath = null
        undoCount = undoHistory.count
        undoBannerMessage = null
    }

    fun buildCurrentNote(): UserNote {
        val now = System.currentTimeMillis()
        val cleanedChecklist = checklistItems.filter { it.text.isNotBlank() }
        val activeCaptions = LinkedHashMap<String, String>()
        val activeSizes = LinkedHashMap<String, String>()
        imagePaths.forEach { path ->
            val cap = imageCaptions[path]?.trimEnd().orEmpty()
            if (cap.isNotBlank()) activeCaptions[path] = cap
            val sz = imageSizes[path]
            if (!sz.isNullOrBlank()) activeSizes[path] = normalizeNotePhotoSize(sz)
        }
        return UserNote(
            id = existingNote?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            content = content.trimEnd(),
            category = category,
            colorKey = colorKey,
            isPinned = isPinned,
            isChecklist = isChecklist && cleanedChecklist.isNotEmpty(),
            checklistItems = cleanedChecklist,
            imagePaths = imagePaths.toList(),
            imageCaptions = activeCaptions,
            imageSizes = activeSizes,
            audioClips = audioClips.map { it.copy(caption = it.caption.trimEnd()) },
            bodyFontSize = bodyFontSize,
            bodyBold = bodyBold,
            bodyItalic = bodyItalic,
            bodyAlign = bodyAlign,
            photoSize = normalizeNotePhotoSize(photoSize),
            createdAtMs = existingNote?.createdAtMs ?: now,
            updatedAtMs = now
        )
    }

    fun hasAnyContent(): Boolean {
        return title.isNotBlank() ||
            content.isNotBlank() ||
            checklistItems.any { it.text.isNotBlank() } ||
            imagePaths.isNotEmpty() ||
            audioClips.isNotEmpty()
    }

    fun saveAndClose() {
        isRecordingVoice = false
        if (hasAnyContent()) {
            val candidate = buildCurrentNote()
            val shouldSave = existingNote == null ||
                !com.example.data.preferences.areNotesEquivalentIgnoringTimestamps(existingNote, candidate)
            if (shouldSave) {
                onSave(candidate)
            }
        } else if (existingNote != null && onDelete != null) {
            onDelete(existingNote.id)
        }
        onClose()
    }

    BackHandler {
        when {
            showCategoryMenu -> showCategoryMenu = false
            showToolsMenu -> showToolsMenu = false
            showColorPicker -> showColorPicker = false
            else -> saveAndClose()
        }
    }

    val wordCount by remember {
        derivedStateOf {
            var total = countWordsZeroAlloc(title) + countWordsZeroAlloc(content)
            for (i in 0 until imagePaths.size) {
                val cap = imageCaptions[imagePaths[i]]
                if (!cap.isNullOrEmpty()) total += countWordsZeroAlloc(cap)
            }
            for (i in 0 until audioClips.size) {
                val cap = audioClips[i].caption
                if (cap.isNotEmpty()) total += countWordsZeroAlloc(cap)
            }
            for (i in 0 until checklistItems.size) {
                total += countWordsZeroAlloc(checklistItems[i].text)
            }
            total
        }
    }
    val charCount by remember {
        derivedStateOf {
            var total = title.length + content.length
            for (i in 0 until imagePaths.size) {
                total += imageCaptions[imagePaths[i]]?.length ?: 0
            }
            for (i in 0 until audioClips.size) {
                total += audioClips[i].caption.length
            }
            for (i in 0 until checklistItems.size) {
                total += checklistItems[i].text.length
            }
            total
        }
    }
    val rupeeSum by remember {
        derivedStateOf {
            val photoTexts = imagePaths.mapNotNull { imageCaptions[it] }
            val voiceTexts = audioClips.map { it.caption }
            computeNoteRupeeSum(
                title,
                content,
                checklistTexts = checklistItems.map { it.text },
                extraTexts = photoTexts + voiceTexts
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
    ) {
        NotesNeonBackdrop(breathAlpha = 0.92f, isDarkMode = isDarkMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                val editorCategories = remember(customCategories, category) {
                    val seen = HashSet<String>()
                    val list = ArrayList<String>()
                    fun addUnique(c: String) {
                        val trimmed = c.trim()
                        if (trimmed.isNotEmpty() && seen.add(trimmed.lowercase())) list.add(trimmed)
                    }
                    NoteCategories.forEach { addUnique(it) }
                    customCategories.forEach { addUnique(it) }
                    addUnique(category)
                    list
                }

                // Top Neon Glass Editor Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .neonHeaderGlass(breathAlpha = 0.92f, isDarkMode = isDarkMode, cornerRadius = 26.dp)
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoteIconTooltip(label = "Back", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = { saveAndClose() },
                            modifier = Modifier.testTag("note_editor_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Save and go back",
                                tint = textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Single Category Selector Icon (red Category icon, expands glass strip like Theme icon)
                    val categoryRedTint = if (isDarkMode) Color(0xFFFF5252) else Color(0xFFDC2626)
                    NoteIconTooltip(label = "Category ($category)", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = {
                                val next = !showCategoryMenu
                                showCategoryMenu = next
                                if (next) {
                                    showToolsMenu = false
                                    showColorPicker = false
                                }
                            },
                            modifier = Modifier.testTag("note_editor_category_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = "Select category ($category)",
                                tint = if (showCategoryMenu) categoryRedTint else categoryRedTint.copy(alpha = 0.90f)
                            )
                        }
                    }

                    // Single 5-Option Tools Icon (expands glass strip like Theme icon)
                    val anyToolActive = isRecordingVoice || isChecklist || showTextFormatPanel
                    NoteIconTooltip(label = "Tools", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = {
                                val next = !showToolsMenu
                                showToolsMenu = next
                                if (next) {
                                    showCategoryMenu = false
                                    showColorPicker = false
                                }
                            },
                            modifier = Modifier.testTag("note_editor_tools_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = "Note tools",
                                tint = when {
                                    showToolsMenu -> emeraldUiColor
                                    anyToolActive -> emeraldUiColor
                                    else -> textSecondary
                                }
                            )
                        }
                    }

                    NoteIconTooltip(label = "Theme Color", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = {
                                val next = !showColorPicker
                                showColorPicker = next
                                if (next) {
                                    showCategoryMenu = false
                                    showToolsMenu = false
                                }
                            },
                            modifier = Modifier.testTag("note_editor_palette_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Change note color",
                                tint = accentUiColor
                            )
                        }
                    }

                    val canUndo = undoCount > 0
                    NoteIconTooltip(label = "Undo", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = { performUndo() },
                            enabled = canUndo,
                            modifier = Modifier
                                .alpha(if (canUndo) 1f else 0.35f)
                                .testTag("note_editor_undo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo inside note",
                                tint = if (canUndo) accentUiColor else textSecondary
                            )
                        }
                    }

                    if (existingNote != null && onDelete != null) {
                        NoteIconTooltip(label = "Delete", isDarkMode = isDarkMode) {
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("note_editor_delete_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = deleteIconTint
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .neonGoldEmeraldButton(breathAlpha = 0.92f, cornerRadius = 18.dp)
                            .clickable { saveAndClose() }
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                            .testTag("note_editor_save_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                // Animated Neon Category Strip (matches Theme icon strip)
                AnimatedVisibility(
                    visible = showCategoryMenu,
                    modifier = Modifier.graphicsLayer(),
                    enter = appExpandPanelEnter(),
                    exit = appExpandPanelExit()
                ) {
                    LazyRow(
                        state = rememberLazyListState(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .neonSearchBarGlass(breathAlpha = 0.90f, isDarkMode = isDarkMode, cornerRadius = 20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "cat_custom", contentType = "note_category_chip") {
                            EditorStripOptionPill(
                                label = "Custom",
                                active = false,
                                isDarkMode = isDarkMode,
                                activeColor = coralUiColor,
                                textPrimary = coralUiColor,
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Custom category",
                                        tint = coralUiColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    showCategoryMenu = false
                                    customEditorCatInput = ""
                                    showCustomEditorCatDialog = true
                                }
                            )
                        }
                        items(
                            items = editorCategories,
                            key = { "cat_${it.lowercase()}" },
                            contentType = { "note_category_chip" }
                        ) { cat ->
                            val active = cat.equals(category, ignoreCase = true)
                            EditorStripOptionPill(
                                label = cat,
                                active = active,
                                isDarkMode = isDarkMode,
                                activeColor = accentUiColor,
                                textPrimary = textPrimary,
                                leadingContent = {
                                    Icon(
                                        imageVector = categoryIconFor(cat),
                                        contentDescription = cat,
                                        tint = if (active) accentUiColor else textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                showCheckWhenActive = true,
                                onClick = {
                                    category = cat
                                    showCategoryMenu = false
                                }
                            )
                        }
                    }
                }

                // Animated Neon 5-Option Tools Strip (matches Theme icon strip)
                AnimatedVisibility(
                    visible = showToolsMenu,
                    modifier = Modifier.graphicsLayer(),
                    enter = appExpandPanelEnter(),
                    exit = appExpandPanelExit()
                ) {
                    LazyRow(
                        state = rememberLazyListState(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .neonSearchBarGlass(breathAlpha = 0.90f, isDarkMode = isDarkMode, cornerRadius = 20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "tool_voice", contentType = "note_tool_chip") {
                            EditorStripOptionPill(
                                label = if (isRecordingVoice) "Stop" else "Voice",
                                active = isRecordingVoice,
                                isDarkMode = isDarkMode,
                                activeColor = coralUiColor,
                                textPrimary = textPrimary,
                                modifier = Modifier.testTag("note_toolbar_voice_btn"),
                                leadingContent = {
                                    NoteVoiceWaveformGlyph(
                                        tint = if (isRecordingVoice) coralUiColor else textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showToolsMenu = false
                                    if (isRecordingVoice) {
                                        isRecordingVoice = false
                                    } else {
                                        val hasMicPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasMicPerm) {
                                            showTextFormatPanel = false
                                            isRecordingVoice = true
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                            )
                        }
                        item(key = "tool_photo", contentType = "note_tool_chip") {
                            EditorStripOptionPill(
                                label = "Photo",
                                active = false,
                                isDarkMode = isDarkMode,
                                activeColor = accentUiColor,
                                textPrimary = textPrimary,
                                modifier = Modifier.testTag("note_toolbar_image_btn"),
                                leadingContent = {
                                    NoteGalleryGlyph(
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showToolsMenu = false
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                        item(key = "tool_sketch", contentType = "note_tool_chip") {
                            EditorStripOptionPill(
                                label = "Sketch",
                                active = false,
                                isDarkMode = isDarkMode,
                                activeColor = accentUiColor,
                                textPrimary = textPrimary,
                                modifier = Modifier.testTag("note_toolbar_draw_btn"),
                                leadingContent = {
                                    NoteSquiggleGlyph(
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showToolsMenu = false
                                    showTextFormatPanel = false
                                    showDrawingPad = true
                                }
                            )
                        }
                        item(key = "tool_checklist", contentType = "note_tool_chip") {
                            EditorStripOptionPill(
                                label = if (isChecklist) "Add Item" else "Checklist",
                                active = isChecklist,
                                isDarkMode = isDarkMode,
                                activeColor = emeraldUiColor,
                                textPrimary = textPrimary,
                                modifier = Modifier.testTag("note_toolbar_checklist_btn"),
                                leadingContent = {
                                    NoteChecklistBoxGlyph(
                                        tint = if (isChecklist) emeraldUiColor else textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                showCheckWhenActive = true,
                                onClick = {
                                    showToolsMenu = false
                                    if (!isChecklist) {
                                        isChecklist = true
                                        if (checklistItems.isEmpty()) {
                                            checklistItems.add(NoteChecklistItem(text = ""))
                                        }
                                    } else {
                                        checklistItems.add(NoteChecklistItem(text = ""))
                                    }
                                }
                            )
                        }
                        item(key = "tool_text", contentType = "note_tool_chip") {
                            EditorStripOptionPill(
                                label = "Text",
                                active = showTextFormatPanel,
                                isDarkMode = isDarkMode,
                                activeColor = accentUiColor,
                                textPrimary = textPrimary,
                                modifier = Modifier.testTag("note_toolbar_text_btn"),
                                leadingContent = {
                                    NoteTextTGlyph(
                                        tint = if (showTextFormatPanel) accentUiColor else textSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                showCheckWhenActive = true,
                                onClick = {
                                    showToolsMenu = false
                                    showTextFormatPanel = !showTextFormatPanel
                                }
                            )
                        }
                    }
                }

                // Animated Neon Color Picker Strip
                AnimatedVisibility(
                    visible = showColorPicker,
                    modifier = Modifier.graphicsLayer(),
                    enter = appExpandPanelEnter(),
                    exit = appExpandPanelExit()
                ) {
                    LazyRow(
                        state = rememberLazyListState(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .neonSearchBarGlass(breathAlpha = 0.90f, isDarkMode = isDarkMode, cornerRadius = 20.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(
                            items = NoteAccentOptions,
                            key = { it.key },
                            contentType = { "note_color_swatch" }
                        ) { spec ->
                            val isSelected = spec.key == colorKey
                            val swatchColor = spec.color ?: if (isDarkMode) Color(0xFF1F2937) else Color(0xFFE2E8F0)
                            val checkTint = if (swatchColor.luminance() > 0.58f) Color(0xFF0F172A) else Color.White
                            NoteIconTooltip(label = spec.label, isDarkMode = isDarkMode) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                if (isDarkMode) Color.White else Color(0xFF0F172A)
                                            } else {
                                                if (isDarkMode) Color.White.copy(alpha = 0.25f) else Color(0xFF94A3B8)
                                            },
                                            shape = CircleShape
                                        )
                                        .clickable { colorKey = spec.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = spec.label,
                                            tint = checkTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                // Scrollable Neon Glass Note Canvas with Bottom-Right ₹ Total Corner Badge
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .neonNoteCardGlass(
                            palette = previewPalette,
                            breathAlpha = 0.92f,
                            isPinned = isPinned,
                            isDarkMode = isDarkMode,
                            cornerRadius = 26.dp
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 18.dp,
                                end = 18.dp,
                                top = 18.dp,
                                bottom = if (rupeeSum.matchCount > 0) 64.dp else 18.dp
                            )
                    ) {
                    // Title input
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (title.isEmpty()) {
                            Text(
                                text = "Title",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textSecondary.copy(alpha = 0.55f)
                            )
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { updated ->
                                recordTextUndo("title", title, updated)
                                title = updated
                            },
                            textStyle = TextStyle(
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary,
                                lineHeight = 30.sp
                            ),
                            cursorBrush = SolidColor(accentColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("note_editor_title_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = subtleDivider)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Body input
                    val bodyFontSp = when (bodyFontSize) {
                        "SM" -> 13.5.sp
                        "LG" -> 18.5.sp
                        else -> 15.5.sp
                    }
                    val bodyLineSp = when (bodyFontSize) {
                        "SM" -> 20.sp
                        "LG" -> 27.sp
                        else -> 23.sp
                    }
                    val bodyWeight = if (bodyBold) FontWeight.Bold else FontWeight.Normal
                    val bodyStyle = if (bodyItalic) FontStyle.Italic else FontStyle.Normal
                    val bodyTextAlign = if (bodyAlign == "CENTER") TextAlign.Center else TextAlign.Start
                    val hasAttachments = isChecklist || imagePaths.isNotEmpty() || audioClips.isNotEmpty()

                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (content.isEmpty()) {
                            Text(
                                text = if (isChecklist) "Optional note..." else "Start writing your note...",
                                fontSize = bodyFontSp,
                                fontWeight = bodyWeight,
                                fontStyle = bodyStyle,
                                textAlign = bodyTextAlign,
                                color = textSecondary.copy(alpha = 0.55f),
                                lineHeight = bodyLineSp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BasicTextField(
                            value = content,
                            onValueChange = { updated ->
                                recordTextUndo("body", content, updated)
                                content = updated
                            },
                            textStyle = TextStyle(
                                fontSize = bodyFontSp,
                                fontWeight = bodyWeight,
                                fontStyle = bodyStyle,
                                textAlign = bodyTextAlign,
                                color = textPrimary,
                                lineHeight = bodyLineSp
                            ),
                            cursorBrush = SolidColor(accentUiColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = if (hasAttachments) 96.dp else 220.dp)
                                .onFocusChanged { if (it.isFocused) activeTarget = NoteActiveTarget.MainBody }
                                .testTag("note_editor_body_input")
                        )
                    }

                    // Attached Photos & Sketches (clean sized grid; tapping opens floating zoomable window tab)
                    if (imagePaths.isNotEmpty() || isAttachingImage) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "PHOTOS & SKETCHES",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentUiColor,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        @OptIn(ExperimentalLayoutApi::class)
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val containerMaxWidth = maxWidth
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                imagePaths.forEachIndexed { idx, imgPath ->
                                    androidx.compose.runtime.key(imgPath) {
                                        val thisPhotoSize = normalizeNotePhotoSize(imageSizes[imgPath] ?: photoSize)
                                        val targetTabWidth = when (thisPhotoSize) {
                                            "SM" -> ((containerMaxWidth - 20.5.dp) / 3f).coerceAtLeast(84.dp)
                                            "MD" -> ((containerMaxWidth - 10.5.dp) / 2f).coerceAtLeast(124.dp)
                                            else -> containerMaxWidth
                                        }
                                        val targetPhotoHeight = when (thisPhotoSize) {
                                            "SM" -> 90.dp
                                            "LG" -> 236.dp
                                            else -> 148.dp
                                        }
                                        val animatedTabWidth by animateDpAsState(
                                            targetValue = targetTabWidth,
                                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
                                            label = "note_photo_tab_width"
                                        )
                                        val animatedPhotoHeight by animateDpAsState(
                                            targetValue = targetPhotoHeight,
                                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
                                            label = "note_photo_height"
                                        )
                                        val previewWidthPx = with(density) {
                                            when (thisPhotoSize) {
                                                "LG" -> 420.dp.roundToPx()
                                                "SM" -> 160.dp.roundToPx()
                                                else -> 260.dp.roundToPx()
                                            }
                                        }
                                        val previewHeightPx = with(density) {
                                            when (thisPhotoSize) {
                                                "LG" -> 280.dp.roundToPx()
                                                "SM" -> 130.dp.roundToPx()
                                                else -> 200.dp.roundToPx()
                                            }
                                        }
                                        val imgReq = remember(imgPath, previewWidthPx, previewHeightPx) {
                                            ImageRequest.Builder(context)
                                                .data(File(imgPath))
                                                .size(previewWidthPx, previewHeightPx)
                                                .precision(coil.size.Precision.INEXACT)
                                                .allowHardware(true)
                                                .crossfade(false)
                                                .build()
                                        }
                                        val captionText = imageCaptions[imgPath] ?: ""
                                        val isCompactCard = thisPhotoSize == "SM"

                                        Column(
                                            modifier = Modifier
                                                .width(animatedTabWidth)
                                                .clip(RoundedCornerShape(if (isCompactCard) 14.dp else 18.dp))
                                                .background(if (isDarkMode) Color(0xFF0A1018) else Color(0xFFF8FAFC))
                                                .border(
                                                    width = 1.dp,
                                                    color = accentUiColor.copy(alpha = if (isDarkMode) 0.35f else 0.28f),
                                                    shape = RoundedCornerShape(if (isCompactCard) 14.dp else 18.dp)
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(animatedPhotoHeight)
                                                    .onGloballyPositioned { coords ->
                                                        val pos = coords.positionInWindow()
                                                        photoBoundsMap[imgPath] = Rect(
                                                            offset = pos,
                                                            size = coords.size.toSize()
                                                        )
                                                    }
                                                    .clickable { activePhotoWindowPath = imgPath }
                                                    .testTag("note_editor_image_thumb")
                                            ) {
                                                AsyncImage(
                                                    model = imgReq,
                                                    contentDescription = "Note photo ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .graphicsLayer {
                                                            alpha = if (hiddenThumbPhotoPath == imgPath) 0f else 1f
                                                        }
                                                )
                                                if (imagePaths.size > 1 && !isCompactCard) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopStart)
                                                            .padding(7.dp)
                                                            .graphicsLayer {
                                                                alpha = if (hiddenThumbPhotoPath == imgPath) 0f else 1f
                                                            }
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(Color(0xB806090F))
                                                            .border(
                                                                0.8.dp,
                                                                Color.White.copy(alpha = 0.25f),
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = "${idx + 1} / ${imagePaths.size}",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }

                                            HorizontalDivider(color = subtleDivider)

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = if (isCompactCard) 8.dp else 12.dp,
                                                        vertical = if (isCompactCard) 7.dp else 10.dp
                                                    )
                                            ) {
                                                val capFontSp = if (isCompactCard) 12.sp else bodyFontSp
                                                val capLineSp = if (isCompactCard) 16.sp else bodyLineSp
                                                if (captionText.isEmpty()) {
                                                    Text(
                                                        text = if (isCompactCard) "Write..." else "Write below photo ${idx + 1}...",
                                                        fontSize = capFontSp,
                                                        fontWeight = bodyWeight,
                                                        fontStyle = bodyStyle,
                                                        textAlign = bodyTextAlign,
                                                        color = textSecondary.copy(alpha = 0.50f),
                                                        lineHeight = capLineSp,
                                                        maxLines = if (isCompactCard) 1 else Int.MAX_VALUE,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                                BasicTextField(
                                                    value = captionText,
                                                    onValueChange = { updated ->
                                                        recordTextUndo("photo_$imgPath", captionText, updated)
                                                        imageCaptions[imgPath] = updated
                                                    },
                                                    textStyle = TextStyle(
                                                        fontSize = capFontSp,
                                                        fontWeight = bodyWeight,
                                                        fontStyle = bodyStyle,
                                                        textAlign = bodyTextAlign,
                                                        color = textPrimary,
                                                        lineHeight = capLineSp
                                                    ),
                                                    cursorBrush = SolidColor(accentColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = if (isCompactCard) 24.dp else 44.dp)
                                                        .onFocusChanged {
                                                            if (it.isFocused) {
                                                                activeTarget = NoteActiveTarget.PhotoCaption(imgPath)
                                                            }
                                                        }
                                                        .testTag("note_editor_photo_caption_$idx")
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isAttachingImage) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (isDarkMode) Color.White.copy(alpha = 0.06f) else Color(0xFFF1F5F9))
                                            .border(1.dp, accentUiColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = accentUiColor,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Attached Voice Clips (each voice note has its own writable space below it)
                    if (audioClips.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "VOICE NOTES",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentUiColor,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (idx in audioClips.indices) {
                                val clip = audioClips[idx]
                                androidx.compose.runtime.key(clip.id) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        NoteAudioClipRow(
                                            clip = clip,
                                            accentColor = accentUiColor,
                                            onDelete = {
                                                pushStructuralUndo("Voice note removed")
                                                audioClips.removeAll { it.id == clip.id }
                                            },
                                            isDarkMode = isDarkMode
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            if (clip.caption.isEmpty()) {
                                                Text(
                                                    text = "Write below voice note ${idx + 1}...",
                                                    fontSize = bodyFontSp,
                                                    fontWeight = bodyWeight,
                                                    fontStyle = bodyStyle,
                                                    textAlign = bodyTextAlign,
                                                    color = textSecondary.copy(alpha = 0.50f),
                                                    lineHeight = bodyLineSp,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            BasicTextField(
                                                value = clip.caption,
                                                onValueChange = { updated ->
                                                    val pos = audioClips.indexOfFirst { it.id == clip.id }
                                                    if (pos >= 0) {
                                                        recordTextUndo("voice_${clip.id}", audioClips[pos].caption, updated)
                                                        audioClips[pos] = audioClips[pos].copy(caption = updated)
                                                    }
                                                },
                                                textStyle = TextStyle(
                                                    fontSize = bodyFontSp,
                                                    fontWeight = bodyWeight,
                                                    fontStyle = bodyStyle,
                                                    textAlign = bodyTextAlign,
                                                    color = textPrimary,
                                                    lineHeight = bodyLineSp
                                                ),
                                                cursorBrush = SolidColor(accentUiColor),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 36.dp)
                                                    .onFocusChanged {
                                                        if (it.isFocused) {
                                                            activeTarget = NoteActiveTarget.VoiceCaption(clip.id)
                                                        }
                                                    }
                                                    .testTag("note_editor_voice_caption_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Checklist Builder Section
                    if (isChecklist) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CHECKLIST",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentUiColor,
                                letterSpacing = 0.8.sp
                            )
                            val doneCount = checklistItems.count { it.checked && it.text.isNotBlank() }
                            val totalCount = checklistItems.count { it.text.isNotBlank() }
                            if (totalCount > 0) {
                                Text(
                                    text = "$doneCount/$totalCount done",
                                    fontSize = 11.5.sp,
                                    color = textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        for (index in checklistItems.indices) {
                            val item = checklistItems[index]
                            androidx.compose.runtime.key(item.id) {
                                NoteChecklistItemRow(
                                    item = item,
                                    accentColor = accentUiColor,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    isDarkMode = isDarkMode,
                                    onToggleChecked = {
                                        val idx = checklistItems.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) {
                                            val current = checklistItems[idx]
                                            checklistItems[idx] = current.copy(checked = !current.checked)
                                        }
                                    },
                                    onTextChange = { updated ->
                                        val idx = checklistItems.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) {
                                            recordTextUndo("check_${item.id}", checklistItems[idx].text, updated)
                                            checklistItems[idx] = checklistItems[idx].copy(text = updated)
                                        }
                                    },
                                    onRemove = {
                                        val idx = checklistItems.indexOfFirst { it.id == item.id }
                                        if (idx >= 0) {
                                            pushStructuralUndo("Item removed")
                                            checklistItems.removeAt(idx)
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .neonCategoryChip(
                                    isActive = true,
                                    accentColor = accentUiColor,
                                    breathAlpha = 0.92f,
                                    isDarkMode = isDarkMode,
                                    cornerRadius = 16.dp
                                )
                                .clickable { checklistItems.add(NoteChecklistItem(text = "")) }
                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                .testTag("note_editor_add_checklist_item"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = accentUiColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add Item",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                    }
                    }

                    // Bottom-Right Corner Live Sum of all ₹ amounts in this Note
                    androidx.compose.animation.AnimatedVisibility(
                        visible = rupeeSum.matchCount > 0,
                        enter = fadeIn(tween(220, easing = AppSilkEase)) + scaleIn(
                            initialScale = 0.88f,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                        ),
                        exit = fadeOut(tween(170, easing = AppExitEase)) + scaleOut(
                            targetScale = 0.90f,
                            animationSpec = tween(170, easing = AppExitEase)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 12.dp)
                    ) {
                        val totalFormatted = AppFormatters.formatAmount(rupeeSum.total, "₹")
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDarkMode) Color(0xD90A1416) else Color(0xF2ECFDF5))
                                .border(
                                    width = 1.dp,
                                    color = accentUiColor.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                                .testTag("note_editor_rupee_total_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Total (${rupeeSum.matchCount})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textSecondary
                            )
                            Text(
                                text = totalFormatted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = emeraldUiColor
                            )
                        }
                    }
                }

                // Animated Floating Undo Banner when anything inside Note is deleted/erased
                AnimatedVisibility(
                    visible = undoBannerMessage != null && undoCount > 0,
                    enter = slideInVertically(tween(240, easing = AppSilkEase)) { it / 2 } + fadeIn(tween(210, easing = AppSilkEase)),
                    exit = slideOutVertically(tween(190, easing = AppExitEase)) { it / 2 } + fadeOut(tween(160, easing = AppExitEase))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDarkMode) Color(0xE60B1418) else Color(0xFAFFFFFF))
                            .border(
                                width = 1.dp,
                                color = accentUiColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("note_editor_undo_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(goldUiColor)
                        )
                        Text(
                            text = undoBannerMessage ?: "Deleted",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(emeraldUiColor.copy(alpha = if (isDarkMode) 0.22f else 0.14f))
                                .border(0.9.dp, emeraldUiColor.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .clickable { performUndo() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("note_editor_undo_banner_action"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo delete",
                                tint = emeraldUiColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Undo",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = emeraldUiColor
                            )
                        }
                        NoteIconTooltip(label = "Dismiss", isDarkMode = isDarkMode) {
                            IconButton(
                                onClick = { undoBannerMessage = null },
                                modifier = Modifier.testTag("note_editor_undo_banner_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss undo banner",
                                    tint = textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Metadata & Share Bar (Undo moved to top header)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val editedText = existingNote?.let { "Edited ${formatNoteTimestamp(it.updatedAtMs)}" } ?: "New note"
                    Text(
                        text = "$editedText  •  $wordCount words  •  $charCount chars",
                        fontSize = 11.5.sp,
                        color = textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    NoteIconTooltip(label = "Share", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = {
                                val shareText = buildNoteShareText(buildCurrentNote())
                                if (shareText.isBlank()) {
                                    Toast.makeText(context, "Write something to share", Toast.LENGTH_SHORT).show()
                                } else {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Note"))
                                }
                            },
                            modifier = Modifier.testTag("note_editor_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share note",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Voice Recording Bar (when active)
                NoteVoiceRecorderBar(
                    isRecording = isRecordingVoice,
                    accentColor = accentUiColor,
                    onRecordingFinished = { clip ->
                        audioClips.add(clip)
                        isRecordingVoice = false
                    },
                    onRecordingCancelled = {
                        isRecordingVoice = false
                    },
                    isDarkMode = isDarkMode
                )

                // Collapsible Text Style Toolbar (when 'T' is active)
                NoteTextFormatPanel(
                    visible = showTextFormatPanel && !isRecordingVoice,
                    accentColor = accentUiColor,
                    fontSizeKey = bodyFontSize,
                    isBold = bodyBold,
                    isItalic = bodyItalic,
                    alignKey = bodyAlign,
                    isDarkMode = isDarkMode,
                    onSelectFontSize = { bodyFontSize = it },
                    onToggleBold = { bodyBold = !bodyBold },
                    onToggleItalic = { bodyItalic = !bodyItalic },
                    onSelectAlign = { bodyAlign = it },
                    onInsertBullet = {
                        when (val target = activeTarget) {
                            NoteActiveTarget.MainBody -> {
                                val next = if (content.isEmpty() || content.endsWith("\n")) "$content• " else "$content\n• "
                                recordTextUndo("body", content, next)
                                content = next
                            }
                            is NoteActiveTarget.PhotoCaption -> {
                                val cur = imageCaptions[target.path].orEmpty()
                                val next = if (cur.isEmpty() || cur.endsWith("\n")) "$cur• " else "$cur\n• "
                                recordTextUndo("photo_${target.path}", cur, next)
                                imageCaptions[target.path] = next
                            }
                            is NoteActiveTarget.VoiceCaption -> {
                                val pos = audioClips.indexOfFirst { it.id == target.clipId }
                                if (pos >= 0) {
                                    val cur = audioClips[pos].caption
                                    val next = if (cur.isEmpty() || cur.endsWith("\n")) "$cur• " else "$cur\n• "
                                    recordTextUndo("voice_${target.clipId}", cur, next)
                                    audioClips[pos] = audioClips[pos].copy(caption = next)
                                }
                            }
                        }
                    },
                    onInsertNumbered = {
                        fun nextNumFor(s: String) = s.lines().count { it.trimStart().matches(Regex("^\\d+\\..*")) } + 1
                        when (val target = activeTarget) {
                            NoteActiveTarget.MainBody -> {
                                val nextNum = nextNumFor(content)
                                val next = if (content.isEmpty() || content.endsWith("\n")) "$content$nextNum. " else "$content\n$nextNum. "
                                recordTextUndo("body", content, next)
                                content = next
                            }
                            is NoteActiveTarget.PhotoCaption -> {
                                val cur = imageCaptions[target.path].orEmpty()
                                val nextNum = nextNumFor(cur)
                                val next = if (cur.isEmpty() || cur.endsWith("\n")) "$cur$nextNum. " else "$cur\n$nextNum. "
                                recordTextUndo("photo_${target.path}", cur, next)
                                imageCaptions[target.path] = next
                            }
                            is NoteActiveTarget.VoiceCaption -> {
                                val pos = audioClips.indexOfFirst { it.id == target.clipId }
                                if (pos >= 0) {
                                    val cur = audioClips[pos].caption
                                    val nextNum = nextNumFor(cur)
                                    val next = if (cur.isEmpty() || cur.endsWith("\n")) "$cur$nextNum. " else "$cur\n$nextNum. "
                                    recordTextUndo("voice_${target.clipId}", cur, next)
                                    audioClips[pos] = audioClips[pos].copy(caption = next)
                                }
                            }
                        }
                    },
                    onInsertTimestamp = {
                        val stamp = noteDayTimeFmtTl.get()!!.format(Date())
                        when (val target = activeTarget) {
                            NoteActiveTarget.MainBody -> {
                                val next = if (content.isEmpty() || content.endsWith("\n") || content.endsWith(" ")) "$content$stamp " else "$content\n$stamp "
                                recordTextUndo("body", content, next)
                                content = next
                            }
                            is NoteActiveTarget.PhotoCaption -> {
                                val cur = imageCaptions[target.path].orEmpty()
                                val next = if (cur.isEmpty() || cur.endsWith("\n") || cur.endsWith(" ")) "$cur$stamp " else "$cur\n$stamp "
                                recordTextUndo("photo_${target.path}", cur, next)
                                imageCaptions[target.path] = next
                            }
                            is NoteActiveTarget.VoiceCaption -> {
                                val pos = audioClips.indexOfFirst { it.id == target.clipId }
                                if (pos >= 0) {
                                    val cur = audioClips[pos].caption
                                    val next = if (cur.isEmpty() || cur.endsWith("\n") || cur.endsWith(" ")) "$cur$stamp " else "$cur\n$stamp "
                                    recordTextUndo("voice_${target.clipId}", cur, next)
                                    audioClips[pos] = audioClips[pos].copy(caption = next)
                                }
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        val activeWindowPath = activePhotoWindowPath
        val activeWindowSize = if (activeWindowPath != null) {
            normalizeNotePhotoSize(imageSizes[activeWindowPath] ?: photoSize)
        } else {
            photoSize
        }
        NotePhotoFloatingWindow(
            isOpen = activeWindowPath != null && imagePaths.contains(activeWindowPath),
            imagePaths = imagePaths,
            activeImagePath = activeWindowPath,
            currentCaption = activeWindowPath?.let { imageCaptions[it].orEmpty() }.orEmpty(),
            selectedSize = activeWindowSize,
            accentColor = accentUiColor,
            isDarkMode = isDarkMode,
            sourceRectProvider = { path -> photoBoundsMap[path] },
            onActiveHeroPathChanged = { heroPath -> hiddenThumbPhotoPath = heroPath },
            onDismiss = { activePhotoWindowPath = null },
            onSelectPath = { nextPath -> activePhotoWindowPath = nextPath },
            onSelectSize = { newSz ->
                val target = activePhotoWindowPath
                if (target != null) {
                    imageSizes[target] = newSz
                }
            },
            onDeletePhoto = { targetPath ->
                val removedIdx = imagePaths.indexOf(targetPath)
                pushStructuralUndo("Photo removed")
                imagePaths.remove(targetPath)
                imageCaptions.remove(targetPath)
                imageSizes.remove(targetPath)
                photoBoundsMap.remove(targetPath)
                activePhotoWindowPath = when {
                    imagePaths.isEmpty() -> null
                    removedIdx >= 0 -> imagePaths[removedIdx.coerceAtMost(imagePaths.lastIndex)]
                    else -> imagePaths.firstOrNull()
                }
            }
        )
    }

    NoteDrawingDialog(
        isOpen = showDrawingPad,
        accentColor = accentUiColor,
        isDarkMode = isDarkMode,
        onDismiss = { showDrawingPad = false },
        onSaveSketch = { path ->
            imagePaths.add(path)
            showDrawingPad = false
        }
    )

    if (showDeleteConfirm && existingNote != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = dialogContainer,
            title = {
                Text(
                    text = "Delete Note?",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Text(
                    text = "This note will be permanently deleted from your device and cloud backup.",
                    color = textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingNote.id)
                        onClose()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = deleteIconTint)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    if (showCustomEditorCatDialog) {
        AlertDialog(
            onDismissRequest = { showCustomEditorCatDialog = false },
            containerColor = dialogContainer,
            title = {
                Text(
                    text = "Custom Category",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = customEditorCatInput,
                    onValueChange = { if (it.length <= 24) customEditorCatInput = it },
                    singleLine = true,
                    placeholder = { Text("Write custom name...", color = textSecondary.copy(alpha = 0.7f)) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedBorderColor = coralUiColor,
                        unfocusedBorderColor = subtleDivider,
                        cursorColor = emeraldUiColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                val trimmed = customEditorCatInput.trim().take(24).trim()
                TextButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        category = trimmed
                        onAddCustomCategory(trimmed)
                        showCustomEditorCatDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = emeraldUiColor)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomEditorCatDialog = false }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }
}

@Composable
private fun NoteChecklistItemRow(
    item: NoteChecklistItem,
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDarkMode: Boolean = true,
    onToggleChecked: () -> Unit,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(NoteEditorChecklistRowShape)
            .background(if (isDarkMode) NoteEditorChecklistBgColor else Color(0xFFF8FAFC))
            .border(
                width = 0.8.dp,
                color = if (isDarkMode) NoteEditorChecklistBorderColor else Color(0xFFE2E8F0),
                shape = NoteEditorChecklistRowShape
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoteIconTooltip(
            label = if (item.checked) "Mark Unchecked" else "Mark Done",
            isDarkMode = isDarkMode
        ) {
            IconButton(
                onClick = onToggleChecked
            ) {
                Icon(
                    imageVector = if (item.checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = if (item.checked) "Mark unchecked" else "Mark checked",
                    tint = if (item.checked) accentColor else textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (item.text.isEmpty()) {
                Text(
                    text = "Checklist item...",
                    fontSize = 14.5.sp,
                    color = textSecondary.copy(alpha = 0.5f)
                )
            }
            BasicTextField(
                value = item.text,
                onValueChange = onTextChange,
                textStyle = TextStyle(
                    fontSize = 14.5.sp,
                    color = if (item.checked) textSecondary else textPrimary,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                ),
                cursorBrush = SolidColor(accentColor),
                modifier = Modifier.fillMaxWidth()
            )
        }

        NoteIconTooltip(label = "Remove Item", isDarkMode = isDarkMode) {
            IconButton(
                onClick = onRemove
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove checklist item",
                    tint = textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
internal fun NotePhotoSizePill(
    selectedSize: String,
    accentColor: Color,
    textSecondary: Color,
    photoIndex: Int,
    onSelectSize: (String) -> Unit,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = true
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDarkMode) Color(0xCC06090F) else Color(0xF2FFFFFF))
            .border(
                width = 0.8.dp,
                color = if (isDarkMode) Color.White.copy(alpha = 0.28f) else Color(0xFFCBD5E1),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "SM" to "Small",
            "MD" to "Med",
            "LG" to "Large"
        ).forEach { (sizeKey, sizeLabel) ->
            val selected = selectedSize == sizeKey
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) accentColor.copy(alpha = if (isDarkMode) 0.34f else 0.18f) else Color.Transparent
                    )
                    .border(
                        width = if (selected) 0.9.dp else 0.dp,
                        color = if (selected) accentColor.copy(alpha = 0.85f) else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectSize(sizeKey) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("note_editor_photo_${photoIndex}_size_$sizeKey"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = sizeLabel,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) {
                        if (isDarkMode) Color.White else accentColor
                    } else {
                        textSecondary
                    }
                )
            }
        }
    }
}

@Composable
private fun EditorStripOptionPill(
    label: String,
    active: Boolean,
    isDarkMode: Boolean,
    activeColor: Color,
    textPrimary: Color,
    leadingContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    showCheckWhenActive: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        active -> activeColor.copy(alpha = if (isDarkMode) 0.24f else 0.14f)
        isDarkMode -> Color.White.copy(alpha = 0.08f)
        else -> Color(0xFFF1F5F9)
    }
    val borderCol = when {
        active -> activeColor.copy(alpha = if (isDarkMode) 0.85f else 0.72f)
        isDarkMode -> Color.White.copy(alpha = 0.16f)
        else -> Color(0xFFCBD5E1)
    }
    val labelCol = if (active) activeColor else textPrimary
    val pillShape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(pillShape)
            .background(bg)
            .border(
                width = if (active) 1.2.dp else 0.8.dp,
                color = borderCol,
                shape = pillShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leadingContent()
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = labelCol,
            maxLines = 1
        )
        if (active && showCheckWhenActive) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Active",
                tint = activeColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

