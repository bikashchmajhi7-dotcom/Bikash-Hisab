package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.preferences.NoteAudioClip
import com.example.util.NoteMediaHelper
import com.example.util.NoteSketchStrokeData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val FormatPillShape = RoundedCornerShape(12.dp)
private val AudioClipCardShape = RoundedCornerShape(16.dp)
private val SketchCanvasBgDark = Color(0xFF0A1018)
private val SketchCanvasBgLight = Color(0xFFFFFFFF)

private val SketchColorsDark = listOf(
    Color.White,
    NeonEmerald,
    NeonGold,
    NeonBlue,
    NeonPurple,
    NeonCoral,
    NeonCyan
)

private val SketchColorsLight = listOf(
    Color(0xFF0F172A),
    Color(0xFF047857),
    Color(0xFFB45309),
    Color(0xFF0369A1),
    Color(0xFF7E22CE),
    Color(0xFFBE123C),
    Color(0xFF0E7490)
)

/**
 * Bottom 5-option action toolbar matching the uploaded MIUI Notes reference:
 * 1. Voice Note (soundwave)
 * 2. Photo / Image (gallery)
 * 3. Sketch / Draw (handwriting squiggle)
 * 4. Checklist (checkbox)
 * 5. Text Formatting ('T')
 */
@Composable
internal fun NoteBottomActionToolbar(
    accentColor: Color,
    isRecordingVoice: Boolean,
    isChecklistActive: Boolean,
    isTextFormatOpen: Boolean,
    onVoiceClick: () -> Unit,
    onImageClick: () -> Unit,
    onDrawClick: () -> Unit,
    onChecklistClick: () -> Unit,
    onTextFormatClick: () -> Unit,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val activeVoiceColor = if (isRecordingVoice) {
        if (isDarkMode) NeonCoral else NeonCoralLightText
    } else accentColor
    val activeChecklistColor = if (isDarkMode) NeonEmerald else NeonEmeraldLightText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp)
            .neonHeaderGlass(breathAlpha = 0.92f, isDarkMode = isDarkMode, cornerRadius = 24.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("note_editor_bottom_toolbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        ToolbarIconButton(
            contentDescription = "Record voice note",
            testTag = "note_toolbar_voice_btn",
            isActive = isRecordingVoice,
            accentColor = activeVoiceColor,
            isDarkMode = isDarkMode,
            onClick = onVoiceClick,
            modifier = Modifier.weight(1f)
        ) { tint ->
            NoteVoiceWaveformGlyph(tint = tint, modifier = Modifier.size(24.dp))
        }

        ToolbarIconButton(
            contentDescription = "Add photo to note",
            testTag = "note_toolbar_image_btn",
            isActive = false,
            accentColor = accentColor,
            isDarkMode = isDarkMode,
            onClick = onImageClick,
            modifier = Modifier.weight(1f)
        ) { tint ->
            NoteGalleryGlyph(tint = tint, modifier = Modifier.size(23.dp))
        }

        ToolbarIconButton(
            contentDescription = "Draw sketch",
            testTag = "note_toolbar_draw_btn",
            isActive = false,
            accentColor = accentColor,
            isDarkMode = isDarkMode,
            onClick = onDrawClick,
            modifier = Modifier.weight(1f)
        ) { tint ->
            NoteSquiggleGlyph(tint = tint, modifier = Modifier.size(23.dp))
        }

        ToolbarIconButton(
            contentDescription = "Toggle or add checklist item",
            testTag = "note_toolbar_checklist_btn",
            isActive = isChecklistActive,
            accentColor = activeChecklistColor,
            isDarkMode = isDarkMode,
            onClick = onChecklistClick,
            modifier = Modifier.weight(1f)
        ) { tint ->
            NoteChecklistBoxGlyph(tint = tint, modifier = Modifier.size(22.dp))
        }

        ToolbarIconButton(
            contentDescription = "Text formatting options",
            testTag = "note_toolbar_text_btn",
            isActive = isTextFormatOpen,
            accentColor = accentColor,
            isDarkMode = isDarkMode,
            onClick = onTextFormatClick,
            modifier = Modifier.weight(1f)
        ) { tint ->
            NoteTextTGlyph(tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ToolbarIconButton(
    contentDescription: String,
    testTag: String,
    isActive: Boolean,
    accentColor: Color,
    isDarkMode: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (isActive) accentColor else if (isDarkMode) Color(0xFFE6EEF6) else Color(0xFF334155)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isActive) accentColor.copy(alpha = if (isDarkMode) 0.14f else 0.12f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        icon(tint)
    }
}

// 1. Voice soundwave icon matching screenshot #2
@Composable
internal fun NoteVoiceWaveformGlyph(tint: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val barW = (w * 0.085f).coerceAtLeast(1.8.dp.toPx())
            val corner = CornerRadius(barW / 2f, barW / 2f)
            val heights = floatArrayOf(0.28f, 0.56f, 0.40f, 0.86f, 0.44f, 0.62f, 0.28f)
            val gap = (w - barW * heights.size) / (heights.size - 1)
            onDrawBehind {
                for (i in heights.indices) {
                    val bh = h * heights[i]
                    val x = i * (barW + gap)
                    val y = (h - bh) * 0.5f
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(x, y),
                        size = Size(barW, bh),
                        cornerRadius = corner
                    )
                }
            }
        }
    )
}

// 2. Photo gallery icon matching screenshot #2
@Composable
internal fun NoteGalleryGlyph(tint: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val strokeW = 1.9.dp.toPx()
            val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val padX = strokeW * 0.7f
            val padY = h * 0.10f
            val rectW = w - padX * 2f
            val rectH = h - padY * 2f
            val r = CornerRadius(w * 0.16f, w * 0.16f)
            val sunCenter = Offset(padX + rectW * 0.30f, padY + rectH * 0.33f)
            val sunRadius = (w * 0.085f).coerceAtLeast(1.5.dp.toPx())
            val mountainPath = Path().apply {
                moveTo(padX + rectW * 0.14f, padY + rectH * 0.84f)
                lineTo(padX + rectW * 0.40f, padY + rectH * 0.54f)
                lineTo(padX + rectW * 0.55f, padY + rectH * 0.69f)
                lineTo(padX + rectW * 0.73f, padY + rectH * 0.44f)
                lineTo(padX + rectW * 0.90f, padY + rectH * 0.84f)
            }
            onDrawBehind {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(padX, padY),
                    size = Size(rectW, rectH),
                    cornerRadius = r,
                    style = stroke
                )
                drawCircle(color = tint, radius = sunRadius, center = sunCenter)
                drawPath(path = mountainPath, color = tint, style = stroke)
            }
        }
    )
}

// 3. Freehand drawing squiggle icon matching screenshot #2
@Composable
internal fun NoteSquiggleGlyph(tint: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val squigglePath = Path().apply {
                moveTo(w * 0.14f, h * 0.62f)
                cubicTo(w * 0.30f, h * 0.14f, w * 0.58f, h * 0.14f, w * 0.50f, h * 0.50f)
                cubicTo(w * 0.42f, h * 0.84f, w * 0.66f, h * 0.62f, w * 0.74f, h * 0.56f)
                cubicTo(w * 0.80f, h * 0.52f, w * 0.74f, h * 0.82f, w * 0.88f, h * 0.80f)
            }
            onDrawBehind {
                drawPath(path = squigglePath, color = tint, style = stroke)
            }
        }
    )
}

// 4. Checklist rounded square with checkmark icon matching screenshot #2
@Composable
internal fun NoteChecklistBoxGlyph(tint: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val strokeW = 1.9.dp.toPx()
            val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val pad = strokeW * 0.7f
            val boxSize = Size(w - pad * 2f, h - pad * 2f)
            val r = CornerRadius(w * 0.22f, w * 0.22f)
            val checkPath = Path().apply {
                moveTo(w * 0.29f, h * 0.51f)
                lineTo(w * 0.45f, h * 0.67f)
                lineTo(w * 0.73f, h * 0.34f)
            }
            onDrawBehind {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(pad, pad),
                    size = boxSize,
                    cornerRadius = r,
                    style = stroke
                )
                drawPath(path = checkPath, color = tint, style = stroke)
            }
        }
    )
}

// 5. Crisp 'T' formatting icon matching screenshot #2
@Composable
internal fun NoteTextTGlyph(tint: Color, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val topY = h * 0.18f
            val bottomY = h * 0.85f
            val leftX = w * 0.18f
            val rightX = w * 0.82f
            val midX = w * 0.50f
            onDrawBehind {
                drawLine(color = tint, start = Offset(leftX, topY), end = Offset(rightX, topY), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color = tint, start = Offset(midX, topY), end = Offset(midX, bottomY), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    )
}

/**
 * Animated collapsible Text Formatting Strip shown above the bottom toolbar when 'T' is active.
 */
@Composable
internal fun NoteTextFormatPanel(
    visible: Boolean,
    accentColor: Color,
    fontSizeKey: String,
    isBold: Boolean,
    isItalic: Boolean,
    alignKey: String,
    onSelectFontSize: (String) -> Unit,
    onToggleBold: () -> Unit,
    onToggleItalic: () -> Unit,
    onSelectAlign: (String) -> Unit,
    onInsertBullet: () -> Unit,
    onInsertNumbered: () -> Unit,
    onInsertTimestamp: () -> Unit,
    isDarkMode: Boolean = true
) {
    AnimatedVisibility(
        visible = visible,
        enter = appExpandPanelEnter(),
        exit = appExpandPanelExit()
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp)
                .neonSearchBarGlass(breathAlpha = 0.90f, isDarkMode = isDarkMode, cornerRadius = 20.dp)
                .testTag("note_text_format_panel"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "size_sm") {
                FormatChipButton(
                    label = "Small",
                    active = fontSizeKey == "SM",
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = { onSelectFontSize("SM") }
                )
            }
            item(key = "size_md") {
                FormatChipButton(
                    label = "Normal",
                    active = fontSizeKey == "MD",
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = { onSelectFontSize("MD") }
                )
            }
            item(key = "size_lg") {
                FormatChipButton(
                    label = "Large",
                    active = fontSizeKey == "LG",
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = { onSelectFontSize("LG") }
                )
            }
            item(key = "bold") {
                FormatIconChip(
                    icon = Icons.Default.FormatBold,
                    contentDescription = "Bold text",
                    active = isBold,
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = onToggleBold
                )
            }
            item(key = "italic") {
                FormatIconChip(
                    icon = Icons.Default.FormatItalic,
                    contentDescription = "Italic text",
                    active = isItalic,
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = onToggleItalic
                )
            }
            item(key = "align_left") {
                FormatIconChip(
                    icon = Icons.AutoMirrored.Filled.FormatAlignLeft,
                    contentDescription = "Align left",
                    active = alignKey == "LEFT",
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = { onSelectAlign("LEFT") }
                )
            }
            item(key = "align_center") {
                FormatIconChip(
                    icon = Icons.Default.FormatAlignCenter,
                    contentDescription = "Align center",
                    active = alignKey == "CENTER",
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = { onSelectAlign("CENTER") }
                )
            }
            item(key = "bullet") {
                FormatIconChip(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "Insert bullet line",
                    active = false,
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = onInsertBullet
                )
            }
            item(key = "numbered") {
                FormatIconChip(
                    icon = Icons.Default.FormatListNumbered,
                    contentDescription = "Insert numbered line",
                    active = false,
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = onInsertNumbered
                )
            }
            item(key = "timestamp") {
                FormatIconChip(
                    icon = Icons.Default.Schedule,
                    contentDescription = "Insert current date and time",
                    active = false,
                    accentColor = accentColor,
                    isDarkMode = isDarkMode,
                    onClick = onInsertTimestamp
                )
            }
        }
    }
}

@Composable
private fun FormatChipButton(
    label: String,
    active: Boolean,
    accentColor: Color,
    isDarkMode: Boolean = true,
    onClick: () -> Unit
) {
    val bgColor = when {
        active && isDarkMode -> accentColor.copy(alpha = 0.24f)
        active && !isDarkMode -> accentColor.copy(alpha = 0.14f)
        isDarkMode -> Color.White.copy(alpha = 0.06f)
        else -> Color(0xFFF1F5F9)
    }
    val borderColor = when {
        active -> accentColor.copy(alpha = 0.85f)
        isDarkMode -> Color.White.copy(alpha = 0.14f)
        else -> Color(0xFFCBD5E1)
    }
    val textColor = when {
        active && isDarkMode -> Color.White
        active && !isDarkMode -> accentColor
        isDarkMode -> Color(0xFFCBD5E1)
        else -> Color(0xFF334155)
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(FormatPillShape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = FormatPillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteIconTooltip(
    label: String,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = true,
    content: @Composable () -> Unit
) {
    val tooltipState = rememberTooltipState()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = if (isDarkMode) Color(0xF20E1522) else Color(0xF51E293B),
                contentColor = Color.White,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        },
        state = tooltipState,
        modifier = modifier,
        content = content
    )
}

@Composable
private fun FormatIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    accentColor: Color,
    isDarkMode: Boolean = true,
    onClick: () -> Unit
) {
    val bgColor = when {
        active && isDarkMode -> accentColor.copy(alpha = 0.24f)
        active && !isDarkMode -> accentColor.copy(alpha = 0.14f)
        isDarkMode -> Color.White.copy(alpha = 0.06f)
        else -> Color(0xFFF1F5F9)
    }
    val borderColor = when {
        active -> accentColor.copy(alpha = 0.85f)
        isDarkMode -> Color.White.copy(alpha = 0.14f)
        else -> Color(0xFFCBD5E1)
    }
    NoteIconTooltip(label = contentDescription, isDarkMode = isDarkMode) {
        IconButton(onClick = onClick) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(FormatPillShape)
                    .background(bgColor)
                    .border(width = 1.dp, color = borderColor, shape = FormatPillShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (active) accentColor else if (isDarkMode) Color(0xFFE2E8F0) else Color(0xFF334155),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Live Voice Recorder Bar using Android MediaRecorder. Starts immediately when shown,
 * writes .m4a audio into app-private note_media folder, and emits the saved clip.
 */
@Composable
internal fun NoteVoiceRecorderBar(
    isRecording: Boolean,
    accentColor: Color,
    onRecordingFinished: (NoteAudioClip) -> Unit,
    onRecordingCancelled: () -> Unit,
    isDarkMode: Boolean = true
) {
    if (!isRecording) return

    val context = LocalContext.current
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var outputFileRef by remember { mutableStateOf<File?>(null) }
    var startTimeMs by remember { mutableLongStateOf(0L) }

    val pulseTransition = rememberInfiniteTransition(label = "voice_rec_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    fun releaseRecorder(deleteFile: Boolean) {
        val rec = recorderRef
        recorderRef = null
        val fileToHandle = outputFileRef
        outputFileRef = null
        if (rec != null) {
            try {
                rec.stop()
            } catch (_: Exception) {
            }
            try {
                rec.reset()
            } catch (_: Exception) {
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
        if (deleteFile && fileToHandle != null) {
            try {
                if (fileToHandle.exists()) fileToHandle.delete()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(Unit) {
        val outFile = NoteMediaHelper.createAudioClipFile(context)
        outputFileRef = outFile
        val recorder = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
        } catch (_: Exception) {
            null
        }

        if (recorder == null) {
            Toast.makeText(context, "Unable to initialize voice recorder", Toast.LENGTH_SHORT).show()
            onRecordingCancelled()
        } else {
            try {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioSamplingRate(44100)
                recorder.setAudioEncodingBitRate(96000)
                recorder.setOutputFile(outFile.absolutePath)
                recorder.prepare()
                recorder.start()
                recorderRef = recorder
                startTimeMs = System.currentTimeMillis()
            } catch (_: Exception) {
                try {
                    recorder.release()
                } catch (_: Exception) {
                }
                if (outFile.exists()) outFile.delete()
                Toast.makeText(context, "Microphone unavailable on this device", Toast.LENGTH_SHORT).show()
                onRecordingCancelled()
            }
        }

        onDispose {
            releaseRecorder(deleteFile = true)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (recorderRef != null || outputFileRef != null) {
            releaseRecorder(deleteFile = true)
            onRecordingCancelled()
        }
    }

    LaunchedEffect(recorderRef) {
        if (recorderRef != null) {
            while (true) {
                elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
                delay(200L)
            }
        }
    }

    val coralTint = if (isDarkMode) NeonCoral else NeonCoralLightText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp)
            .neonSearchBarGlass(breathAlpha = 0.94f, isDarkMode = isDarkMode, cornerRadius = 20.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("note_voice_recorder_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(coralTint.copy(alpha = pulseAlpha))
        )
        Icon(
            imageVector = Icons.Default.Mic,
            contentDescription = null,
            tint = coralTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Recording  ${NoteMediaHelper.formatDuration(elapsedMs)}",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkMode) Color.White else Color(0xFF0F172A),
            modifier = Modifier.weight(1f)
        )
        NoteIconTooltip(label = "Cancel Recording", isDarkMode = isDarkMode) {
            IconButton(
                onClick = {
                    releaseRecorder(deleteFile = true)
                    onRecordingCancelled()
                },
                modifier = Modifier.testTag("note_voice_cancel_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel voice recording",
                    tint = if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF475569),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        NoteIconTooltip(label = "Save Voice Note", isDarkMode = isDarkMode) {
            IconButton(
                onClick = {
                    val finalDuration = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(500L)
                    val savedFile = outputFileRef
                    releaseRecorder(deleteFile = false)
                    if (savedFile != null && savedFile.exists() && savedFile.length() > 0L) {
                        onRecordingFinished(
                            NoteAudioClip(
                                filePath = savedFile.absolutePath,
                                durationMs = finalDuration
                            )
                        )
                    } else {
                        Toast.makeText(context, "Voice clip was empty", Toast.LENGTH_SHORT).show()
                        onRecordingCancelled()
                    }
                },
                modifier = Modifier.testTag("note_voice_save_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isDarkMode) 0.25f else 0.14f))
                        .border(1.2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Stop and save voice note",
                        tint = if (isDarkMode) Color.White else accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Playable audio clip row rendered inside the Note Editor canvas.
 */
@Composable
internal fun NoteAudioClipRow(
    clip: NoteAudioClip,
    accentColor: Color,
    onDelete: () -> Unit,
    isDarkMode: Boolean = true
) {
    val context = LocalContext.current
    var isPlaying by remember(clip.id, clip.filePath) { mutableStateOf(false) }
    var positionMs by remember(clip.id, clip.filePath) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(clip.id, clip.filePath) { mutableLongStateOf(clip.durationMs.coerceAtLeast(1L)) }
    var playerRef by remember(clip.id, clip.filePath) { mutableStateOf<MediaPlayer?>(null) }

    fun stopAndReleasePlayer() {
        isPlaying = false
        positionMs = 0L
        val mp = playerRef
        playerRef = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(clip.id) {
        onDispose { stopAndReleasePlayer() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        stopAndReleasePlayer()
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val mp = playerRef
            if (mp != null) {
                try {
                    positionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                } catch (_: Exception) {
                }
            }
            delay(120L)
        }
    }

    val progress = (positionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    val rowBg = if (isDarkMode) Color.White.copy(alpha = 0.06f) else Color(0xFFF8FAFC)
    val rowTextPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val rowTextSecondary = if (isDarkMode) Color(0xFFB8C4D0) else Color(0xFF475569)
    val deleteTint = if (isDarkMode) Color(0xFFFF6B81) else Color(0xFFE11D48)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(AudioClipCardShape)
            .background(rowBg)
            .border(1.dp, accentColor.copy(alpha = 0.35f), AudioClipCardShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = {
                val existing = playerRef
                if (isPlaying && existing != null) {
                    try {
                        existing.pause()
                    } catch (_: Exception) {
                    }
                    isPlaying = false
                } else if (existing != null) {
                    try {
                        existing.start()
                        isPlaying = true
                    } catch (_: Exception) {
                        stopAndReleasePlayer()
                    }
                } else {
                    val file = File(clip.filePath)
                    if (!file.exists() || file.length() <= 0L) {
                        Toast.makeText(context, "Audio file missing", Toast.LENGTH_SHORT).show()
                        return@IconButton
                    }
                    try {
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                            setDataSource(file.absolutePath)
                            prepare()
                            if (duration > 0) totalDurationMs = duration.toLong()
                            setOnCompletionListener {
                                isPlaying = false
                                positionMs = 0L
                            }
                            start()
                        }
                        playerRef = mp
                        isPlaying = true
                    } catch (_: Exception) {
                        Toast.makeText(context, "Could not play audio clip", Toast.LENGTH_SHORT).show()
                        stopAndReleasePlayer()
                    }
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.14f))
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                    tint = if (isDarkMode) Color.White else accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Voice Note",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = rowTextPrimary
                )
                Text(
                    text = "${NoteMediaHelper.formatDuration(if (isPlaying) positionMs else totalDurationMs)}",
                    fontSize = 11.5.sp,
                    color = rowTextSecondary
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { if (isPlaying) progress else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accentColor,
                trackColor = if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color(0xFFE2E8F0)
            )
        }

        NoteIconTooltip(label = "Delete Voice Note", isDarkMode = isDarkMode) {
            IconButton(
                onClick = {
                    stopAndReleasePlayer()
                    onDelete()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete voice note",
                    tint = deleteTint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

/**
 * Interactive Sketch & Handwriting Dialog accessed from the squiggle button.
 */
@Composable
internal fun NoteDrawingDialog(
    isOpen: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSaveSketch: (String) -> Unit,
    isDarkMode: Boolean = true
) {
    if (!isOpen) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val completedStrokes = remember { mutableStateListOf<NoteSketchStrokeData>() }
    val activePoints = remember { mutableStateListOf<Offset>() }
    val canvasBg = if (isDarkMode) SketchCanvasBgDark else SketchCanvasBgLight
    val paletteColors = if (isDarkMode) SketchColorsDark else SketchColorsLight
    var selectedColor by remember(isDarkMode, accentColor) { mutableStateOf(accentColor) }
    var isEraser by remember { mutableStateOf(false) }
    var strokeThicknessIndex by remember { mutableIntStateOf(1) } // 0=thin, 1=med, 2=bold
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var isSaving by remember { mutableStateOf(false) }

    val textPrimary = if (isDarkMode) Color.White else Color(0xFF0F172A)
    val textDisabled = if (isDarkMode) Color(0xFF64748B) else Color(0xFF94A3B8)
    val backdropColor = if (isDarkMode) Color(0xF5020509) else Color(0xF7F1F5F9)
    val deleteTint = if (isDarkMode) Color(0xFFFF6B81) else Color(0xFFE11D48)

    val strokeWidthDp = when (strokeThicknessIndex) {
        0 -> 3.dp
        2 -> 10.dp
        else -> 6.dp
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .padding(12.dp)
                .testTag("note_drawing_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neonHeaderGlass(breathAlpha = 0.92f, isDarkMode = isDarkMode, cornerRadius = 22.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoteIconTooltip(label = "Close", isDarkMode = isDarkMode) {
                        IconButton(onClick = { if (!isSaving) onDismiss() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close drawing pad",
                                tint = textPrimary
                            )
                        }
                    }
                    Text(
                        text = "Sketch",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    NoteIconTooltip(label = "Undo", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = {
                                if (completedStrokes.isNotEmpty()) {
                                    completedStrokes.removeAt(completedStrokes.lastIndex)
                                }
                            },
                            enabled = completedStrokes.isNotEmpty() && !isSaving
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo stroke",
                                tint = if (completedStrokes.isNotEmpty()) textPrimary else textDisabled
                            )
                        }
                    }
                    NoteIconTooltip(label = "Clear Sketch", isDarkMode = isDarkMode) {
                        IconButton(
                            onClick = { completedStrokes.clear() },
                            enabled = completedStrokes.isNotEmpty() && !isSaving
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear sketch",
                                tint = if (completedStrokes.isNotEmpty()) deleteTint else textDisabled
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 6.dp)
                            .neonGoldEmeraldButton(breathAlpha = 0.92f, cornerRadius = 16.dp)
                            .clickable(enabled = !isSaving) {
                                if (completedStrokes.isEmpty()) {
                                    Toast.makeText(context, "Draw something first", Toast.LENGTH_SHORT).show()
                                    return@clickable
                                }
                                isSaving = true
                                scope.launch {
                                    val path = NoteMediaHelper.saveSketchBitmap(
                                        context = context,
                                        strokes = completedStrokes.toList(),
                                        canvasWidthPx = canvasSize.width,
                                        canvasHeightPx = canvasSize.height,
                                        backgroundColor = canvasBg
                                    )
                                    isSaving = false
                                    if (path != null) {
                                        onSaveSketch(path)
                                    } else {
                                        Toast.makeText(context, "Failed to save sketch", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("note_drawing_save_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "Attach",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Drawing Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(canvasBg)
                        .border(1.2.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(selectedColor, isEraser, strokeThicknessIndex, canvasBg) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activePoints.clear()
                                        activePoints.add(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activePoints.add(change.position)
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            val widthPx = strokeWidthDp.toPx() * if (isEraser) 2.2f else 1f
                                            completedStrokes.add(
                                                NoteSketchStrokeData(
                                                    points = activePoints.toList(),
                                                    color = if (isEraser) canvasBg else selectedColor,
                                                    strokeWidthPx = widthPx
                                                )
                                            )
                                        }
                                        activePoints.clear()
                                    },
                                    onDragCancel = {
                                        activePoints.clear()
                                    }
                                )
                            }
                    ) {
                        fun drawStroke(points: List<Offset>, color: Color, widthPx: Float) {
                            if (points.isEmpty()) return
                            if (points.size == 1) {
                                drawCircle(color = color, radius = widthPx * 0.5f, center = points[0])
                                return
                            }
                            val path = Path().apply {
                                moveTo(points[0].x, points[0].y)
                                for (i in 1 until points.size) {
                                    val prev = points[i - 1]
                                    val curr = points[i]
                                    quadraticTo(
                                        prev.x,
                                        prev.y,
                                        (prev.x + curr.x) * 0.5f,
                                        (prev.y + curr.y) * 0.5f
                                    )
                                }
                                lineTo(points.last().x, points.last().y)
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        for (s in completedStrokes) {
                            drawStroke(s.points, s.color, s.strokeWidthPx)
                        }
                        if (activePoints.isNotEmpty()) {
                            val activeColor = if (isEraser) canvasBg else selectedColor
                            val activeW = strokeWidthDp.toPx() * if (isEraser) 2.2f else 1f
                            drawStroke(activePoints, activeColor, activeW)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Brush & Color Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neonSearchBarGlass(breathAlpha = 0.92f, isDarkMode = isDarkMode, cornerRadius = 22.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(paletteColors) { c ->
                            val selected = !isEraser && selectedColor == c
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) {
                                            if (isDarkMode) Color.White else Color(0xFF0F172A)
                                        } else {
                                            if (isDarkMode) Color.White.copy(alpha = 0.3f) else Color(0xFFCBD5E1)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        isEraser = false
                                        selectedColor = c
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    val checkTint = if (c == Color.White) Color.Black else Color.White
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected pen color",
                                        tint = checkTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("S" to 0, "M" to 1, "L" to 2).forEach { (label, idx) ->
                            val active = strokeThicknessIndex == idx
                            val pillBg = when {
                                active && isDarkMode -> accentColor.copy(alpha = 0.25f)
                                active && !isDarkMode -> accentColor.copy(alpha = 0.14f)
                                isDarkMode -> Color.White.copy(alpha = 0.08f)
                                else -> Color(0xFFF1F5F9)
                            }
                            val pillBorder = if (active) accentColor else if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .border(
                                        width = 1.dp,
                                        color = pillBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { strokeThicknessIndex = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active && !isDarkMode) accentColor else textPrimary
                                )
                            }
                        }

                        val eraserColor = if (isDarkMode) NeonCoral else NeonCoralLightText
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(FormatPillShape)
                                .background(
                                    when {
                                        isEraser && isDarkMode -> NeonCoral.copy(alpha = 0.25f)
                                        isEraser && !isDarkMode -> eraserColor.copy(alpha = 0.14f)
                                        isDarkMode -> Color.White.copy(alpha = 0.08f)
                                        else -> Color(0xFFF1F5F9)
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isEraser) eraserColor else if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1),
                                    shape = FormatPillShape
                                )
                                .clickable { isEraser = !isEraser }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Eraser",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isEraser) {
                                    if (isDarkMode) Color.White else eraserColor
                                } else {
                                    if (isDarkMode) Color(0xFFCBD5E1) else Color(0xFF334155)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
