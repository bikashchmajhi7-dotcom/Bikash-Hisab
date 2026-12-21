package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt
import com.example.data.preferences.LeaveBalanceQuotas
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceStatus
import com.example.data.preferences.SelfAttendanceStore
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.liquidGlassButton
import com.example.ui.theme.liquidGlassDialog
import com.example.ui.theme.liquidGlassInset
import com.example.ui.theme.liquidGlassPill
import com.example.ui.theme.liquidGlassTextFieldColors
import com.example.util.AppFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

internal val SaPresentGreen = Color(0xFF00B437)
internal val SaAbsentRed = Color(0xFFDF0B1B)
internal val SaHalfDayOrange = Color(0xFFF97316)
internal val SaWeeklyOffRed = Color(0xFFE01E2E)
internal val SaLeaveBlue = Color(0xFF2563EB)
internal val SaHolidayPurple = Color(0xFF9333EA)
internal val SaOtYellow = Color(0xFFCCFF00)
internal val SaSelectedBlueBorder = Color(0xFF2563EB)

private val SA_SUB_ISO_FMT_TL = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
private val SA_SUB_DISPLAY_FMT_TL = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy", Locale.US) }
private val SA_SUB_YM_FMT_TL = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM", Locale.US) }
private val SA_SUB_MONTH_YEAR_FMT_TL = ThreadLocal.withInitial { SimpleDateFormat("MMM yyyy", Locale.US) }
private val SA_SUB_WEEKDAY_SHORT = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
internal fun AnimatedDialogBox(
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 380f,
                visibilityThreshold = 0.0005f
            )
        )
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val p = progress.value
            alpha = p
            val s = 0.90f + 0.10f * p
            scaleX = s
            scaleY = s
            translationY = (1f - p) * 20f
        },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

internal fun shiftBadgeColor(shift: String): Color = when (shift.uppercase(Locale.US)) {
    "B" -> Color(0xFFFACC15) // Yellow B
    "G" -> Color.White       // White G
    "M" -> Color(0xFF67E8F9) // Cyan/Mint M
    "A" -> Color(0xFFFDE047)
    "C" -> Color(0xFFE9D5FF)
    "N" -> Color(0xFFBAE6FD)
    else -> Color.White
}

internal data class AttendancePeriodStats(
    val present: Int,
    val absent: Int,
    val halfDays: Int,
    val weeklyOff: Int,
    val leaves: Int = 0,
    val holidays: Int = 0,
    val otHours: Double,
    val otDays: Int
) {
    val effectiveAttended: Double get() = present + (halfDays * 0.5)
    val workingDays: Int get() = present + absent + halfDays
    val percentage: Double get() = if (workingDays > 0) (effectiveAttended / workingDays.toDouble()) * 100.0 else 0.0
}

internal fun computeStats(days: Collection<SelfAttendanceDay>): AttendancePeriodStats {
    var present = 0
    var absent = 0
    var halfDays = 0
    var weeklyOff = 0
    var leaves = 0
    var holidays = 0
    var otHours = 0.0
    var otDays = 0
    for (day in days) {
        when (day.status) {
            SelfAttendanceStatus.PRESENT -> present++
            SelfAttendanceStatus.ABSENT -> absent++
            SelfAttendanceStatus.HALF_DAY -> halfDays++
            SelfAttendanceStatus.WEEKLY_OFF -> weeklyOff++
            SelfAttendanceStatus.LEAVE -> leaves++
            SelfAttendanceStatus.HOLIDAY -> holidays++
        }
        if (day.otHours > 0.0) {
            otHours += day.otHours
            otDays++
        }
    }
    return AttendancePeriodStats(
        present = present,
        absent = absent,
        halfDays = halfDays,
        weeklyOff = weeklyOff,
        leaves = leaves,
        holidays = holidays,
        otHours = otHours,
        otDays = otDays
    )
}

internal fun formatHoursCompact(hours: Double): String {
    return if (hours == hours.toLong().toDouble()) {
        hours.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", hours)
    }
}

private enum class DayPopupPage {
    MAIN,
    OVERTIME,
    IN_OUT,
    SHIFT,
    WORK_MODE,
    MORE_OPTIONS,
    LEAVE_TYPE,
    NOTE,
    DAY_SUMMARY
}

/**
 * Exact floating dark context menu shown when touching any date cell on the calendar:
 * Present, Absent, Half Day, OverTime, In / Out time, Shift >, Work mode >, More Options >, Clear.
 */
@Composable
internal fun DateActionPopupOverlay(
    isoDate: String,
    existing: SelfAttendanceDay?,
    anchorRect: Rect? = null,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit,
    onSaveDay: (SelfAttendanceDay) -> Unit,
    onClearDay: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val popupSurface = if (isDarkMode) Color(0xFF131922).copy(alpha = 0.93f) else Color(0xFFFFFFFF).copy(alpha = 0.95f)
    val popupBorder = if (isDarkMode) Color.White.copy(alpha = 0.20f) else Color(0xFFCBD5E1)
    val selectedRowBg = if (isDarkMode) SaPresentGreen.copy(alpha = 0.16f) else Color(0xFFECFDF5)
    val otDisplayColor = if (isDarkMode) SaOtYellow else Color(0xFF047857)
    val blueActionText = if (isDarkMode) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val workModeTint = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF475569)
    val clearSquareBorder = if (isDarkMode) Color(0xFF64748B) else Color(0xFF94A3B8)

    var page by remember(isoDate) { mutableStateOf(DayPopupPage.MAIN) }
    var otHours by remember(isoDate, existing) { mutableDoubleStateOf(existing?.otHours ?: 0.0) }
    var inTimeText by remember(isoDate, existing) { mutableStateOf(existing?.inTime.orEmpty()) }
    var outTimeText by remember(isoDate, existing) { mutableStateOf(existing?.outTime.orEmpty()) }
    var noteText by remember(isoDate, existing) { mutableStateOf(existing?.note.orEmpty()) }

    fun baseDay(statusFallback: SelfAttendanceStatus = SelfAttendanceStatus.PRESENT): SelfAttendanceDay {
        return existing ?: SelfAttendanceDay(date = isoDate, status = statusFallback)
    }

    val readableDate = remember(isoDate) {
        try {
            val d = SA_SUB_ISO_FMT_TL.get()!!.parse(isoDate)
            if (d != null) SA_SUB_DISPLAY_FMT_TL.get()!!.format(d) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    val density = LocalDensity.current
    val marginPx = with(density) { 6.dp.toPx() }
    val topSafePx = WindowInsets.statusBars.getTop(density).toFloat() + marginPx
    val bottomSafePx = WindowInsets.navigationBars.getBottom(density).toFloat() + marginPx
    val estPopupWidthPx = with(density) { 212.dp.toPx() }
    val estPopupHeightPx = with(density) { 392.dp.toPx() }

    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    var popupSize by remember { mutableStateOf(IntSize.Zero) }

    val openProgress = remember(isoDate) { Animatable(0f) }
    LaunchedEffect(isoDate) {
        openProgress.snapTo(0f)
        openProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 420f,
                visibilityThreshold = 0.0005f
            )
        )
    }

    val rootW = overlaySize.width.toFloat()
    val rootH = overlaySize.height.toFloat()
    val popW = if (popupSize.width > 0) popupSize.width.toFloat() else estPopupWidthPx
    val popH = if (popupSize.height > 0) popupSize.height.toFloat() else estPopupHeightPx

    // Position the popup so one corner touches the tapped date cell without covering it
    var popupX = if (rootW > 0f) ((rootW - popW) / 2f).coerceAtLeast(marginPx) else 0f
    var popupY = if (rootH > 0f) ((rootH - popH) / 2f).coerceAtLeast(topSafePx) else 0f
    var pivotX = 0.5f
    var pivotY = 0.5f

    if (anchorRect != null && rootW > 0f && rootH > 0f) {
        val maxY = (rootH - bottomSafePx - popH).coerceAtLeast(topSafePx)
        val spaceRight = rootW - marginPx - anchorRect.right
        val spaceLeft = anchorRect.left - marginPx
        val spaceBelow = rootH - bottomSafePx - anchorRect.bottom
        val spaceAbove = anchorRect.top - topSafePx

        when {
            // Left-side cells: popup opens to the RIGHT, its left corner touching the cell's right edge
            spaceRight >= popW -> {
                popupX = anchorRect.right
                popupY = when {
                    anchorRect.top + popH <= rootH - bottomSafePx -> anchorRect.top
                    anchorRect.bottom - popH >= topSafePx -> anchorRect.bottom - popH
                    else -> anchorRect.top.coerceIn(topSafePx, maxY)
                }
                pivotX = 0f
                pivotY = ((anchorRect.center.y - popupY) / popH.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
            // Right-side cells: popup opens to the LEFT, its right corner touching the cell's left edge
            spaceLeft >= popW -> {
                popupX = anchorRect.left - popW
                popupY = when {
                    anchorRect.top + popH <= rootH - bottomSafePx -> anchorRect.top
                    anchorRect.bottom - popH >= topSafePx -> anchorRect.bottom - popH
                    else -> anchorRect.top.coerceIn(topSafePx, maxY)
                }
                pivotX = 1f
                pivotY = ((anchorRect.center.y - popupY) / popH.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
            // Center column (WED): open directly BELOW touching bottom corner so cell stays visible above
            spaceBelow >= popH -> {
                popupY = anchorRect.bottom
                val alignLeft = anchorRect.center.x <= rootW / 2f
                popupX = if (alignLeft) {
                    anchorRect.left.coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                } else {
                    (anchorRect.right - popW).coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                }
                pivotX = ((anchorRect.center.x - popupX) / popW.coerceAtLeast(1f)).coerceIn(0f, 1f)
                pivotY = 0f
            }
            // Center column near bottom: open directly ABOVE touching top corner so cell stays visible below
            spaceAbove >= popH -> {
                popupY = anchorRect.top - popH
                val alignLeft = anchorRect.center.x <= rootW / 2f
                popupX = if (alignLeft) {
                    anchorRect.left.coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                } else {
                    (anchorRect.right - popW).coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                }
                pivotX = ((anchorRect.center.x - popupX) / popW.coerceAtLeast(1f)).coerceIn(0f, 1f)
                pivotY = 1f
            }
            // Compact screen fallback: touch whichever side has more room
            else -> {
                val placeRight = spaceRight >= spaceLeft
                popupX = if (placeRight) {
                    anchorRect.right.coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                } else {
                    (anchorRect.left - popW).coerceIn(marginPx, (rootW - marginPx - popW).coerceAtLeast(marginPx))
                }
                popupY = anchorRect.top.coerceIn(topSafePx, maxY)
                pivotX = if (placeRight) 0f else 1f
                pivotY = ((anchorRect.center.y - popupY) / popH.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
        }
    }

    // Subtle full-screen scrim so calendar cells and the tapped blue-bordered date remain crystal clear
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = it }
            .background(Color.Black.copy(alpha = if (isDarkMode) 0.08f else 0.10f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = popupSurface,
            border = BorderStroke(1.dp, popupBorder),
            shadowElevation = if (isDarkMode) 14.dp else 10.dp,
            modifier = Modifier
                .offset { IntOffset(popupX.roundToInt(), popupY.roundToInt()) }
                .width(212.dp)
                .onSizeChanged { popupSize = it }
                .graphicsLayer {
                    val p = openProgress.value
                    val s = 0.88f + 0.12f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                    transformOrigin = TransformOrigin(pivotX, pivotY)
                }
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = 420f
                    )
                )
                .testTag("date_action_popup_menu")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    SaPresentGreen.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.03f),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    SaPresentGreen.copy(alpha = 0.07f),
                                    Color.Transparent,
                                    Color(0xFF38BDF8).copy(alpha = 0.04f)
                                )
                            }
                        )
                    )
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val toSub = targetState != DayPopupPage.MAIN
                    val enter = slideInHorizontally(
                        initialOffsetX = { if (toSub) it / 4 else -it / 4 },
                        animationSpec = tween(240, easing = AppSilkEase)
                    ) + fadeIn(tween(200, easing = AppSilkEase))
                    val exit = slideOutHorizontally(
                        targetOffsetX = { if (toSub) -it / 4 else it / 4 },
                        animationSpec = tween(190, easing = AppExitEase)
                    ) + fadeOut(tween(150, easing = AppExitEase))
                    enter.togetherWith(exit)
                },
                label = "date_popup_page"
            ) { currentPage ->
            Column(modifier = Modifier.fillMaxWidth()) {
            when (currentPage) {
                DayPopupPage.MAIN -> {
                    PopupMenuRow(
                        label = "Present",
                        leadingIcon = Icons.Default.Check,
                        leadingTint = Color(0xFF16A34A),
                        saColors = saColors,
                        onClick = {
                            onSaveDay(baseDay().copy(status = SelfAttendanceStatus.PRESENT))
                            onDismiss()
                        }
                    )
                    PopupMenuRow(
                        label = "Absent",
                        leadingIcon = Icons.Default.Close,
                        leadingTint = Color(0xFFDC2626),
                        saColors = saColors,
                        onClick = {
                            onSaveDay(baseDay().copy(status = SelfAttendanceStatus.ABSENT, otHours = 0.0, shift = ""))
                            onDismiss()
                        }
                    )
                    PopupMenuRow(
                        label = "Half Day",
                        leadingIcon = Icons.Outlined.CalendarToday,
                        leadingTint = SaHalfDayOrange,
                        saColors = saColors,
                        onClick = {
                            onSaveDay(baseDay().copy(status = SelfAttendanceStatus.HALF_DAY))
                            onDismiss()
                        }
                    )
                    PopupMenuRow(
                        label = "OverTime",
                        leadingIcon = Icons.Outlined.MoreTime,
                        leadingTint = Color(0xFF16A34A),
                        saColors = saColors,
                        onClick = { page = DayPopupPage.OVERTIME }
                    )
                    PopupMenuRow(
                        label = "In / Out time",
                        leadingIcon = Icons.Outlined.Schedule,
                        leadingTint = Color(0xFF2563EB),
                        saColors = saColors,
                        onClick = { page = DayPopupPage.IN_OUT }
                    )
                    PopupMenuRow(
                        label = "Shift",
                        leadingIcon = null,
                        showSubmenuArrow = true,
                        saColors = saColors,
                        onClick = { page = DayPopupPage.SHIFT }
                    )
                    PopupMenuRow(
                        label = "Work mode",
                        leadingIcon = Icons.Default.Work,
                        leadingTint = workModeTint,
                        showSubmenuArrow = true,
                        saColors = saColors,
                        onClick = { page = DayPopupPage.WORK_MODE }
                    )
                    PopupMenuRow(
                        label = "More Options",
                        leadingIcon = null,
                        showSubmenuArrow = true,
                        saColors = saColors,
                        onClick = { page = DayPopupPage.MORE_OPTIONS }
                    )
                    PopupMenuRow(
                        label = "Clear",
                        leadingIcon = null,
                        customLeadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .border(1.6.dp, clearSquareBorder, RoundedCornerShape(3.5.dp))
                            )
                        },
                        saColors = saColors,
                        onClick = {
                            onClearDay()
                            onDismiss()
                        }
                    )
                }

                DayPopupPage.OVERTIME -> {
                    SubmenuHeader(title = "OverTime ($readableDate)", saColors = saColors, onBack = { page = DayPopupPage.MAIN })
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { otHours = (otHours - 0.5).coerceAtLeast(0.0) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease OT", tint = saColors.textPrimary)
                            }
                            Text(
                                text = "${formatHoursCompact(otHours)} hrs",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (otHours > 0.0) otDisplayColor else saColors.textPrimary
                            )
                            IconButton(
                                onClick = { otHours = (otHours + 0.5).coerceAtMost(16.0) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase OT", tint = saColors.textPrimary)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1.0, 2.0, 3.0, 4.0).forEach { hrs ->
                                val active = otHours == hrs
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .liquidGlassPill(
                                            isDarkMode = isDarkMode,
                                            shape = RoundedCornerShape(8.dp),
                                            isSelected = active,
                                            accentColor = SaPresentGreen
                                        )
                                        .clickable { otHours = hrs },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${hrs.toInt()}h",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) otDisplayColor else saColors.textPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .liquidGlassPill(isDarkMode = isDarkMode, shape = RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSaveDay(baseDay().copy(otHours = 0.0))
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Clear OT", fontSize = 12.5.sp, color = saColors.textBody)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .liquidGlassButton(
                                        isDarkMode = isDarkMode,
                                        shape = RoundedCornerShape(8.dp),
                                        accentColor = SaPresentGreen
                                    )
                                    .clickable {
                                        val cur = baseDay()
                                        val nextStatus = if (otHours > 0.0 && (cur.status == SelfAttendanceStatus.ABSENT || cur.status == SelfAttendanceStatus.WEEKLY_OFF)) {
                                            SelfAttendanceStatus.PRESENT
                                        } else {
                                            cur.status
                                        }
                                        onSaveDay(cur.copy(status = nextStatus, otHours = otHours))
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Save", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042013))
                            }
                        }
                    }
                }

                DayPopupPage.IN_OUT -> {
                    SubmenuHeader(title = "In / Out time", saColors = saColors, onBack = { page = DayPopupPage.MAIN })
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inTimeText,
                                onValueChange = { inTimeText = it },
                                label = { Text("In Time", fontSize = 11.sp) },
                                placeholder = { Text("09:00", fontSize = 12.sp) },
                                singleLine = true,
                                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = Color(0xFF3B82F6)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .liquidGlassPill(isDarkMode = isDarkMode, shape = RoundedCornerShape(10.dp))
                                    .clickable { inTimeText = AppFormatters.getCurrentTime() }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Now", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = blueActionText)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = outTimeText,
                                onValueChange = { outTimeText = it },
                                label = { Text("Out Time", fontSize = 11.sp) },
                                placeholder = { Text("17:30", fontSize = 12.sp) },
                                singleLine = true,
                                colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = Color(0xFF3B82F6)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .liquidGlassPill(isDarkMode = isDarkMode, shape = RoundedCornerShape(10.dp))
                                    .clickable { outTimeText = AppFormatters.getCurrentTime() }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Now", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = blueActionText)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .liquidGlassPill(isDarkMode = isDarkMode, shape = RoundedCornerShape(10.dp))
                                    .clickable {
                                        existing?.let { onSaveDay(it.copy(inTime = "", outTime = "")) }
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Clear", fontSize = 12.5.sp, color = saColors.textBody)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(40.dp)
                                    .liquidGlassButton(
                                        isDarkMode = isDarkMode,
                                        shape = RoundedCornerShape(10.dp),
                                        accentColor = SaPresentGreen
                                    )
                                    .clickable {
                                        onSaveDay(
                                            baseDay().copy(
                                                inTime = inTimeText.trim(),
                                                outTime = outTimeText.trim()
                                            )
                                        )
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Save Time", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042013))
                            }
                        }
                    }
                }

                DayPopupPage.SHIFT -> {
                    SubmenuHeader(title = "Select Shift", saColors = saColors, onBack = { page = DayPopupPage.MAIN })
                    val shifts = listOf(
                        "M" to "Morning shift (M)",
                        "AF" to "Afternoon shift (AF)",
                        "N" to "Night shift (N)",
                        "G" to "General shift (G)",
                        "A" to "A shift",
                        "B" to "B shift",
                        "C" to "C shift"
                    )
                    shifts.forEach { (code, label) ->
                        val isSelected = existing?.shift.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(if (isSelected) selectedRowBg else Color.Transparent)
                                .clickable {
                                    val cur = baseDay()
                                    val nextStatus = if (cur.status == SelfAttendanceStatus.ABSENT || cur.status == SelfAttendanceStatus.WEEKLY_OFF) {
                                        SelfAttendanceStatus.PRESENT
                                    } else {
                                        cur.status
                                    }
                                    onSaveDay(cur.copy(status = nextStatus, shift = code))
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(SaPresentGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = code,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = shiftBadgeColor(code)
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                color = saColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = saColors.accentGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    PopupMenuRow(
                        label = "Clear Shift",
                        leadingIcon = Icons.Default.CheckBoxOutlineBlank,
                        leadingTint = saColors.textMuted,
                        saColors = saColors,
                        onClick = {
                            existing?.let { onSaveDay(it.copy(shift = "")) }
                            onDismiss()
                        }
                    )
                }

                DayPopupPage.WORK_MODE -> {
                    SubmenuHeader(title = "Work mode", saColors = saColors, onBack = { page = DayPopupPage.MAIN })
                    listOf("Office", "Work From Home", "On Site", "Hybrid", "Field").forEach { mode ->
                        val isSelected = existing?.workMode.equals(mode, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(if (isSelected) selectedRowBg else Color.Transparent)
                                .clickable {
                                    onSaveDay(baseDay().copy(workMode = mode))
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = mode,
                                fontSize = 15.sp,
                                color = saColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = saColors.accentGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    PopupMenuRow(
                        label = "Clear Work Mode",
                        leadingIcon = Icons.Default.CheckBoxOutlineBlank,
                        leadingTint = saColors.textMuted,
                        saColors = saColors,
                        onClick = {
                            existing?.let { onSaveDay(it.copy(workMode = "")) }
                            onDismiss()
                        }
                    )
                }

                DayPopupPage.MORE_OPTIONS -> {
                    SubmenuHeader(title = "More Options", saColors = saColors, onBack = { page = DayPopupPage.MAIN })
                    PopupMenuRow(
                        label = "Weekly Off",
                        leadingIcon = Icons.Default.EventBusy,
                        leadingTint = SaWeeklyOffRed,
                        saColors = saColors,
                        onClick = {
                            onSaveDay(baseDay().copy(status = SelfAttendanceStatus.WEEKLY_OFF, otHours = 0.0, shift = ""))
                            onDismiss()
                        }
                    )
                    PopupMenuRow(
                        label = "Leave",
                        leadingIcon = Icons.Default.CalendarToday,
                        leadingTint = SaLeaveBlue,
                        showSubmenuArrow = true,
                        saColors = saColors,
                        onClick = { page = DayPopupPage.LEAVE_TYPE }
                    )
                    PopupMenuRow(
                        label = "Holiday",
                        leadingIcon = Icons.Default.CalendarToday,
                        leadingTint = SaHolidayPurple,
                        saColors = saColors,
                        onClick = {
                            onSaveDay(baseDay().copy(status = SelfAttendanceStatus.HOLIDAY, otHours = 0.0, shift = "", leaveType = ""))
                            onDismiss()
                        }
                    )
                    PopupMenuRow(
                        label = "Add / Edit Note",
                        leadingIcon = Icons.Default.EditNote,
                        leadingTint = if (isDarkMode) Color(0xFFFACC15) else Color(0xFFD97706),
                        saColors = saColors,
                        onClick = { page = DayPopupPage.NOTE }
                    )
                    PopupMenuRow(
                        label = "Day Details",
                        leadingIcon = Icons.Default.Info,
                        leadingTint = if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7),
                        saColors = saColors,
                        onClick = { page = DayPopupPage.DAY_SUMMARY }
                    )
                }

                DayPopupPage.LEAVE_TYPE -> {
                    SubmenuHeader(title = "Select Leave Type", saColors = saColors, onBack = { page = DayPopupPage.MORE_OPTIONS })
                    val leaveTypes = listOf(
                        "PRIVILEGED" to "Privileged leave",
                        "CASUAL" to "Casual leave",
                        "SICK" to "Sick leave",
                        "OTHER" to "Other leave"
                    )
                    leaveTypes.forEach { (code, label) ->
                        val isSelected = existing?.status == SelfAttendanceStatus.LEAVE &&
                            existing.leaveType.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(if (isSelected) selectedRowBg else Color.Transparent)
                                .clickable {
                                    onSaveDay(
                                        baseDay().copy(
                                            status = SelfAttendanceStatus.LEAVE,
                                            otHours = 0.0,
                                            shift = "",
                                            leaveType = code
                                        )
                                    )
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                color = saColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = saColors.accentGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                DayPopupPage.NOTE -> {
                    SubmenuHeader(title = "Note ($readableDate)", saColors = saColors, onBack = { page = DayPopupPage.MORE_OPTIONS })
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            placeholder = { Text("Enter note...", fontSize = 12.sp) },
                            colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .liquidGlassButton(
                                    isDarkMode = isDarkMode,
                                    shape = RoundedCornerShape(10.dp),
                                    accentColor = SaPresentGreen
                                )
                                .clickable {
                                    onSaveDay(baseDay().copy(note = noteText.trim()))
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Save Note", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042013))
                        }
                    }
                }

                DayPopupPage.DAY_SUMMARY -> {
                    SubmenuHeader(title = readableDate, saColors = saColors, onBack = { page = DayPopupPage.MORE_OPTIONS })
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (existing == null) {
                            Text("No attendance recorded for this date.", fontSize = 13.sp, color = saColors.textSecondary)
                        } else {
                            Text("Status: ${existing.status.label}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = saColors.textPrimary)
                            if (existing.otHours > 0.0) {
                                Text("OverTime: ${formatHoursCompact(existing.otHours)} hrs", fontSize = 13.sp, color = otDisplayColor)
                            }
                            if (existing.shift.isNotBlank()) {
                                Text("Shift: ${existing.shift}", fontSize = 13.sp, color = saColors.textBody)
                            }
                            if (existing.workMode.isNotBlank()) {
                                Text("Work mode: ${existing.workMode}", fontSize = 13.sp, color = saColors.textBody)
                            }
                            if (existing.inTime.isNotBlank() || existing.outTime.isNotBlank()) {
                                Text(
                                    text = "In: ${existing.inTime.ifBlank { "--:--" }}  •  Out: ${existing.outTime.ifBlank { "--:--" }}",
                                    fontSize = 13.sp,
                                    color = blueActionText
                                )
                            }
                            if (existing.note.isNotBlank()) {
                                Text("Note: ${existing.note}", fontSize = 13.sp, color = saColors.textSecondary)
                            }
                        }
                    }
                }
            }
            }
            }
            }
            }
        }
    }
}

@Composable
private fun SubmenuHeader(
    title: String,
    saColors: SelfAttendanceThemeColors,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = saColors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = saColors.textPrimary
        )
    }
    HorizontalDivider(color = saColors.divider)
}

@Composable
private fun PopupMenuRow(
    label: String,
    leadingIcon: ImageVector?,
    leadingTint: Color = Color.White,
    customLeadingContent: (@Composable () -> Unit)? = null,
    showSubmenuArrow: Boolean = false,
    saColors: SelfAttendanceThemeColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(43.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (customLeadingContent != null) {
            Box(
                modifier = Modifier.size(20.dp),
                contentAlignment = Alignment.Center
            ) {
                customLeadingContent()
            }
            Spacer(modifier = Modifier.width(12.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }

        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            color = saColors.textPrimary,
            modifier = Modifier.weight(1f)
        )

        if (showSubmenuArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowRight,
                contentDescription = null,
                tint = saColors.textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Exact screenshot-matched More Info dialog:
 * Holidays & Weekly Off, Leave Attendance (Privileged/Casual/Sick/Other + LEAVE BALANCE),
 * and Shift Attendance (Morning/Afternoon/Night/General + custom shifts + Total shifts).
 */
@Composable
internal fun SelfAttendanceMoreInfoDialog(
    scopedDays: Collection<SelfAttendanceDay>,
    allDays: Collection<SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onAttendanceDataChanged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val context = LocalContext.current
    val store = remember(context) { SelfAttendanceStore(context) }
    var quotas by remember { mutableStateOf(store.loadLeaveQuotas()) }
    var showLeaveBalanceDialog by remember { mutableStateOf(false) }

    val breakdown = remember(scopedDays) { computeDetailedMoreInfo(scopedDays) }
    val allTimeUsed = remember(allDays) { computeDetailedMoreInfo(allDays) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedDialogBox {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 390.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Holidays & Weekly Off
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Holidays : ${breakdown.holidays}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Light,
                    color = saColors.textPrimary
                )
                Text(
                    text = "Weekly Off : ${breakdown.weeklyOff}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Light,
                    color = saColors.textPrimary
                )
            }

            HorizontalDivider(
                thickness = 0.8.dp,
                color = saColors.accentGreen.copy(alpha = 0.65f)
            )

            // Section 2: Leave Attendance
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Leave Attendance",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Normal,
                    color = saColors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    LeaveQuotaCell(
                        shortCode = "PL",
                        fullLabel = "Privileged leaves",
                        used = allTimeUsed.privilegedLeaves,
                        scopedCount = breakdown.privilegedLeaves,
                        quota = quotas.privileged,
                        bodyColor = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                    LeaveQuotaCell(
                        shortCode = "CL",
                        fullLabel = "Casual leaves",
                        used = allTimeUsed.casualLeaves,
                        scopedCount = breakdown.casualLeaves,
                        quota = quotas.casual,
                        bodyColor = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    LeaveQuotaCell(
                        shortCode = "SL",
                        fullLabel = "Sick leaves",
                        used = allTimeUsed.sickLeaves,
                        scopedCount = breakdown.sickLeaves,
                        quota = quotas.sick,
                        bodyColor = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                    LeaveQuotaCell(
                        shortCode = "OL",
                        fullLabel = "Other leaves",
                        used = allTimeUsed.otherLeaves,
                        scopedCount = breakdown.otherLeaves,
                        quota = quotas.other,
                        bodyColor = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total leaves : ${breakdown.totalLeaves}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = saColors.textPrimary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        saColors.pillTop,
                                        saColors.pillMid,
                                        saColors.pillBot
                                    )
                                )
                            )
                            .border(1.2.dp, saColors.accentGreen, RoundedCornerShape(7.dp))
                            .clickable { showLeaveBalanceDialog = true }
                            .padding(horizontal = 10.dp)
                            .testTag("self_attendance_leave_balance_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Leave Balance",
                            tint = saColors.accentGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "LEAVE BALANCE",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = saColors.pillText
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.9.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                SaPresentGreen.copy(alpha = 0.6f),
                                Color(0xFF6B7B3F).copy(alpha = 0.7f),
                                SaHalfDayOrange.copy(alpha = 0.7f)
                            )
                        )
                    )
            )

            // Section 3: Shift Attendance
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Shift Attendance",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Normal,
                    color = saColors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Morning shift : ${breakdown.morningShift}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Light,
                        color = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Afternoon shift : ${breakdown.afternoonShift}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Light,
                        color = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Night shift : ${breakdown.nightShift}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Light,
                        color = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "General shift : ${breakdown.generalShift}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Light,
                        color = saColors.textBody,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Dynamic custom shift rows (e.g. B shift : 2, A shift : 1, C shift : 1)
                breakdown.customShifts.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (code, count) ->
                            Text(
                                text = "$code shift : $count",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Light,
                                color = saColors.textBody,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Text(
                    text = "Total shifts : ${breakdown.totalShifts}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = saColors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp)
                )
            }
        }
        }
    }

    if (showLeaveBalanceDialog) {
        LeaveBalanceDialog(
            quotas = quotas,
            used = allTimeUsed,
            isDarkMode = isDarkMode,
            onUpdateQuotas = { next ->
                quotas = next
                store.saveLeaveQuotas(next)
                onAttendanceDataChanged()
            },
            onDismiss = { showLeaveBalanceDialog = false }
        )
    }
}

@Composable
private fun LeaveQuotaCell(
    shortCode: String,
    fullLabel: String,
    used: Int,
    scopedCount: Int,
    quota: Int,
    bodyColor: Color = Color(0xFFE5E7EB),
    modifier: Modifier = Modifier
) {
    if (quota > 0) {
        val left = (quota - used).coerceAtLeast(0)
        val tint = when {
            used > quota -> SaAbsentRed
            left == 0 -> SaHalfDayOrange
            else -> Color(0xFF15A946)
        }
        Text(
            text = "$shortCode : $used / $quota ($left left)",
            fontSize = 15.sp,
            fontWeight = FontWeight.Light,
            color = tint,
            modifier = modifier
        )
    } else {
        Text(
            text = "$fullLabel : $scopedCount",
            fontSize = 15.sp,
            fontWeight = FontWeight.Light,
            color = bodyColor,
            modifier = modifier
        )
    }
}

private data class MoreInfoBreakdown(
    val holidays: Int,
    val weeklyOff: Int,
    val privilegedLeaves: Int,
    val casualLeaves: Int,
    val sickLeaves: Int,
    val otherLeaves: Int,
    val morningShift: Int,
    val afternoonShift: Int,
    val nightShift: Int,
    val generalShift: Int,
    val customShifts: List<Pair<String, Int>>
) {
    val totalLeaves: Int get() = privilegedLeaves + casualLeaves + sickLeaves + otherLeaves
    val totalShifts: Int get() = morningShift + afternoonShift + nightShift + generalShift + customShifts.sumOf { it.second }
}

private fun computeDetailedMoreInfo(days: Collection<SelfAttendanceDay>): MoreInfoBreakdown {
    var holidays = 0
    var weeklyOff = 0
    var privileged = 0
    var casual = 0
    var sick = 0
    var other = 0
    var morning = 0
    var afternoon = 0
    var night = 0
    var general = 0
    val customMap = linkedMapOf<String, Int>()

    for (day in days) {
        when (day.status) {
            SelfAttendanceStatus.HOLIDAY -> holidays++
            SelfAttendanceStatus.WEEKLY_OFF -> weeklyOff++
            SelfAttendanceStatus.LEAVE -> {
                when (day.leaveType.uppercase(Locale.US)) {
                    "PRIVILEGED" -> privileged++
                    "CASUAL" -> casual++
                    "SICK" -> sick++
                    else -> other++
                }
            }
            else -> Unit
        }

        val s = day.shift.trim()
        if (s.isNotEmpty()) {
            when (s.uppercase(Locale.US)) {
                "M", "MORNING" -> morning++
                "AF", "AFTERNOON" -> afternoon++
                "N", "NIGHT" -> night++
                "G", "GENERAL" -> general++
                else -> {
                    val key = s.uppercase(Locale.US)
                    customMap[key] = (customMap[key] ?: 0) + 1
                }
            }
        }
    }

    return MoreInfoBreakdown(
        holidays = holidays,
        weeklyOff = weeklyOff,
        privilegedLeaves = privileged,
        casualLeaves = casual,
        sickLeaves = sick,
        otherLeaves = other,
        morningShift = morning,
        afternoonShift = afternoon,
        nightShift = night,
        generalShift = general,
        customShifts = customMap.entries.sortedBy { it.key }.map { it.key to it.value }
    )
}

@Composable
private fun LeaveBalanceDialog(
    quotas: LeaveBalanceQuotas,
    used: MoreInfoBreakdown,
    isDarkMode: Boolean = true,
    onUpdateQuotas: (LeaveBalanceQuotas) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    fun updateQuotas(next: LeaveBalanceQuotas) {
        onUpdateQuotas(next)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 370.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = saColors.accentGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Leave Balance",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = saColors.textPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = saColors.textSecondary)
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = saColors.accentGreen.copy(alpha = 0.5f))

            LeaveBalanceRow(
                label = "Privileged leaves",
                used = used.privilegedLeaves,
                total = quotas.privileged,
                saColors = saColors,
                onChangeTotal = { updateQuotas(quotas.copy(privileged = it)) }
            )
            LeaveBalanceRow(
                label = "Casual leaves",
                used = used.casualLeaves,
                total = quotas.casual,
                saColors = saColors,
                onChangeTotal = { updateQuotas(quotas.copy(casual = it)) }
            )
            LeaveBalanceRow(
                label = "Sick leaves",
                used = used.sickLeaves,
                total = quotas.sick,
                saColors = saColors,
                onChangeTotal = { updateQuotas(quotas.copy(sick = it)) }
            )
            LeaveBalanceRow(
                label = "Other leaves",
                used = used.otherLeaves,
                total = quotas.other,
                saColors = saColors,
                onChangeTotal = { updateQuotas(quotas.copy(other = it)) }
            )

            HorizontalDivider(thickness = 0.7.dp, color = saColors.divider)

            val totalQuota = quotas.privileged + quotas.casual + quotas.sick + quotas.other
            val totalRemaining = (totalQuota - used.totalLeaves).coerceAtLeast(0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Used: ${used.totalLeaves} / $totalQuota",
                    fontSize = 13.5.sp,
                    color = saColors.textBody
                )
                Text(
                    text = "Remaining: $totalRemaining",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.accentGreen
                )
            }
        }
    }
}

@Composable
private fun LeaveBalanceRow(
    label: String,
    used: Int,
    total: Int,
    saColors: SelfAttendanceThemeColors,
    onChangeTotal: (Int) -> Unit
) {
    val remaining = (total - used).coerceAtLeast(0)
    val stepperBg = if (saColors.isDarkMode) Color(0xFF2E323B) else Color(0xFFE2E8F0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassInset(saColors.isDarkMode, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = saColors.textPrimary)
            Text(
                text = "Used: $used  •  Left: $remaining",
                fontSize = 11.5.sp,
                color = saColors.accentGreen
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(stepperBg)
                    .clickable { if (total > 0) onChangeTotal(total - 1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = saColors.textPrimary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = total.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = saColors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(stepperBg)
                    .clickable { onChangeTotal(total + 1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase", tint = saColors.textPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
internal fun SelfAttendanceMonthlyTrendsDialog(
    title: String,
    monthLabel: String,
    monthStats: AttendancePeriodStats,
    allTimeStats: AttendancePeriodStats,
    allDays: Map<String, SelfAttendanceDay>,
    targetPercent: Int,
    isDarkMode: Boolean = true,
    onUpdateTargetPercent: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var targetSlider by remember(targetPercent) { mutableIntStateOf(targetPercent) }
    val monthlyBreakdown = remember(allDays) {
        allDays.values
            .groupBy { it.date.take(7) }
            .entries
            .sortedByDescending { it.key }
            .map { (ym, list) ->
                val formatted = try {
                    val d = SA_SUB_YM_FMT_TL.get()!!.parse(ym)
                    if (d != null) SA_SUB_MONTH_YEAR_FMT_TL.get()!!.format(d) else ym
                } catch (_: Exception) {
                    ym
                }
                formatted to computeStats(list)
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .liquidGlassDialog(isDarkMode = isDarkMode, shape = RoundedCornerShape(24.dp), accentTint = SaPresentGreen)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$title • More Info",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = saColors.textPrimary
                        )
                        Text(
                            text = "Monthly Trends & Detailed Breakdown",
                            fontSize = 12.sp,
                            color = saColors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = saColors.textPrimary)
                    }
                }

                SummaryBreakdownCard(heading = monthLabel, stats = monthStats, isDarkMode = isDarkMode, saColors = saColors)
                SummaryBreakdownCard(heading = "All Months Combined", stats = allTimeStats, isDarkMode = isDarkMode, saColors = saColors)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassInset(isDarkMode = isDarkMode, shape = RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target Attendance Goal",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = saColors.textPrimary
                        )
                        Text(
                            text = "$targetSlider%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = saColors.accentGreen
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(75, 80, 81, 85, 90).forEach { pct ->
                            val active = targetSlider == pct
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .liquidGlassPill(
                                        isDarkMode = isDarkMode,
                                        shape = RoundedCornerShape(10.dp),
                                        isSelected = active,
                                        accentColor = SaPresentGreen
                                    )
                                    .clickable {
                                        targetSlider = pct
                                        onUpdateTargetPercent(pct)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$pct%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) saColors.accentGreen else saColors.textPrimary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Monthly Trends",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary
                )
                if (monthlyBreakdown.isEmpty()) {
                    Text(
                        text = "No monthly attendance recorded yet.",
                        fontSize = 12.sp,
                        color = saColors.textSecondary
                    )
                } else {
                    monthlyBreakdown.forEach { (label, st) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassInset(isDarkMode = isDarkMode, shape = RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = saColors.textPrimary)
                                Text(
                                    text = String.format(Locale.US, "%.2f%%", st.percentage),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (st.percentage >= targetSlider) saColors.accentGreen else SaAbsentRed
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (st.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (st.percentage >= targetSlider) SaPresentGreen else SaAbsentRed,
                                trackColor = saColors.ringTrack
                            )
                            Text(
                                text = "P: ${st.present}  •  A: ${st.absent}  •  H: ${st.halfDays}  •  Off: ${st.weeklyOff}  •  OT: ${formatHoursCompact(st.otHours)}h",
                                fontSize = 11.sp,
                                color = saColors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBreakdownCard(
    heading: String,
    stats: AttendancePeriodStats,
    isDarkMode: Boolean,
    saColors: SelfAttendanceThemeColors
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassInset(isDarkMode = isDarkMode, shape = RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = heading, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = saColors.textPrimary)
            Text(
                text = String.format(Locale.US, "%.2f%%", stats.percentage),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = saColors.accentGreen
            )
        }
        Text(
            text = "Present: ${stats.present}   •   Absent: ${stats.absent}   •   Half Days: ${stats.halfDays}",
            fontSize = 12.sp,
            color = saColors.textBody
        )
        Text(
            text = "Weekly Off: ${stats.weeklyOff}   •   OT: ${formatHoursCompact(stats.otHours)} hrs (${stats.otDays} days)",
            fontSize = 12.sp,
            color = saColors.textSecondary
        )
    }
}

@Composable
internal fun MonthYearPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    isDarkMode: Boolean = true,
    onSelect: (year: Int, month: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var pickedYear by remember(currentYear) { mutableIntStateOf(currentYear) }
    val monthNames = remember {
        listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassDialog(isDarkMode = isDarkMode, shape = RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { pickedYear -= 1 },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Previous Year", tint = saColors.textPrimary)
                    }
                    Text(
                        text = pickedYear.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = saColors.textPrimary
                    )
                    IconButton(
                        onClick = { pickedYear += 1 },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Next Year", tint = saColors.textPrimary)
                    }
                }

                monthNames.chunked(3).forEachIndexed { rowIndex, rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMonths.forEachIndexed { colIndex, name ->
                            val monthIdx = rowIndex * 3 + colIndex
                            val isSelected = pickedYear == currentYear && monthIdx == currentMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .liquidGlassPill(
                                        isDarkMode = isDarkMode,
                                        shape = RoundedCornerShape(10.dp),
                                        isSelected = isSelected,
                                        accentColor = SaPresentGreen
                                    )
                                    .clickable {
                                        onSelect(pickedYear, monthIdx)
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) saColors.accentGreen else saColors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditAttendanceTitleDialog(
    currentTitle: String,
    isDarkMode: Boolean = true,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var text by remember(currentTitle) { mutableStateOf(currentTitle) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassDialog(isDarkMode = isDarkMode, shape = RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Edit Attendance Title",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("e.g., Attendance") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    colors = liquidGlassTextFieldColors(isDarkMode = isDarkMode, accentColor = SaPresentGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .liquidGlassPill(isDarkMode = isDarkMode, shape = RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold, color = saColors.textPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .liquidGlassButton(
                                isDarkMode = isDarkMode,
                                shape = RoundedCornerShape(12.dp),
                                accentColor = SaPresentGreen
                            )
                            .clickable {
                                onSave(text.trim().ifBlank { "Attendance" })
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color(0xFF042013))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomAttendanceRangeDialog(
    initialStartIso: String,
    initialEndIso: String,
    allDays: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onApply: (startIso: String, endIso: String) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    var startIso by remember(initialStartIso) { mutableStateOf(initialStartIso) }
    var endIso by remember(initialEndIso) { mutableStateOf(initialEndIso) }
    var pickingStart by remember { mutableStateOf(true) }

    val activeIso = if (pickingStart) startIso else endIso
    val parsedActive = remember(activeIso) {
        val parts = activeIso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
        y to m
    }
    var viewYear by remember { mutableIntStateOf(parsedActive.first) }
    var viewMonth by remember { mutableIntStateOf(parsedActive.second) }

    val rangeStart = if (startIso <= endIso) startIso else endIso
    val rangeEnd = if (startIso <= endIso) endIso else startIso

    val previewStats = remember(allDays, rangeStart, rangeEnd) {
        computeStats(allDays.filterKeys { it in rangeStart..rangeEnd }.values)
    }

    val monthTitle = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(viewYear, viewMonth, 1)
        }
        SA_SUB_MONTH_YEAR_FMT_TL.get()!!.format(cal.time).uppercase(Locale.US)
    }

    val dayCells = remember(viewYear, viewMonth) {
        val cal = Calendar.getInstance().apply {
            set(viewYear, viewMonth, 1)
        }
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val ymPrefix = "${viewYear.toString().padStart(4, '0')}-${(viewMonth + 1).toString().padStart(2, '0')}-"
        val cells = ArrayList<String?>(42)
        repeat(firstDow) { cells.add(null) }
        for (d in 1..maxDays) {
            cells.add("$ymPrefix${d.toString().padStart(2, '0')}")
        }
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    fun applyQuickDaysBack(daysBack: Int) {
        val endCal = Calendar.getInstance()
        val startCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -(daysBack - 1)) }
        startIso = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            startCal.get(Calendar.YEAR),
            startCal.get(Calendar.MONTH) + 1,
            startCal.get(Calendar.DAY_OF_MONTH)
        )
        endIso = String.format(
            Locale.US,
            "%04d-%02d-%02d",
            endCal.get(Calendar.YEAR),
            endCal.get(Calendar.MONTH) + 1,
            endCal.get(Calendar.DAY_OF_MONTH)
        )
        viewYear = endCal.get(Calendar.YEAR)
        viewMonth = endCal.get(Calendar.MONTH)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 380.dp)
                .liquidGlassDialog(isDarkMode, RoundedCornerShape(22.dp), accentTint = SaPresentGreen)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom Attendance",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = saColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // From / To Date selector tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (pickingStart) SaPresentGreen.copy(alpha = 0.16f) else saColors.insetBg)
                        .border(
                            width = 1.dp,
                            color = if (pickingStart) saColors.accentGreen else saColors.chipBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            pickingStart = true
                            val parts = startIso.split("-")
                            viewYear = parts.getOrNull(0)?.toIntOrNull() ?: viewYear
                            viewMonth = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "From Date",
                        fontSize = 10.sp,
                        color = if (pickingStart) saColors.accentGreen else saColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatCustomDateLabel(rangeStart),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = saColors.textPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!pickingStart) SaPresentGreen.copy(alpha = 0.16f) else saColors.insetBg)
                        .border(
                            width = 1.dp,
                            color = if (!pickingStart) saColors.accentGreen else saColors.chipBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            pickingStart = false
                            val parts = endIso.split("-")
                            viewYear = parts.getOrNull(0)?.toIntOrNull() ?: viewYear
                            viewMonth = ((parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "To Date",
                        fontSize = 10.sp,
                        color = if (!pickingStart) saColors.accentGreen else saColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatCustomDateLabel(rangeEnd),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = saColors.textPrimary
                    )
                }
            }

            // Quick presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(
                    "7D" to { applyQuickDaysBack(7) },
                    "15D" to { applyQuickDaysBack(15) },
                    "30D" to { applyQuickDaysBack(30) },
                    "Year" to {
                        val y = Calendar.getInstance().get(Calendar.YEAR)
                        startIso = String.format(Locale.US, "%04d-01-01", y)
                        endIso = String.format(Locale.US, "%04d-12-31", y)
                        viewYear = y
                    }
                )
                presets.forEach { (label, action) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(saColors.insetBg)
                            .border(0.8.dp, saColors.chipBorder, RoundedCornerShape(6.dp))
                            .clickable(onClick = action)
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = saColors.textBody
                        )
                    }
                }
            }

            // Month navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (viewMonth == 0) {
                            viewMonth = 11
                            viewYear--
                        } else {
                            viewMonth--
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = saColors.accentGreen
                    )
                }
                Text(
                    text = monthTitle,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary
                )
                IconButton(
                    onClick = {
                        if (viewMonth == 11) {
                            viewMonth = 0
                            viewYear++
                        } else {
                            viewMonth++
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = saColors.accentGreen
                    )
                }
            }

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                SA_SUB_WEEKDAY_SHORT.forEach { d ->
                    Text(
                        text = d,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = saColors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar grid
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                dayCells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        week.forEach { iso ->
                            if (iso == null) {
                                Spacer(modifier = Modifier.weight(1f).height(30.dp))
                            } else {
                                val dayNum = iso.substringAfterLast("-").toIntOrNull() ?: 0
                                val isEndpoint = iso == rangeStart || iso == rangeEnd
                                val inRange = iso in rangeStart..rangeEnd
                                val bg = when {
                                    isEndpoint -> SaPresentGreen
                                    inRange -> SaPresentGreen.copy(alpha = if (isDarkMode) 0.25f else 0.18f)
                                    else -> Color.Transparent
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bg)
                                        .clickable {
                                            if (pickingStart) {
                                                startIso = iso
                                                pickingStart = false
                                            } else {
                                                endIso = iso
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = if (isEndpoint) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isEndpoint) Color(0xFF042013) else saColors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live range stats summary strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(saColors.insetBg)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "P:${previewStats.present}  A:${previewStats.absent}  H:${previewStats.halfDays}  OT:${formatHoursCompact(previewStats.otHours)}h",
                    fontSize = 11.5.sp,
                    color = saColors.textBody
                )
                Text(
                    text = String.format(Locale.US, "%.1f%%", previewStats.percentage),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.accentGreen
                )
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(saColors.insetBg)
                        .border(0.8.dp, saColors.chipBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = saColors.textPrimary)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SaPresentGreen)
                        .clickable {
                            onApply(rangeStart, rangeEnd)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Apply", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042013))
                }
            }
        }
    }
}

private fun formatCustomDateLabel(isoDate: String): String {
    return try {
        val parsed = SA_SUB_ISO_FMT_TL.get()!!.parse(isoDate)
        if (parsed != null) SA_SUB_DISPLAY_FMT_TL.get()!!.format(parsed) else isoDate
    } catch (_: Exception) {
        isoDate
    }
}

