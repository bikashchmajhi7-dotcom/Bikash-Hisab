package com.example.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.example.data.preferences.NotesStore
import com.example.data.preferences.UserNote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val NotesIconRedBand = Color(0xFFFF1744)
private val NotesIconOrangeBand = Color(0xFFFF8F00)
private val NotesIconYellowBand = Color(0xFFFFDE3B)
private val NotesIconFoldFlap = Color(0xFFFFF59D)

private val NotesMenuShape18 = RoundedCornerShape(18.dp)
private val NotesFilterChipShape14 = RoundedCornerShape(14.dp)

private enum class NoteSortMode(val label: String) {
    RECENT("Recently edited"),
    OLDEST("Oldest first"),
    TITLE("Title A – Z")
}

@Immutable
private data class NoteCategoryTab(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val lightAccent: Color = accent
)

@Immutable
private data class NoteCardUi(
    val note: UserNote,
    val palette: NeonCardPalette,
    val categoryIcon: ImageVector,
    val formattedTimestamp: String,
    val previewText: String,
    val visibleChecklist: List<com.example.data.preferences.NoteChecklistItem>,
    val extraChecklistCount: Int,
    val rupeeSum: com.example.data.preferences.NoteRupeeSumResult
)

/**
 * Circular Notes badge icon matching the uploaded Notes launcher icon:
 * crisp white circle with a red, orange, and yellow sticky-note pad featuring
 * a curled bottom-right corner fold.
 */
@Composable
fun NotesBadgeIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer()
                .clip(CircleShape)
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height

                    val padLeft = w * 0.21f
                    val padRight = w * 0.79f
                    val padTop = h * 0.19f
                    val padBottom = h * 0.81f
                    val padW = padRight - padLeft
                    val padH = padBottom - padTop
                    val corner = padW * 0.12f

                    val band1Bottom = padTop + padH * 0.335f
                    val band2Bottom = padTop + padH * 0.665f
                    val foldW = padW * 0.34f
                    val foldLeft = padRight - foldW

                    val noteClipPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(padLeft, padTop, padRight, padBottom),
                                topLeft = CornerRadius(corner, corner),
                                topRight = CornerRadius(corner, corner),
                                bottomLeft = CornerRadius(corner, corner),
                                bottomRight = CornerRadius(0f, 0f)
                            )
                        )
                    }
                    val cutCornerMask = Path().apply {
                        moveTo(padLeft, padTop)
                        lineTo(padRight, padTop)
                        lineTo(padRight, band2Bottom)
                        lineTo(foldLeft, padBottom)
                        lineTo(padLeft, padBottom)
                        close()
                    }
                    val combinedNotePath = Path().apply {
                        op(noteClipPath, cutCornerMask, androidx.compose.ui.graphics.PathOperation.Intersect)
                    }
                    val foldRadius = foldW * 0.28f
                    val flapPath = Path().apply {
                        moveTo(foldLeft, padBottom)
                        lineTo(foldLeft, band2Bottom + foldRadius)
                        quadraticTo(
                            foldLeft,
                            band2Bottom,
                            foldLeft + foldRadius,
                            band2Bottom
                        )
                        lineTo(padRight, band2Bottom)
                        close()
                    }
                    val bgRadius = minOf(w, h) / 2f
                    val band1TopLeft = Offset(padLeft, padTop)
                    val band1Size = Size(padW, band1Bottom - padTop)
                    val band2TopLeft = Offset(padLeft, band1Bottom)
                    val band2Size = Size(padW, band2Bottom - band1Bottom)
                    val band3TopLeft = Offset(padLeft, band2Bottom)
                    val band3Size = Size(padW, padBottom - band2Bottom)

                    onDrawBehind {
                        drawCircle(color = Color.White, radius = bgRadius)
                        clipPath(combinedNotePath) {
                            drawRect(color = NotesIconRedBand, topLeft = band1TopLeft, size = band1Size)
                            drawRect(color = NotesIconOrangeBand, topLeft = band2TopLeft, size = band2Size)
                            drawRect(color = NotesIconYellowBand, topLeft = band3TopLeft, size = band3Size)
                        }
                        drawPath(path = flapPath, color = NotesIconFoldFlap)
                    }
                }
        )
    }
}

@Composable
fun NotesScreen(
    notes: List<UserNote>,
    isDarkMode: Boolean = true,
    isCloudAutoBackupEnabled: Boolean = false,
    isAutoBackingUp: Boolean = false,
    onBack: () -> Unit,
    onSaveNote: (UserNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDuplicateNote: (UserNote) -> Unit,
    onToggleChecklistItem: (noteId: String, itemId: String) -> Unit,
    onNotesCustomCategoriesChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    @OptIn(ExperimentalFoundationApi::class)
    val notesListState = rememberLazyListState(
        prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    )
    val categoryRowState = rememberLazyListState()

    val notesStore = remember(context) { NotesStore(context) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedColorFilter by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(NoteSortMode.RECENT) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var isGridView by remember { mutableStateOf(true) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var isEditorHostVisible by remember { mutableStateOf(false) }
    if (isEditorOpen && !isEditorHostVisible) {
        isEditorHostVisible = true
    }
    var editingNote by remember { mutableStateOf<UserNote?>(null) }
    var startEditorAsChecklist by remember { mutableStateOf(false) }
    var editorOriginNoteId by remember { mutableStateOf<String?>(null) }
    var editorFallbackOriginRect by remember { mutableStateOf<Rect?>(null) }
    var rootPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val noteCardBoundsMap = remember { HashMap<String, Rect>() }
    var checklistFabBounds by remember { mutableStateOf<Rect?>(null) }
    var newNoteFabBounds by remember { mutableStateOf<Rect?>(null) }
    val editorHeroProgress = remember { Animatable(0f) }
    val heroProgressProvider = remember { { editorHeroProgress.value } }
    val isEditorHostVisibleProvider = remember { { isEditorHostVisible } }
    val activeHeroNoteIdProvider = remember { { editorOriginNoteId } }
    val onCardBoundsChanged = remember {
        { id: String, rect: Rect ->
            if (noteCardBoundsMap[id] != rect) {
                noteCardBoundsMap[id] = rect
            }
        }
    }
    val onCardBoundsRemoved = remember {
        { id: String ->
            noteCardBoundsMap.remove(id)
            Unit
        }
    }
    var pendingDeleteNote by remember { mutableStateOf<UserNote?>(null) }
    var savedCustomCategories by remember { mutableStateOf(notesStore.loadCustomCategories()) }
    var showCustomCategoryDialog by remember { mutableStateOf(false) }
    var customCategoryInput by remember { mutableStateOf("") }
    var editingCustomCategoryName by remember { mutableStateOf<String?>(null) }

    // Static neon glow weights avoid 120Hz Choreographer shader redraws when idle,
    // locking scrolling, typing, and chip taps to zero background jitter.
    val breathAlphaProvider = remember { { 0.94f } }
    val staticCardAlphaProvider = remember { { 0.92f } }

    // Real voice search using Android's Speech Recognizer intent
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
                isSearchActive = true
            }
        }
    }

    BackHandler(enabled = !isEditorOpen && isSearchActive) {
        searchQuery = ""
        isSearchActive = false
        keyboardController?.hide()
    }

    BackHandler(enabled = !isEditorOpen && !isSearchActive) {
        onBack()
    }

    val mergedCustomCategories = remember(savedCustomCategories, notes) {
        val seen = HashSet<String>()
        val result = ArrayList<String>()
        savedCustomCategories.forEach { cat ->
            NotesStore.cleanCategoryName(cat)?.let { clean ->
                if (seen.add(clean.lowercase())) result.add(clean)
            }
        }
        notes.forEach { note ->
            NotesStore.cleanCategoryName(note.category)?.let { clean ->
                if (seen.add(clean.lowercase())) result.add(clean)
            }
        }
        result
    }

    val customTabAccents = remember {
        listOf(NeonCoral, NeonCyan, NeonLime, NeonPurple, NeonGold, NeonEmerald)
    }
    val customTabLightAccents = remember {
        listOf(NeonCoralLightText, Color(0xFF0E7490), Color(0xFF3F6212), Color(0xFF7E22CE), NeonGoldLightText, NeonEmeraldLightText)
    }

    val categoryTabs = remember(mergedCustomCategories) {
        buildList {
            add(NoteCategoryTab("All", "All", Icons.Default.GridView, NeonGold, NeonGoldLightText))
            add(NoteCategoryTab("Pinned", "Pinned", Icons.Default.PushPin, Color(0xFFE2E8F0), Color(0xFF334155)))
            add(NoteCategoryTab("Checklist", "Checklist", Icons.Outlined.CheckCircle, NeonEmerald, NeonEmeraldLightText))
            add(NoteCategoryTab("Custom", "Custom", Icons.Default.Edit, NeonCoral, NeonCoralLightText))
            mergedCustomCategories.forEachIndexed { idx, customName ->
                add(
                    NoteCategoryTab(
                        key = customName,
                        label = customName,
                        icon = Icons.AutoMirrored.Filled.Label,
                        accent = customTabAccents[idx % customTabAccents.size],
                        lightAccent = customTabLightAccents[idx % customTabLightAccents.size]
                    )
                )
            }
            add(NoteCategoryTab("Personal", "Personal", Icons.Default.Person, NeonBlue, Color(0xFF0369A1)))
            add(NoteCategoryTab("Work", "Work", Icons.Default.Work, NeonPurple, Color(0xFF7E22CE)))
            add(NoteCategoryTab("Finance", "Finance", Icons.Default.AttachMoney, NeonGold, NeonGoldLightText))
            add(NoteCategoryTab("Ideas", "Ideas", Icons.Default.Lightbulb, NeonCyan, Color(0xFF0E7490)))
            add(NoteCategoryTab("Shopping", "Shopping", Icons.Default.ShoppingCart, NeonLime, Color(0xFF3F6212)))
        }
    }

    val useSyncNotes = notes.size <= 40
    val syncNoteModels = remember(
        if (useSyncNotes) notes else null,
        if (useSyncNotes) searchQuery else "",
        if (useSyncNotes) selectedFilter else "",
        if (useSyncNotes) selectedColorFilter else null,
        if (useSyncNotes) sortMode else NoteSortMode.RECENT,
        if (useSyncNotes) isGridView else true
    ) {
        if (useSyncNotes) {
            computeNoteCardModels(notes, searchQuery, selectedFilter, selectedColorFilter, sortMode, isGridView)
        } else {
            null
        }
    }
    var asyncNoteModels by remember { mutableStateOf<Pair<List<NoteCardUi>, List<List<NoteCardUi>>>?>(null) }
    LaunchedEffect(notes, searchQuery, selectedFilter, selectedColorFilter, sortMode, isGridView) {
        if (notes.size > 40) {
            asyncNoteModels = withContext(Dispatchers.Default) {
                computeNoteCardModels(notes, searchQuery, selectedFilter, selectedColorFilter, sortMode, isGridView)
            }
        }
    }
    val (noteCardModels, gridRows) = syncNoteModels
        ?: asyncNoteModels
        ?: (emptyList<NoteCardUi>() to emptyList())
    val filteredNotesEmpty = noteCardModels.isEmpty()

    val handleOpenNote = remember {
        { note: UserNote ->
            editorOriginNoteId = note.id
            editorFallbackOriginRect = noteCardBoundsMap[note.id]
            editingNote = note
            startEditorAsChecklist = note.isChecklist
            isEditorHostVisible = true
            isEditorOpen = true
        }
    }
    val handleChangeNoteColor = remember(onSaveNote) {
        { note: UserNote, newKey: String ->
            if (!note.colorKey.equals(newKey, ignoreCase = true)) {
                onSaveNote(note.copy(colorKey = newKey))
            }
        }
    }
    val handleCopyNote = remember(context) {
        { note: UserNote ->
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Note", buildNoteShareText(note)))
            Toast.makeText(context, "Note copied", Toast.LENGTH_SHORT).show()
        }
    }
    val handleRequestDelete = remember { { note: UserNote -> pendingDeleteNote = note } }

    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFFC2CEDB) else Color(0xFF475569)
    val iconMuted = if (isDarkMode) Color(0xFF64748B) else Color(0xFF64748B)
    val menuBg = if (isDarkMode) Color(0xFF0E131B) else Color.White
    val subtleDivider = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
    val emeraldUi = if (isDarkMode) NeonEmerald else NeonEmeraldLightText
    val goldUi = if (isDarkMode) NeonGold else NeonGoldLightText
    val coralUi = if (isDarkMode) NeonCoral else NeonCoralLightText
    val deleteTint = if (isDarkMode) Color(0xFFFF4D6D) else Color(0xFFE11D48)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                val s = coords.size
                if (p != rootPosInWindow) rootPosInWindow = p
                if (s != rootSize) rootSize = s
            }
            .pointerInput(Unit) {}
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = editorHeroProgress.value.coerceIn(0f, 1f)
                    if (p > 0.001f) {
                        val fadeT = (p / 0.88f).coerceIn(0f, 1f)
                        alpha = 1f - fadeT * 0.92f
                        val bgScale = lerp(1f, 0.935f, p)
                        scaleX = bgScale
                        scaleY = bgScale
                    }
                }
        ) {
            NotesNeonBackdrop(breathAlphaProvider = breathAlphaProvider, isDarkMode = isDarkMode) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 1. Liquid Glass Header Panel with Integrated Expandable Search Bar (matches Editor Header size)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .neonHeaderGlass(
                            breathAlphaProvider = breathAlphaProvider,
                            isDarkMode = isDarkMode,
                            cornerRadius = 26.dp
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    AnimatedContent(
                        targetState = isSearchActive,
                        transitionSpec = {
                            if (targetState) {
                                (fadeIn(tween(220, easing = AppSilkEase)) +
                                    slideInHorizontally(tween(240, easing = AppSilkEase)) { it / 6 })
                                    .togetherWith(
                                        fadeOut(tween(150, easing = AppExitEase)) +
                                            slideOutHorizontally(tween(180, easing = AppExitEase)) { -it / 10 }
                                    )
                            } else {
                                (fadeIn(tween(220, easing = AppSilkEase)) +
                                    slideInHorizontally(tween(240, easing = AppSilkEase)) { -it / 8 })
                                    .togetherWith(
                                        fadeOut(tween(150, easing = AppExitEase)) +
                                            slideOutHorizontally(tween(180, easing = AppExitEase)) { it / 6 }
                                    )
                            }.using(SizeTransform(clip = false))
                        },
                        label = "notes_header_search_transition"
                    ) { searchExpanded ->
                        if (!searchExpanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoteIconTooltip(label = "Back", isDarkMode = isDarkMode) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier.testTag("notes_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = textPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                Text(
                                    text = "My Notes",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    letterSpacing = (-0.2).sp,
                                    modifier = Modifier.weight(1f)
                                )

                                // Search button inside My Notes header — tap to open search bar smoothly
                                val hasActiveFilter = selectedColorFilter != null || sortMode != NoteSortMode.RECENT
                                NoteIconTooltip(label = "Search", isDarkMode = isDarkMode) {
                                    IconButton(
                                        onClick = { isSearchActive = true },
                                        modifier = Modifier.testTag("notes_search_open_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = "Search notes & checklists",
                                                tint = textPrimary,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            if (hasActiveFilter) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .background(goldUi, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Glowing Emerald Cloud Sync Status Indicator
                                NoteIconTooltip(
                                    label = if (isCloudAutoBackupEnabled) "Cloud Auto-Backup" else "Local Storage",
                                    isDarkMode = isDarkMode
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .drawWithCache {
                                                val glowRadius = (size.minDimension * 0.65f).coerceAtLeast(1f)
                                                val glowBrush = Brush.radialGradient(
                                                    colors = listOf(
                                                        NeonEmerald.copy(alpha = if (isDarkMode) 0.28f else 0.16f),
                                                        Color.Transparent
                                                    )
                                                )
                                                onDrawBehind {
                                                    if (isCloudAutoBackupEnabled) {
                                                        drawCircle(
                                                            brush = glowBrush,
                                                            radius = glowRadius,
                                                            alpha = breathAlphaProvider().coerceIn(0f, 1f)
                                                        )
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCloudAutoBackupEnabled && isAutoBackingUp) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = emeraldUi
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (isCloudAutoBackupEnabled) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                                                contentDescription = if (isCloudAutoBackupEnabled) "Cloud Auto-Backup Active" else "Local Storage",
                                                tint = if (isCloudAutoBackupEnabled) emeraldUi else iconMuted,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(subtleDivider)
                                )

                                NoteIconTooltip(
                                    label = if (isGridView) "List View" else "Grid View",
                                    isDarkMode = isDarkMode
                                ) {
                                    IconButton(
                                        onClick = { isGridView = !isGridView },
                                        modifier = Modifier.testTag("notes_layout_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isGridView) Icons.Default.Menu else Icons.Default.GridView,
                                            contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                                            tint = textPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            LaunchedEffect(Unit) {
                                runCatching {
                                    searchFocusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NoteIconTooltip(label = "Close Search", isDarkMode = isDarkMode) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            isSearchActive = false
                                            keyboardController?.hide()
                                        },
                                        modifier = Modifier.testTag("notes_search_close_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Close search",
                                            tint = textPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = emeraldUi,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))

                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search notes & checklists...",
                                            fontSize = 14.5.sp,
                                            color = if (isDarkMode) Color(0xFF8C9AA8) else Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 14.5.sp,
                                            color = textPrimary,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        cursorBrush = SolidColor(emeraldUi),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = { keyboardController?.hide() }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester)
                                            .testTag("notes_search_input")
                                    )
                                }

                                if (searchQuery.isNotEmpty()) {
                                    NoteIconTooltip(label = "Clear", isDarkMode = isDarkMode) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.testTag("notes_search_clear_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear search",
                                                tint = textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(subtleDivider)
                                )

                                NoteIconTooltip(label = "Voice Search", isDarkMode = isDarkMode) {
                                    IconButton(
                                        onClick = {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(
                                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                                )
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search notes...")
                                            }
                                            try {
                                                voiceSearchLauncher.launch(intent)
                                            } catch (_: ActivityNotFoundException) {
                                                Toast.makeText(
                                                    context,
                                                    "Voice search not available on this device",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        modifier = Modifier.testTag("notes_voice_search_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Voice search",
                                            tint = textPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Box {
                                    val hasActiveFilter = selectedColorFilter != null || sortMode != NoteSortMode.RECENT
                                    NoteIconTooltip(label = "Filter & Sort", isDarkMode = isDarkMode) {
                                        IconButton(
                                            onClick = { filterMenuExpanded = true },
                                            modifier = Modifier.testTag("notes_filter_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = "Sort and filter notes",
                                                tint = if (hasActiveFilter) goldUi else textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (filterMenuExpanded) {
                                        DropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { filterMenuExpanded = false },
                                            containerColor = menuBg,
                                            shape = NotesMenuShape18
                                        ) {
                                            NoteSortMode.entries.forEach { mode ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = mode.label,
                                                            color = if (sortMode == mode) emeraldUi else textPrimary,
                                                            fontWeight = if (sortMode == mode) FontWeight.Bold else FontWeight.Normal,
                                                            fontSize = 13.5.sp
                                                        )
                                                    },
                                                    trailingIcon = if (sortMode == mode) {
                                                        {
                                                            Icon(
                                                                Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = emeraldUi,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    } else null,
                                                    onClick = {
                                                        sortMode = mode
                                                        filterMenuExpanded = false
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = subtleDivider.copy(alpha = 0.55f))
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "All Colors",
                                                        color = if (selectedColorFilter == null) goldUi else textSecondary,
                                                        fontWeight = if (selectedColorFilter == null) FontWeight.Bold else FontWeight.Normal,
                                                        fontSize = 13.sp
                                                    )
                                                },
                                                onClick = {
                                                    selectedColorFilter = null
                                                    filterMenuExpanded = false
                                                }
                                            )
                                            NotesNeonPalettes.take(5).forEach { pal ->
                                                val palUi = if (isDarkMode) pal.primary else pal.lightAccent
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(11.dp)
                                                                    .background(pal.primary, CircleShape)
                                                            )
                                                            Text(
                                                                text = pal.label,
                                                                color = if (selectedColorFilter == pal.key) palUi else textPrimary,
                                                                fontWeight = if (selectedColorFilter == pal.key) FontWeight.Bold else FontWeight.Normal,
                                                                fontSize = 13.sp
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedColorFilter = if (selectedColorFilter == pal.key) null else pal.key
                                                        filterMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 3. Category Pills Strip (All, Pinned, Checklist, Custom, [user custom options], Personal, Work...)
                val onSelectCategoryTab = remember {
                    { key: String ->
                        if (key == "Custom") {
                            editingCustomCategoryName = null
                            customCategoryInput = ""
                            showCustomCategoryDialog = true
                        } else {
                            selectedFilter = key
                        }
                    }
                }
                LazyRow(
                    state = categoryRowState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(
                        items = categoryTabs,
                        key = { it.key },
                        contentType = { "note_cat_chip" }
                    ) { tab ->
                        NoteCategoryChip(
                            tab = tab,
                            active = tab.key == selectedFilter,
                            breathAlphaProvider = breathAlphaProvider,
                            isDarkMode = isDarkMode,
                            onSelect = onSelectCategoryTab
                        )
                    }
                }

                // Active color filter indicator chip if filtered by color
                if (selectedColorFilter != null) {
                    val activePal = NotesNeonPalettes.firstOrNull { it.key == selectedColorFilter }
                    if (activePal != null) {
                        val activeChipText = if (isDarkMode) Color.White else activePal.lightAccent
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .background(
                                    activePal.primary.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                                    NotesFilterChipShape14
                                )
                                .border(1.dp, activePal.primary.copy(alpha = 0.65f), NotesFilterChipShape14)
                                .clickable { selectedColorFilter = null }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(activePal.primary, CircleShape)
                            )
                            Text(
                                text = "Color: ${activePal.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = activeChipText
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear color filter",
                                tint = activeChipText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Two-Column Neon Glass Notes Grid (or List view)
                if (filteredNotesEmpty) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .neonNoteCardGlass(
                                    palette = NotesNeonPalettes[0],
                                    breathAlphaProvider = breathAlphaProvider,
                                    isDarkMode = isDarkMode,
                                    cornerRadius = 26.dp
                                )
                                .padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            NotesBadgeIcon(size = 56.dp)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (notes.isEmpty()) "No Notes Yet" else "No Matching Notes",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (notes.isEmpty()) {
                                    "Create notes, checklists, or financial reminders — synced automatically to the cloud."
                                } else {
                                    "Try clearing your search or switching back to All."
                                },
                                fontSize = 13.sp,
                                color = textSecondary,
                                lineHeight = 19.sp
                            )
                            if (notes.isEmpty()) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Box(
                                    modifier = Modifier
                                        .neonGoldEmeraldButton(
                                            breathAlphaProvider = breathAlphaProvider,
                                            cornerRadius = 22.dp
                                        )
                                        .clickable {
                                            editingNote = null
                                            startEditorAsChecklist = false
                                            isEditorOpen = true
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("notes_create_first_btn")
                                ) {
                                    Text(
                                        text = "Create First Note",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = notesListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 112.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isGridView) {
                            items(
                                count = gridRows.size,
                                key = { idx ->
                                    val row = gridRows[idx]
                                    "grid_row_${row[0].note.id}_${row.getOrNull(1)?.note?.id ?: "single"}"
                                },
                                contentType = { "note_grid_row" }
                            ) { rowIndex ->
                                val rowPair = gridRows[rowIndex]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowPair.forEach { cardUi ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            NeonNoteCard(
                                                cardUi = cardUi,
                                                breathAlphaProvider = staticCardAlphaProvider,
                                                isCompactGrid = true,
                                                isDarkMode = isDarkMode,
                                                activeHeroNoteIdProvider = activeHeroNoteIdProvider,
                                                isEditorHostVisibleProvider = isEditorHostVisibleProvider,
                                                heroProgressProvider = heroProgressProvider,
                                                onBoundsChanged = onCardBoundsChanged,
                                                onBoundsRemoved = onCardBoundsRemoved,
                                                onOpen = handleOpenNote,
                                                onTogglePin = onTogglePin,
                                                onChangeColor = handleChangeNoteColor,
                                                onDuplicate = onDuplicateNote,
                                                onCopy = handleCopyNote,
                                                onRequestDelete = handleRequestDelete,
                                                onToggleChecklistItem = onToggleChecklistItem
                                            )
                                        }
                                    }
                                    if (rowPair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(
                                count = noteCardModels.size,
                                key = { "list_${noteCardModels[it].note.id}" },
                                contentType = { "note_list_item" }
                            ) { idx ->
                                NeonNoteCard(
                                    cardUi = noteCardModels[idx],
                                    breathAlphaProvider = staticCardAlphaProvider,
                                    isCompactGrid = false,
                                    isDarkMode = isDarkMode,
                                    activeHeroNoteIdProvider = activeHeroNoteIdProvider,
                                    isEditorHostVisibleProvider = isEditorHostVisibleProvider,
                                    heroProgressProvider = heroProgressProvider,
                                    onBoundsChanged = onCardBoundsChanged,
                                    onBoundsRemoved = onCardBoundsRemoved,
                                    onOpen = handleOpenNote,
                                    onTogglePin = onTogglePin,
                                    onChangeColor = handleChangeNoteColor,
                                    onDuplicate = onDuplicateNote,
                                    onCopy = handleCopyNote,
                                    onRequestDelete = handleRequestDelete,
                                    onToggleChecklistItem = onToggleChecklistItem
                                )
                            }
                        }
                    }
                }
            }

            // 5. Floating Bottom Actions: Glass Checklist Button + Glowing Gold-to-Emerald New Note Button
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val checklistInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .onGloballyPositioned { coords ->
                            checklistFabBounds = Rect(coords.positionInWindow(), coords.size.toSize())
                        }
                        .neonPressScale(checklistInteraction)
                        .neonChecklistButton(
                            breathAlphaProvider = breathAlphaProvider,
                            isDarkMode = isDarkMode,
                            cornerRadius = 28.dp
                        )
                        .clickable(
                            interactionSource = checklistInteraction,
                            indication = null
                        ) {
                            editorOriginNoteId = null
                            editorFallbackOriginRect = checklistFabBounds
                            editingNote = null
                            startEditorAsChecklist = true
                            isEditorHostVisible = true
                            isEditorOpen = true
                        }
                        .testTag("notes_add_checklist_fab"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Checklist,
                        contentDescription = "New Checklist",
                        tint = if (isDarkMode) Color.White else NeonEmeraldLightText,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Checklist",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                }

                val newNoteInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .weight(1.12f)
                        .height(54.dp)
                        .onGloballyPositioned { coords ->
                            newNoteFabBounds = Rect(coords.positionInWindow(), coords.size.toSize())
                        }
                        .neonPressScale(newNoteInteraction)
                        .neonGoldEmeraldButton(breathAlphaProvider = breathAlphaProvider, cornerRadius = 28.dp)
                        .clickable(
                            interactionSource = newNoteInteraction,
                            indication = null
                        ) {
                            editorOriginNoteId = null
                            editorFallbackOriginRect = newNoteFabBounds
                            editingNote = null
                            startEditorAsChecklist = false
                            isEditorHostVisible = true
                            isEditorOpen = true
                        }
                        .testTag("notes_add_fab"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Note",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
        }

        // Green Neon Glow + Glassmorphism Zoom & Light Sweep Transition into Full-Screen Note Editor
        NoteHeroTransitionContainer(
            isOpen = isEditorOpen,
            isHostVisible = isEditorHostVisible,
            heroProgress = editorHeroProgress,
            sourceRectWindowProvider = {
                val liveBounds = editorOriginNoteId?.let { noteCardBoundsMap[it] }
                liveBounds ?: editorFallbackOriginRect
            },
            rootPosInWindow = rootPosInWindow,
            rootSize = rootSize,
            sourceCornerRadius = 26.dp,
            isDarkMode = isDarkMode,
            onAnimationSettledClosed = {
                if (!isEditorOpen) {
                    isEditorHostVisible = false
                    editingNote = null
                    editorOriginNoteId = null
                }
            }
        ) {
            val defaultEditorCategory = if (
                selectedFilter !in setOf("All", "Pinned", "Checklist", "Custom")
            ) selectedFilter else "Personal"
            NoteEditorOverlay(
                existingNote = editingNote,
                startAsChecklist = startEditorAsChecklist,
                initialCategory = defaultEditorCategory,
                customCategories = mergedCustomCategories,
                onAddCustomCategory = { newCat ->
                    val next = notesStore.addCustomCategory(newCat)
                    if (next != savedCustomCategories) {
                        savedCustomCategories = next
                        onNotesCustomCategoriesChanged()
                    }
                },
                isDarkMode = isDarkMode,
                onSave = { saved ->
                    if (editorOriginNoteId == null) {
                        editorOriginNoteId = saved.id
                    }
                    if (NotesStore.cleanCategoryName(saved.category) != null) {
                        val next = notesStore.addCustomCategory(saved.category)
                        if (next != savedCustomCategories) {
                            savedCustomCategories = next
                            onNotesCustomCategoriesChanged()
                        }
                    }
                    onSaveNote(saved)
                },
                onDelete = { id -> onDeleteNote(id) },
                onClose = {
                    isEditorOpen = false
                }
            )
        }
    }

    if (showCustomCategoryDialog) {
        AlertDialog(
            onDismissRequest = {
                showCustomCategoryDialog = false
                editingCustomCategoryName = null
            },
            containerColor = menuBg,
            title = {
                Text(
                    text = if (editingCustomCategoryName != null) "Edit Custom Option" else "Custom Option",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (editingCustomCategoryName != null) {
                            "Update custom label for \"$editingCustomCategoryName\""
                        } else {
                            "Write a custom name to add & filter your notes:"
                        },
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                    OutlinedTextField(
                        value = customCategoryInput,
                        onValueChange = { if (it.length <= 24) customCategoryInput = it },
                        singleLine = true,
                        placeholder = { Text("e.g. Dokan, Medical, Travel", color = iconMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedBorderColor = coralUi,
                            unfocusedBorderColor = subtleDivider,
                            cursorColor = emeraldUi
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_custom_category_input")
                    )

                    if (editingCustomCategoryName == null && mergedCustomCategories.isNotEmpty()) {
                        HorizontalDivider(color = subtleDivider.copy(alpha = 0.65f))
                        Text(
                            text = "Saved Custom Options",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            mergedCustomCategories.forEach { catName ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(NotesFilterChipShape14)
                                        .background(if (isDarkMode) Color.White.copy(alpha = 0.05f) else Color(0xFFF8FAFC))
                                        .border(
                                            width = 0.8.dp,
                                            color = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0),
                                            shape = NotesFilterChipShape14
                                        )
                                        .clickable {
                                            selectedFilter = catName
                                            showCustomCategoryDialog = false
                                        }
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = catName,
                                        color = textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NoteIconTooltip(label = "Edit", isDarkMode = isDarkMode) {
                                        IconButton(
                                            onClick = {
                                                editingCustomCategoryName = catName
                                                customCategoryInput = catName
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit $catName",
                                                tint = if (isDarkMode) NeonCyan else Color(0xFF0E7490),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    NoteIconTooltip(label = "Delete", isDarkMode = isDarkMode) {
                                        IconButton(
                                            onClick = {
                                                val next = notesStore.removeCustomCategory(catName)
                                                if (next != savedCustomCategories) {
                                                    savedCustomCategories = next
                                                    onNotesCustomCategoriesChanged()
                                                }
                                                notes.filter { it.category.equals(catName, ignoreCase = true) }
                                                    .forEach { matchedNote ->
                                                        onSaveNote(matchedNote.copy(category = "Personal"))
                                                    }
                                                if (selectedFilter.equals(catName, ignoreCase = true)) {
                                                    selectedFilter = "All"
                                                }
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Remove $catName",
                                                tint = deleteTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val trimmed = customCategoryInput.trim().take(24).trim()
                TextButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        val editingOld = editingCustomCategoryName
                        val cleanCustom = NotesStore.cleanCategoryName(trimmed)
                        if (editingOld != null) {
                            if (cleanCustom != null) {
                                val next = notesStore.renameCustomCategory(editingOld, cleanCustom)
                                if (next != savedCustomCategories) {
                                    savedCustomCategories = next
                                    onNotesCustomCategoriesChanged()
                                }
                                notes.filter { it.category.equals(editingOld, ignoreCase = true) }
                                    .forEach { matchedNote ->
                                        if (matchedNote.category != cleanCustom) {
                                            onSaveNote(matchedNote.copy(category = cleanCustom))
                                        }
                                    }
                                selectedFilter = cleanCustom
                            }
                        } else if (cleanCustom != null) {
                            val next = notesStore.addCustomCategory(cleanCustom)
                            if (next != savedCustomCategories) {
                                savedCustomCategories = next
                                onNotesCustomCategoriesChanged()
                            }
                            selectedFilter = cleanCustom
                        } else {
                            // If user typed a built-in name like Work/Finance, jump straight to it
                            val matchedBuiltIn = listOf("All", "Pinned", "Checklist", "Personal", "Work", "Finance", "Ideas", "Shopping")
                                .firstOrNull { it.equals(trimmed, ignoreCase = true) }
                            if (matchedBuiltIn != null) selectedFilter = matchedBuiltIn
                        }
                        editingCustomCategoryName = null
                        customCategoryInput = ""
                        showCustomCategoryDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = emeraldUi),
                    modifier = Modifier.testTag("notes_custom_category_save_btn")
                ) {
                    Text(if (editingCustomCategoryName != null) "Update" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingCustomCategoryName = null
                        showCustomCategoryDialog = false
                    }
                ) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    pendingDeleteNote?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNote = null },
            containerColor = menuBg,
            title = {
                Text(
                    text = "Delete Note?",
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
            },
            text = {
                val label = toDelete.title.ifBlank { toDelete.content.take(40).ifBlank { "this note" } }
                Text(
                    text = "Delete \"$label\"? This also updates your cloud backup.",
                    color = textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(toDelete.id)
                        pendingDeleteNote = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = deleteTint)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNote = null }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }
}

@Composable
private fun NeonNoteCard(
    cardUi: NoteCardUi,
    breathAlphaProvider: () -> Float,
    isCompactGrid: Boolean,
    isDarkMode: Boolean = true,
    activeHeroNoteIdProvider: () -> String?,
    isEditorHostVisibleProvider: () -> Boolean,
    heroProgressProvider: () -> Float,
    onBoundsChanged: (String, Rect) -> Unit,
    onBoundsRemoved: (String) -> Unit,
    onOpen: (UserNote) -> Unit,
    onTogglePin: (String) -> Unit,
    onChangeColor: (UserNote, String) -> Unit,
    onDuplicate: (UserNote) -> Unit,
    onCopy: (UserNote) -> Unit,
    onRequestDelete: (UserNote) -> Unit,
    onToggleChecklistItem: (noteId: String, itemId: String) -> Unit
) {
    val note = cardUi.note
    val palette = cardUi.palette
    var menuExpanded by remember { mutableStateOf(false) }

    DisposableEffect(note.id) {
        onDispose { onBoundsRemoved(note.id) }
    }

    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textBody = if (isDarkMode) Color(0xFFD5E0EC) else Color(0xFF334155)
    val textMuted = if (isDarkMode) Color(0xFFB4C2D0) else Color(0xFF475569)
    val menuBg = if (isDarkMode) Color(0xFF0E131B) else Color.White
    val iconColor = palette.iconTintFor(isDarkMode)
    val accentColor = if (isDarkMode) palette.primary else palette.lightAccent
    val deleteTint = if (isDarkMode) Color(0xFFFF4D6D) else Color(0xFFE11D48)

    val onCardClick = remember(onOpen, note) { { onOpen(note) } }
    val onPinClick = remember(onTogglePin, note.id) { { onTogglePin(note.id) } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (isCompactGrid) 142.dp else 112.dp)
            .onGloballyPositioned { coords ->
                onBoundsChanged(note.id, Rect(coords.positionInWindow(), coords.size.toSize()))
            }
            .graphicsLayer {
                if (isEditorHostVisibleProvider() && activeHeroNoteIdProvider() == note.id) {
                    if (heroProgressProvider() > 0.005f) {
                        alpha = 0f
                    }
                }
            }
            .neonNoteCardGlass(
                palette = palette,
                breathAlphaProvider = breathAlphaProvider,
                isPinned = note.isPinned,
                isDarkMode = isDarkMode,
                cornerRadius = 26.dp
            )
            .clickable(onClick = onCardClick)
            .padding(horizontal = 13.dp, vertical = 12.dp)
            .testTag("note_card_${note.id}"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Top Row: Colored Category Pill + 3-Dot Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .drawWithCache {
                            val r = minOf(size.width, size.height) * 0.5f
                            val cr = CornerRadius(r, r)
                            val bw = 0.9.dp.toPx()
                            val halfBw = bw * 0.5f
                            val innerCr = CornerRadius((r - halfBw).coerceAtLeast(0f), (r - halfBw).coerceAtLeast(0f))
                            val stroke = Stroke(width = bw)
                            val borderTl = Offset(halfBw, halfBw)
                            val borderSize = Size((size.width - bw).coerceAtLeast(1f), (size.height - bw).coerceAtLeast(1f))
                            val brush = palette.pillBrushFor(isDarkMode)
                            val borderCol = palette.pillBorderFor(isDarkMode)
                            onDrawBehind {
                                drawRoundRect(brush = brush, cornerRadius = cr)
                                drawRoundRect(
                                    color = borderCol,
                                    topLeft = borderTl,
                                    size = borderSize,
                                    cornerRadius = innerCr,
                                    style = stroke
                                )
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = cardUi.categoryIcon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = note.category,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.pillTextColor(isDarkMode),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Note options",
                        tint = textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { menuExpanded = true }
                    )
                    if (menuExpanded) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = menuBg,
                            shape = NotesMenuShape18
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (note.isPinned) "Unpin" else "Pin to top", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin(note.id)
                                }
                            )
                            // Quick neon color picker row inside overflow menu
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NotesNeonPalettes.take(5).forEach { pal ->
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(pal.primary, CircleShape)
                                                    .border(
                                                        width = if (palette.key == pal.key) 2.dp else 0.dp,
                                                        color = if (isDarkMode) Color.White else Color(0xFF0F172A),
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        menuExpanded = false
                                                        onChangeColor(note, pal.key)
                                                    }
                                            )
                                        }
                                    }
                                },
                                onClick = {}
                            )
                            DropdownMenuItem(
                                text = { Text("Copy text", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = null,
                                        tint = textMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onCopy(note)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate(note)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = deleteTint, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = deleteTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRequestDelete(note)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title & Content
            if (note.title.isNotBlank()) {
                Text(
                    text = note.title,
                    fontSize = if (isCompactGrid) 16.5.sp else 17.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 21.sp
                )
            }

            val cardPreviewText = cardUi.previewText
            if (cardPreviewText.isNotEmpty()) {
                if (note.title.isNotBlank()) Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = cardPreviewText,
                    fontSize = if (note.title.isBlank()) 15.5.sp else 13.5.sp,
                    fontWeight = if (note.title.isBlank()) FontWeight.Bold else FontWeight.Medium,
                    color = if (note.title.isBlank()) textPrimary else textBody,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
            }

            if (cardUi.visibleChecklist.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    cardUi.visibleChecklist.forEach { item ->
                        NoteCardChecklistRow(
                            noteId = note.id,
                            item = item,
                            accentPrimary = accentColor,
                            isDarkMode = isDarkMode,
                            onToggleChecklistItem = onToggleChecklistItem
                        )
                    }
                    if (cardUi.extraChecklistCount > 0) {
                        Text(
                            text = "+${cardUi.extraChecklistCount} more",
                            fontSize = 11.sp,
                            color = iconColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column {
            if (cardUi.rupeeSum.matchCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDarkMode) Color(0xB8091216) else Color(0xF0ECFDF5))
                            .border(
                                width = 0.8.dp,
                                color = accentColor.copy(alpha = 0.50f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("note_card_rupee_total_${note.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Total",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = textMuted
                        )
                        Text(
                            text = com.example.util.AppFormatters.formatAmount(cardUi.rupeeSum.total, "₹"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDarkMode) NeonEmerald else NeonEmeraldLightText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .neonInnerDivider(if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0))
            )
            Spacer(modifier = Modifier.height(7.dp))

            // Footer Row: Clock + Timestamp on Left, Interactive Pin Icon on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = cardUi.formattedTimestamp,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (note.imagePaths.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Has photos",
                            tint = iconColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = note.imagePaths.size.toString(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = iconColor
                        )
                    }
                    if (note.audioClips.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Has voice notes",
                            tint = iconColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = note.audioClips.size.toString(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = iconColor
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clickable(onClick = onPinClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                        tint = if (note.isPinned) iconColor else textMuted.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer { rotationZ = 35f }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCategoryChip(
    tab: NoteCategoryTab,
    active: Boolean,
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    onSelect: (String) -> Unit
) {
    val resolvedAccent = if (isDarkMode) tab.accent else tab.lightAccent
    val iconTint = when {
        active -> resolvedAccent
        tab.key == "Checklist" -> if (isDarkMode) NeonEmerald else NeonEmeraldLightText
        tab.key == "Finance" -> if (isDarkMode) NeonGold else NeonGoldLightText
        tab.key == "All" -> if (isDarkMode) NeonGold else NeonGoldLightText
        else -> if (isDarkMode) Color(0xFFD8E2EC) else Color(0xFF475569)
    }
    val onChipClick = remember(onSelect, tab.key) { { onSelect(tab.key) } }

    Column(
        modifier = Modifier
            .graphicsLayer {
                val s = if (active) 1.03f else 1f
                scaleX = s
                scaleY = s
            }
            .defaultMinSize(minWidth = 60.dp)
            .height(56.dp)
            .neonCategoryChip(
                isActive = active,
                accentColor = resolvedAccent,
                breathAlphaProvider = breathAlphaProvider,
                isDarkMode = isDarkMode,
                cornerRadius = 22.dp
            )
            .clickable(onClick = onChipClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag("notes_category_${tab.key.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = iconTint,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = if (tab.key == "Pinned") 35f else 0f }
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = if (active) {
                if (isDarkMode) Color.White else resolvedAccent
            } else {
                if (isDarkMode) Color(0xFFD0DAE5) else Color(0xFF334155)
            },
            maxLines = 1
        )
    }
}

@Composable
private fun NoteCardChecklistRow(
    noteId: String,
    item: com.example.data.preferences.NoteChecklistItem,
    accentPrimary: Color,
    isDarkMode: Boolean = true,
    onToggleChecklistItem: (noteId: String, itemId: String) -> Unit
) {
    val onRowClick = remember(onToggleChecklistItem, noteId, item.id) {
        { onToggleChecklistItem(noteId, item.id) }
    }
    val uncheckedColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF64748B)
    val checkedTextColor = if (isDarkMode) Color(0xFF8C9AA8) else Color(0xFF64748B)
    val activeTextColor = if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
    ) {
        Icon(
            imageVector = if (item.checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
            contentDescription = null,
            tint = if (item.checked) accentPrimary else uncheckedColor,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = item.text,
            fontSize = 12.sp,
            color = if (item.checked) checkedTextColor else activeTextColor,
            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun computeNoteCardModels(
    notes: List<UserNote>,
    searchQuery: String,
    selectedFilter: String,
    selectedColorFilter: String?,
    sortMode: NoteSortMode,
    isGridView: Boolean
): Pair<List<NoteCardUi>, List<List<NoteCardUi>>> {
    val q = searchQuery.trim()
    val hasQuery = q.isNotEmpty()
    val matched = notes.filterIndexed { index, note ->
        val matchesFilter = when (selectedFilter) {
            "All" -> true
            "Pinned" -> note.isPinned
            "Checklist" -> note.isChecklist || note.checklistItems.isNotEmpty()
            else -> note.category.equals(selectedFilter, ignoreCase = true)
        }
        val matchesColor = selectedColorFilter == null ||
            resolveNoteNeonPalette(note, index).key.equals(selectedColorFilter, ignoreCase = true)
        val matchesSearch = !hasQuery ||
            note.title.contains(q, ignoreCase = true) ||
            note.content.contains(q, ignoreCase = true) ||
            note.imageCaptions.values.any { it.contains(q, ignoreCase = true) } ||
            note.audioClips.any { it.caption.contains(q, ignoreCase = true) } ||
            note.afterPhotosContent.contains(q, ignoreCase = true) ||
            note.afterVoiceContent.contains(q, ignoreCase = true) ||
            note.category.contains(q, ignoreCase = true) ||
            note.checklistItems.any { it.text.contains(q, ignoreCase = true) }
        matchesFilter && matchesColor && matchesSearch
    }

    val sorted = when (sortMode) {
        NoteSortMode.RECENT -> matched.sortedWith(
            compareByDescending<UserNote> { it.isPinned }.thenByDescending { it.updatedAtMs }
        )
        NoteSortMode.OLDEST -> matched.sortedWith(
            compareByDescending<UserNote> { it.isPinned }.thenBy { it.updatedAtMs }
        )
        NoteSortMode.TITLE -> matched.sortedWith(
            compareByDescending<UserNote> { it.isPinned }
                .thenBy(String.CASE_INSENSITIVE_ORDER) {
                    it.title.ifBlank {
                        it.content.ifBlank {
                            it.imagePaths.firstNotNullOfOrNull { p -> it.imageCaptions[p]?.takeIf { c -> c.isNotBlank() } }
                                ?: it.audioClips.firstNotNullOfOrNull { c -> c.caption.takeIf { cap -> cap.isNotBlank() } }
                                ?: it.afterPhotosContent.ifBlank { it.afterVoiceContent }
                        }
                    }
                }
        )
    }

    val previewLimit = if (isGridView) 3 else 4
    val models = sorted.mapIndexed { idx, note ->
        val items = note.checklistItems
        val previewText = buildString {
            fun appendPart(part: String) {
                val trimmed = part.trim()
                if (trimmed.isNotEmpty()) {
                    if (isNotEmpty()) append('\n')
                    append(trimmed)
                }
            }
            appendPart(note.content)
            note.imagePaths.forEach { path -> appendPart(note.imageCaptions[path].orEmpty()) }
            appendPart(note.afterPhotosContent)
            note.audioClips.forEach { clip -> appendPart(clip.caption) }
            appendPart(note.afterVoiceContent)
        }
        NoteCardUi(
            note = note,
            palette = resolveNoteNeonPalette(note, idx),
            categoryIcon = categoryIconFor(note.category),
            formattedTimestamp = formatNoteTimestamp(note.updatedAtMs),
            previewText = previewText,
            visibleChecklist = if (items.size <= previewLimit) items else items.take(previewLimit),
            extraChecklistCount = (items.size - previewLimit).coerceAtLeast(0),
            rupeeSum = com.example.data.preferences.computeUserNoteRupeeSum(note)
        )
    }
    return models to models.chunked(2)
}
