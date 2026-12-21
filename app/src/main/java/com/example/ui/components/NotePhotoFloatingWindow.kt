package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.util.NoteMediaHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun NotePhotoFloatingWindow(
    isOpen: Boolean,
    imagePaths: List<String>,
    activeImagePath: String?,
    currentCaption: String,
    selectedSize: String,
    accentColor: Color,
    sourceRectProvider: (String) -> Rect?,
    onActiveHeroPathChanged: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSelectPath: (String) -> Unit,
    onSelectSize: (String) -> Unit,
    onDeletePhoto: (String) -> Unit,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = isOpen, onBack = onDismiss)

    var lastVisiblePath by remember { mutableStateOf(activeImagePath) }
    if (isOpen && activeImagePath != null) {
        lastVisiblePath = activeImagePath
    }

    val displayPath = if (isOpen) activeImagePath else lastVisiblePath
    val currentIndex = remember(displayPath, imagePaths) {
        val found = if (displayPath != null) imagePaths.indexOf(displayPath) else -1
        if (found >= 0) found else 0
    }
    val safePath = displayPath ?: imagePaths.getOrNull(currentIndex)

    var isHostVisible by remember { mutableStateOf(isOpen && safePath != null) }
    if (isOpen && safePath != null && !isHostVisible) {
        isHostVisible = true
    }

    var rootPosInWindow by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var targetStageRectLocal by remember { mutableStateOf<Rect?>(null) }
    var isHeroImageReady by remember(safePath) { mutableStateOf(false) }

    val heroProgress = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { onActiveHeroPathChanged(null) }
    }

    LaunchedEffect(isOpen, safePath != null) {
        if (isOpen && safePath != null) {
            isHostVisible = true
            snapshotFlow { targetStageRectLocal != null && rootSize.width > 0 }
                .first { it }
            if (heroProgress.value < 0.02f) {
                withTimeoutOrNull(60L) {
                    snapshotFlow { isHeroImageReady }.first { it }
                }
            }
            onActiveHeroPathChanged(safePath)
            heroProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = 340f,
                    visibilityThreshold = 0.0005f
                )
            )
        } else if (isHostVisible) {
            heroProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.96f,
                    stiffness = 380f,
                    visibilityThreshold = 0.0005f
                )
            )
            onActiveHeroPathChanged(null)
            isHostVisible = false
            targetStageRectLocal = null
        }
    }

    if (!isHostVisible || safePath == null) return

    val context = LocalContext.current
    val density = LocalDensity.current
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textSecondary = if (isDarkMode) Color(0xFF9FB0C2) else Color(0xFF475569)

    val sourceCornerPx = with(density) { (if (selectedSize == "SM") 14.dp else 18.dp).toPx() }
    val targetCornerPx = with(density) { 20.dp.toPx() }
    val strokeWidthPx = with(density) { 1.dp.toPx() }

    val cardShape = RoundedCornerShape(26.dp)
    val cardBorderBrush = remember(accentColor, isDarkMode) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isDarkMode) 0.78f else 0.58f),
                if (isDarkMode) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1),
                accentColor.copy(alpha = if (isDarkMode) 0.45f else 0.40f)
            )
        )
    }

    var targetZoom by remember(safePath) { mutableFloatStateOf(1f) }
    var targetPan by remember(safePath) { mutableStateOf(Offset.Zero) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var loadFailed by remember(safePath) { mutableStateOf(false) }

    LaunchedEffect(isOpen) {
        if (!isOpen) {
            targetZoom = 1f
            targetPan = Offset.Zero
        }
    }

    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = if (isOpen) Spring.StiffnessMedium else Spring.StiffnessHigh,
            visibilityThreshold = 0.001f
        ),
        label = "note_photo_window_zoom"
    )
    val animatedPan by animateOffsetAsState(
        targetValue = targetPan,
        animationSpec = spring(
            dampingRatio = 0.90f,
            stiffness = if (isOpen) Spring.StiffnessMedium else Spring.StiffnessHigh
        ),
        label = "note_photo_window_pan"
    )

    fun clampPan(raw: Offset, zoom: Float): Offset {
        if (zoom <= 1.01f || stageSize.width == 0 || stageSize.height == 0) {
            return Offset.Zero
        }
        val maxX = ((stageSize.width * (zoom - 1f)) * 0.5f).coerceAtLeast(0f)
        val maxY = ((stageSize.height * (zoom - 1f)) * 0.5f).coerceAtLeast(0f)
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextZoom = (targetZoom * zoomChange).coerceIn(1f, 4f)
        targetZoom = nextZoom
        targetPan = clampPan(targetPan + panChange, nextZoom)
    }

    val consumeTouch = remember { MutableInteractionSource() }
    val isSketch = safePath.contains("note_sketch_")
    val saveScope = rememberCoroutineScope()
    var isSavingToGallery by remember(safePath) { mutableStateOf(false) }
    var justSavedToGallery by remember(safePath) { mutableStateOf(false) }
    var pendingSafSourcePath by remember { mutableStateOf<String?>(null) }

    val saveSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/*")
    ) { destUri ->
        val srcPath = pendingSafSourcePath
        pendingSafSourcePath = null
        if (destUri != null && !srcPath.isNullOrBlank()) {
            saveScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val srcFile = File(srcPath)
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            FileInputStream(srcFile).use { input ->
                                input.copyTo(out)
                            }
                            out.flush()
                        } ?: error("Output stream unavailable")
                    }.isSuccess
                }
                if (ok) {
                    justSavedToGallery = true
                    Toast.makeText(context, "Saved to Gallery", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not save photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(justSavedToGallery) {
        if (justSavedToGallery) {
            delay(2000L)
            justSavedToGallery = false
        }
    }

    fun handleSaveToGallery() {
        if (!isOpen || isSavingToGallery) return
        isSavingToGallery = true
        saveScope.launch {
            try {
                when (val result = NoteMediaHelper.saveImageToGallery(context, safePath)) {
                    is NoteMediaHelper.GallerySaveResult.Saved -> {
                        justSavedToGallery = true
                        Toast.makeText(
                            context,
                            "Saved to Gallery (Pictures/Bikash Hisab)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    is NoteMediaHelper.GallerySaveResult.NeedsDocumentPicker -> {
                        pendingSafSourcePath = safePath
                        saveSafLauncher.launch(result.suggestedName)
                    }
                    is NoteMediaHelper.GallerySaveResult.Error -> {
                        Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                isSavingToGallery = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val p = coords.positionInWindow()
                val s = coords.size
                if (p != rootPosInWindow) rootPosInWindow = p
                if (s != rootSize) rootSize = s
            }
    ) {
        val stageTargetHeight = (maxHeight * 0.44f).coerceIn(240.dp, 400.dp)
        val containerMaxWidth = maxWidth

        // 1. Dimmed backdrop scrim (pure GPU graphicsLayer alpha — zero recomposition)
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val ready = targetStageRectLocal != null && rootSize.width > 0
                    alpha = if (ready) (heroProgress.value * 1.12f).coerceIn(0f, 1f) else 0f
                }
                .background(if (isDarkMode) Color(0xD903060C) else Color(0x990F172A))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    enabled = isOpen,
                    onClick = onDismiss
                )
        )

        // 2. Resting Floating Window Card (pure GPU graphicsLayer alpha/scale — zero recomposition)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .graphicsLayer {
                    val ready = targetStageRectLocal != null && rootSize.width > 0
                    val pClamped = heroProgress.value.coerceIn(0f, 1f)
                    alpha = if (ready) ((pClamped - 0.30f) / 0.52f).coerceIn(0f, 1f) else 0f
                    val subtleScale = lerp(0.95f, 1f, pClamped)
                    scaleX = subtleScale
                    scaleY = subtleScale
                }
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isDarkMode) {
                            listOf(Color(0xF70B111B), Color(0xFA060A11))
                        } else {
                            listOf(Color(0xFCFFFFFF), Color(0xFAF3F7FA))
                        }
                    )
                )
                .border(width = 1.2.dp, brush = cardBorderBrush, shape = cardShape)
                .clickable(interactionSource = consumeTouch, indication = null, enabled = isOpen, onClick = {})
                .padding(14.dp)
                .testTag("note_photo_floating_window"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSketch) "Note Sketch" else "Note Photo",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val countLabel = if (imagePaths.size > 1) {
                        "${currentIndex + 1} of ${imagePaths.size}  •  Pinch or double-tap to zoom"
                    } else {
                        "Pinch or double-tap to zoom"
                    }
                    Text(
                        text = countLabel,
                        fontSize = 11.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (imagePaths.size > 1) {
                    IconButton(
                        enabled = isOpen,
                        onClick = {
                            val prevIdx = (currentIndex - 1 + imagePaths.size) % imagePaths.size
                            onSelectPath(imagePaths[prevIdx])
                        },
                        modifier = Modifier.testTag("note_photo_floating_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous photo",
                            tint = textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        enabled = isOpen,
                        onClick = {
                            val nextIdx = (currentIndex + 1) % imagePaths.size
                            onSelectPath(imagePaths[nextIdx])
                        },
                        modifier = Modifier.testTag("note_photo_floating_next_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next photo",
                            tint = textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                IconButton(
                    enabled = isOpen,
                    onClick = onDismiss,
                    modifier = Modifier.testTag("note_photo_floating_close_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFF1F5F9))
                            .border(
                                0.8.dp,
                                if (isDarkMode) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close floating photo",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Placeholder Stage Anchor (exact resting slot for the zooming photo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stageTargetHeight)
                    .onGloballyPositioned { coords ->
                        val localOffset = coords.positionInWindow() - rootPosInWindow
                        val nextRect = Rect(
                            offset = localOffset,
                            size = coords.size.toSize()
                        )
                        if (targetStageRectLocal != nextRect) {
                            targetStageRectLocal = nextRect
                        }
                    }
            )

            if (currentCaption.isNotBlank()) {
                Text(
                    text = currentCaption.trim(),
                    fontSize = 13.sp,
                    color = textPrimary.copy(alpha = 0.90f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkMode) Color.White.copy(alpha = 0.05f) else Color(0xFFF1F5F9))
                        .border(
                            0.8.dp,
                            if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFCBD5E1),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            val showSaveLabel = containerMaxWidth >= 380.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotePhotoSizePill(
                    selectedSize = selectedSize,
                    accentColor = accentColor,
                    textSecondary = textSecondary,
                    photoIndex = currentIndex,
                    isDarkMode = isDarkMode,
                    onSelectSize = { if (isOpen) onSelectSize(it) }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val saveAccent = if (isDarkMode) Color(0xFF34D399) else Color(0xFF047857)
                    val saveBg = if (isDarkMode) Color(0xD907241B) else Color(0xFFECFDF5)
                    val saveBorder = saveAccent.copy(alpha = if (isDarkMode) 0.72f else 0.45f)
                    NoteIconTooltip(
                        label = if (justSavedToGallery) "Saved to Gallery" else "Save to Gallery",
                        isDarkMode = isDarkMode
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(saveBg)
                                .border(0.9.dp, saveBorder, RoundedCornerShape(14.dp))
                                .clickable(enabled = isOpen && !isSavingToGallery && !loadFailed) {
                                    handleSaveToGallery()
                                }
                                .padding(
                                    horizontal = if (showSaveLabel) 10.dp else 9.dp,
                                    vertical = 8.dp
                                )
                                .testTag("note_photo_save_gallery_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (justSavedToGallery) Icons.Default.Check else Icons.Default.Download,
                                contentDescription = "Save to Gallery",
                                tint = saveAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            if (showSaveLabel) {
                                Text(
                                    text = if (justSavedToGallery) "Saved" else "Save",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkMode) Color(0xFF6EE7B7) else Color(0xFF065F46),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDarkMode) Color(0xD9280B12) else Color(0xFFFFF1F2))
                            .border(
                                0.9.dp,
                                if (isDarkMode) Color(0xFFFF4D6D).copy(alpha = 0.72f) else Color(0xFFE11D48).copy(alpha = 0.45f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = isOpen) { onDeletePhoto(safePath) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("note_editor_remove_photo_$currentIndex"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete image",
                            tint = if (isDarkMode) Color(0xFFFF6B81) else Color(0xFFE11D48),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Delete",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkMode) Color(0xFFFF8FA3) else Color(0xFFBE123C),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Pure-GPU Flying / Zooming Photo Hero Stage (0 recompositions, 0 CPU re-layouts per frame!)
        val stageRect = targetStageRectLocal
        if (stageRect != null && rootSize.width > 0 && rootSize.height > 0) {
            val stageW = stageRect.width.coerceAtLeast(1f)
            val stageH = stageRect.height.coerceAtLeast(1f)
            val stageWDp = with(density) { stageW.toDp() }
            val stageHDp = with(density) { stageH.toDp() }
            val clipPathObj = remember { Path() }

            fun resolveLocalSourceRect(): Rect? {
                val raw = sourceRectProvider(safePath) ?: return null
                val local = Rect(offset = raw.topLeft - rootPosInWindow, size = raw.size)
                return if (
                    local.width > 8f &&
                    local.height > 8f &&
                    local.bottom > 0f &&
                    local.top < rootSize.height.toFloat()
                ) {
                    local
                } else {
                    null
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(stageRect.left.roundToInt(), stageRect.top.roundToInt()) }
                    .size(width = stageWDp, height = stageHDp)
                    .graphicsLayer {
                        val p = heroProgress.value
                        val pClamped = p.coerceIn(0f, 1f)
                        val src = resolveLocalSourceRect()
                        compositingStrategy = if (pClamped < 0.995f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                        if (src != null) {
                            val baseScale = maxOf(src.width / stageW, src.height / stageH)
                                .coerceIn(0.16f, 1f)
                            val curScale = lerp(baseScale, 1f, p)
                            val invP = 1f - p
                            transformOrigin = TransformOrigin.Center
                            scaleX = curScale
                            scaleY = curScale
                            translationX = (src.center.x - stageRect.center.x) * invP
                            translationY = (src.center.y - stageRect.center.y) * invP
                            alpha = 1f
                        } else {
                            val curScale = lerp(0.54f, 1f, p)
                            transformOrigin = TransformOrigin.Center
                            scaleX = curScale
                            scaleY = curScale
                            alpha = (pClamped / 0.25f).coerceIn(0f, 1f)
                        }
                    }
                    .drawWithContent {
                        val pClamped = heroProgress.value.coerceIn(0f, 1f)
                        val src = resolveLocalSourceRect()
                        val w = size.width
                        val h = size.height
                        val clipW: Float
                        val clipH: Float
                        val cornerPx: Float
                        if (src != null) {
                            val baseScale = maxOf(src.width / stageW, src.height / stageH)
                                .coerceIn(0.16f, 1f)
                            clipW = lerp((src.width / baseScale).coerceAtMost(w), w, pClamped)
                            clipH = lerp((src.height / baseScale).coerceAtMost(h), h, pClamped)
                            cornerPx = lerp(sourceCornerPx / baseScale, targetCornerPx, pClamped)
                        } else {
                            clipW = w
                            clipH = h
                            cornerPx = targetCornerPx
                        }
                        val left = (w - clipW) * 0.5f
                        val top = (h - clipH) * 0.5f
                        val rr = RoundRect(
                            left = left,
                            top = top,
                            right = left + clipW,
                            bottom = top + clipH,
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                        clipPathObj.rewind()
                        clipPathObj.addRoundRect(rr)
                        clipPath(clipPathObj) {
                            val bgAlpha = if (src != null) {
                                ((pClamped - 0.06f) / 0.34f).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            if (bgAlpha > 0.005f) {
                                val stageFill = if (isDarkMode) Color(0xFF04070D) else Color(0xFFF8FAFC)
                                drawRect(stageFill.copy(alpha = bgAlpha))
                            }
                            this@drawWithContent.drawContent()
                        }
                        drawRoundRect(
                            color = accentColor.copy(alpha = lerp(0.32f, 0.44f, pClamped)),
                            topLeft = Offset(left, top),
                            size = androidx.compose.ui.geometry.Size(clipW, clipH),
                            cornerRadius = CornerRadius(cornerPx, cornerPx),
                            style = Stroke(width = strokeWidthPx)
                        )
                    }
                    .onSizeChanged { stageSize = it }
                    .pointerInput(safePath, isOpen) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (isOpen && heroProgress.value > 0.85f) {
                                    if (targetZoom > 1.15f) {
                                        targetZoom = 1f
                                        targetPan = Offset.Zero
                                    } else {
                                        targetZoom = 2.35f
                                    }
                                }
                            }
                        )
                    }
                    .transformable(
                        state = transformState,
                        enabled = !loadFailed && isOpen
                    ),
                contentAlignment = Alignment.Center
            ) {
                val fileExists = remember(safePath) { File(safePath).exists() }
                if (!fileExists || loadFailed) {
                    isHeroImageReady = true
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BrokenImage,
                            contentDescription = "Photo unavailable",
                            tint = textSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Photo unavailable on device",
                            fontSize = 13.sp,
                            color = textSecondary
                        )
                    }
                } else {
                    val imgReq = remember(safePath) {
                        ImageRequest.Builder(context)
                            .data(File(safePath))
                            .crossfade(false)
                            .build()
                    }
                    // Kept continuously mounted — GPU-only alpha crossfade with zero layout churn
                    AsyncImage(
                        model = imgReq,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onSuccess = { isHeroImageReady = true },
                        onError = {
                            loadFailed = true
                            isHeroImageReady = true
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pClamped = heroProgress.value.coerceIn(0f, 1f)
                                val hasSrc = resolveLocalSourceRect() != null
                                alpha = if (hasSrc && targetZoom <= 1.02f) {
                                    (1f - ((pClamped - 0.08f) / 0.38f).coerceIn(0f, 1f))
                                } else {
                                    0f
                                }
                            }
                    )

                    AsyncImage(
                        model = imgReq,
                        contentDescription = if (isSketch) "Note Sketch" else "Note Photo ${currentIndex + 1}",
                        contentScale = ContentScale.Fit,
                        onSuccess = { isHeroImageReady = true },
                        onError = {
                            loadFailed = true
                            isHeroImageReady = true
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .graphicsLayer {
                                val pClamped = heroProgress.value.coerceIn(0f, 1f)
                                val hasSrc = resolveLocalSourceRect() != null
                                alpha = if (hasSrc) {
                                    ((pClamped - 0.04f) / 0.34f).coerceIn(0f, 1f)
                                } else {
                                    1f
                                }
                                scaleX = animatedZoom
                                scaleY = animatedZoom
                                translationX = animatedPan.x
                                translationY = animatedPan.y
                            }
                    )
                }

                // Zoom Pill Overlay — kept mounted, GPU-only fade
                if (!loadFailed) {
                    val zoomPillBg = if (isDarkMode) Color(0xD606090F) else Color(0xEBFFFFFF)
                    val zoomPillBorder = if (isDarkMode) Color.White.copy(alpha = 0.24f) else Color(0xFFCBD5E1)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .graphicsLayer {
                                val pClamped = heroProgress.value.coerceIn(0f, 1f)
                                alpha = ((pClamped - 0.52f) / 0.48f).coerceIn(0f, 1f)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(zoomPillBg)
                            .border(0.8.dp, zoomPillBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(enabled = isOpen && targetZoom > 1.01f) {
                                    val next = (targetZoom - 0.5f).coerceAtLeast(1f)
                                    targetZoom = next
                                    targetPan = clampPan(targetPan, next)
                                }
                                .testTag("note_photo_floating_zoom_out_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Zoom out",
                                tint = if (targetZoom > 1.01f) textPrimary else textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = isOpen) {
                                    targetZoom = 1f
                                    targetPan = Offset.Zero
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("note_photo_floating_zoom_reset_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1fx", targetZoom),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(enabled = isOpen && targetZoom < 3.99f) {
                                    val next = (targetZoom + 0.5f).coerceAtMost(4f)
                                    targetZoom = next
                                    targetPan = clampPan(targetPan, next)
                                }
                                .testTag("note_photo_floating_zoom_in_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Zoom in",
                                tint = if (targetZoom < 3.99f) textPrimary else textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
