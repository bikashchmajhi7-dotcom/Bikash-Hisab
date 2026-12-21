package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.SalaryAdjustment
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceSettings
import com.example.data.preferences.SelfAttendanceStatus
import com.example.data.preferences.SelfAttendanceStore
import com.example.data.preferences.SelfAttendanceSubjectSummary
import com.example.ui.theme.AppExitEase
import com.example.ui.theme.AppSilkEase
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.appExpandPanelEnter
import com.example.ui.theme.appExpandPanelExit
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassDropdownBg
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val SA_PAGER_BASE_YEAR = 1970
private const val SA_PAGER_TOTAL_MONTHS = 2400
private val SaMonthShortUpper = arrayOf(
    "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
    "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
)

private fun saTwoDigits(value: Int): String = if (value < 10) "0$value" else value.toString()

private fun saMonthToPage(year: Int, monthZeroIndexed: Int): Int =
    ((year - SA_PAGER_BASE_YEAR) * 12 + monthZeroIndexed).coerceIn(0, SA_PAGER_TOTAL_MONTHS - 1)

private fun saPageToYearMonth(page: Int): Pair<Int, Int> {
    val clamped = page.coerceIn(0, SA_PAGER_TOTAL_MONTHS - 1)
    return (SA_PAGER_BASE_YEAR + clamped / 12) to (clamped % 12)
}

private val SelfAttendanceCircleBg = Color(0xFF1E232D)
private val SelfAttendanceGreenBand = Color(0xFF0FB652)
private val SaTopBarShape18 = RoundedCornerShape(18.dp)
private val SaYearPillShape10 = RoundedCornerShape(10.dp)
private val SaMonthPillShape12 = RoundedCornerShape(12.dp)
private val SaCalCardShape16 = RoundedCornerShape(16.dp)
private val SaHeroCardShape18 = RoundedCornerShape(18.dp)
private val SaRowShape6 = RoundedCornerShape(6.dp)
private val SaBadgeShape3 = RoundedCornerShape(3.dp)
private val SaMenuShape14 = RoundedCornerShape(14.dp)
private val SaWeekdayLabels = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

@Immutable
internal data class SelfAttendanceThemeColors(
    val isDarkMode: Boolean,
    val screenBg: Color,
    val topBarBg: Color,
    val cellEmptyBg: Color,
    val weeklyOffCellBg: Color,
    val gridBorder: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val dialogBg: Color,
    val dialogBorder: Color,
    val menuBg: Color,
    val scopeMenuBg: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val insetBg: Color,
    val textPrimary: Color,
    val textBody: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val ringTrack: Color,
    val pillTop: Color,
    val pillMid: Color,
    val pillBot: Color,
    val pillText: Color,
    val accentGreen: Color,
    val todayBorder: Color
)

internal fun selfAttendanceColors(isDarkMode: Boolean): SelfAttendanceThemeColors =
    if (isDarkMode) {
        SelfAttendanceThemeColors(
            isDarkMode = true,
            screenBg = Color(0xFF000000),
            topBarBg = Color(0xFF121316),
            cellEmptyBg = Color(0xFF000000),
            weeklyOffCellBg = Color(0xFF000000),
            gridBorder = Color(0xFF262A31),
            cardBg = Color(0xFF0A0B0E),
            cardBorder = Color(0xFF8E95A0),
            dialogBg = Color(0xFF17191E),
            dialogBorder = Color(0xFF8C929C),
            menuBg = Color(0xFF1E2024),
            scopeMenuBg = Color(0xFF26272A),
            chipBg = Color(0xFF181A1F),
            chipBorder = Color(0xFF4B5563),
            insetBg = Color(0xFF1B1E24),
            textPrimary = Color.White,
            textBody = Color(0xFFE5E7EB),
            textSecondary = Color(0xFF9CA3AF),
            textMuted = Color(0xFFA1A6AF),
            divider = Color.White.copy(alpha = 0.08f),
            ringTrack = Color(0xFF5A606B),
            pillTop = Color(0xFF7B818B),
            pillMid = Color(0xFF3E434B),
            pillBot = Color(0xFF20242A),
            pillText = Color.White,
            accentGreen = SaPresentGreen,
            todayBorder = Color.White
        )
    } else {
        SelfAttendanceThemeColors(
            isDarkMode = false,
            screenBg = Color(0xFFFFFFFF),
            topBarBg = Color(0xFFFFFFFF),
            cellEmptyBg = Color(0xFFFFFFFF),
            weeklyOffCellBg = Color(0xFFF8FAFC),
            gridBorder = Color(0xFFDDE5EE),
            cardBg = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFCBD5E1),
            dialogBg = Color(0xFFFFFFFF),
            dialogBorder = Color(0xFFCBD5E1),
            menuBg = Color(0xFFFFFFFF),
            scopeMenuBg = Color(0xFFFFFFFF),
            chipBg = Color(0xFFF1F5F9),
            chipBorder = Color(0xFFCBD5E1),
            insetBg = Color(0xFFF1F5F9),
            textPrimary = Color(0xFF0F172A),
            textBody = Color(0xFF1E293B),
            textSecondary = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            divider = Color(0xFFE2E8F0),
            ringTrack = Color(0xFFE2E8F0),
            pillTop = Color(0xFFFFFFFF),
            pillMid = Color(0xFFF8FAFC),
            pillBot = Color(0xFFE2E8F0),
            pillText = Color(0xFF0F172A),
            accentGreen = Color(0xFF058A34),
            todayBorder = Color(0xFF0F172A)
        )
    }

private enum class AttendanceSummaryScope {
    THIS_MONTH,
    ALL_MONTHS,
    CUSTOM
}

/**
 * Compact circular Self Attendance icon matching the uploaded launcher icon:
 * dark charcoal circle, bold white geometric "A", and green bottom arc band.
 */
@Composable
fun SelfAttendanceBadgeIcon(
    size: Dp = 26.dp,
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
                    val bgBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF252B36),
                            SelfAttendanceCircleBg,
                            Color(0xFF171B23)
                        ),
                        endY = h.coerceAtLeast(1f)
                    )
                    val bandTop = h * 0.755f
                    val bandBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF14C25A),
                            SelfAttendanceGreenBand,
                            Color(0xFF0B9E45)
                        ),
                        startY = bandTop,
                        endY = h.coerceAtLeast(1f)
                    )
                    val bandTopLeft = Offset(0f, bandTop)
                    val bandSize = Size(w, h - bandTop)
                    val outerA = Path().apply {
                        moveTo(w * 0.425f, h * 0.135f)
                        lineTo(w * 0.575f, h * 0.135f)
                        lineTo(w * 0.775f, h * 0.655f)
                        lineTo(w * 0.630f, h * 0.655f)
                        lineTo(w * 0.582f, h * 0.525f)
                        lineTo(w * 0.418f, h * 0.525f)
                        lineTo(w * 0.370f, h * 0.655f)
                        lineTo(w * 0.225f, h * 0.655f)
                        close()
                    }
                    val counterA = Path().apply {
                        moveTo(w * 0.500f, h * 0.260f)
                        lineTo(w * 0.556f, h * 0.425f)
                        lineTo(w * 0.444f, h * 0.425f)
                        close()
                    }
                    val glossH = h * 0.36f
                    val glossSize = Size(w, glossH)
                    val glossBrush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                        startY = 0f,
                        endY = glossH.coerceAtLeast(1f)
                    )
                    onDrawBehind {
                        drawRect(brush = bgBrush)
                        drawRect(brush = bandBrush, topLeft = bandTopLeft, size = bandSize)
                        drawPath(path = outerA, color = Color.White)
                        drawPath(path = counterA, color = SelfAttendanceCircleBg)
                        drawRect(brush = glossBrush, size = glossSize)
                    }
                }
        )
    }
}

/**
 * Full-screen native Self Attendance screen matching the uploaded Self Attendance UI.
 */
@Composable
fun SelfAttendanceScreen(
    days: Map<String, SelfAttendanceDay>,
    settings: SelfAttendanceSettings,
    subjects: List<SelfAttendanceSubjectSummary> = emptyList(),
    isDarkMode: Boolean = true,
    isCloudAutoBackupEnabled: Boolean = false,
    isAutoBackingUp: Boolean = false,
    onBack: () -> Unit,
    onSaveDay: (SelfAttendanceDay) -> Unit,
    onClearDay: (date: String) -> Unit,
    onClearMonth: (yearMonthPrefix: String) -> Unit,
    onClearAll: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateTargetPercent: (Int) -> Unit,
    onAddSubject: (title: String, targetPercent: Int) -> Unit = { _, _ -> },
    onSwitchSubject: (subjectId: String) -> Unit = {},
    onDeleteSubject: (subjectId: String) -> Unit = {},
    onAttendanceDataChanged: () -> Unit = {},
    attendanceRevision: Int = 0,
    onOpenAiFriend: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val todayIso = remember { AppFormatters.getTodayDate() }
    val initCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }
    val pagerState = rememberPagerState(
        initialPage = remember { saMonthToPage(initCal.get(Calendar.YEAR), initCal.get(Calendar.MONTH)) },
        pageCount = { SA_PAGER_TOTAL_MONTHS }
    )
    val pagerScope = rememberCoroutineScope()
    val calendarTextMeasurer = rememberTextMeasurer(cacheSize = 96)

    val pagerMonthSpring = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 380f,
            visibilityThreshold = 0.001f
        )
    }

    // Defer heavy summary stats & screen-level recomposition until pager settles so drag/fling never hitches
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val (y, m) = saPageToYearMonth(page)
                if (y != displayYear || m != displayMonth) {
                    displayYear = y
                    displayMonth = m
                }
            }
    }

    fun navigateToMonth(year: Int, monthZeroIndexed: Int, animate: Boolean = true) {
        val targetPage = saMonthToPage(year, monthZeroIndexed)
        if (!animate) {
            displayYear = year
            displayMonth = monthZeroIndexed
        }
        if (pagerState.currentPage != targetPage || pagerState.isScrollInProgress) {
            pagerScope.launch {
                if (animate && abs(targetPage - pagerState.currentPage) <= 3) {
                    pagerState.animateScrollToPage(
                        page = targetPage,
                        animationSpec = pagerMonthSpring
                    )
                } else {
                    pagerState.scrollToPage(targetPage)
                }
            }
        }
    }

    fun stepMonth(delta: Int) {
        val basePage = if (pagerState.isScrollInProgress) pagerState.targetPage else pagerState.currentPage
        val nextPage = (basePage + delta).coerceIn(0, SA_PAGER_TOTAL_MONTHS - 1)
        pagerScope.launch {
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = pagerMonthSpring
            )
        }
    }

    val context = LocalContext.current
    val attendanceStore = remember(context) { SelfAttendanceStore(context) }

    var editingDate by remember { mutableStateOf<String?>(null) }
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var calendarGridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var editingAnchorRect by remember { mutableStateOf<Rect?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }
    var showYearView by remember { mutableStateOf(false) }
    var showMoreInfo by remember { mutableStateOf(false) }
    var showMonthlyTrends by remember { mutableStateOf(false) }
    var showTitleDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var hideInsights by remember { mutableStateOf(attendanceStore.loadHideInsights()) }
    LaunchedEffect(days, settings, attendanceRevision) {
        hideInsights = attendanceStore.loadHideInsights()
    }
    var showAddSubject by remember { mutableStateOf(false) }
    var showCalculateSalary by remember { mutableStateOf(false) }
    var showSalaryRules by remember { mutableStateOf(false) }
    var showAdvances by remember { mutableStateOf(false) }
    var showReports by remember { mutableStateOf(false) }
    var showSearchAttendance by remember { mutableStateOf(false) }
    var showSearchNotes by remember { mutableStateOf(false) }
    var showHelpColours by remember { mutableStateOf(false) }
    var summaryScope by remember { mutableStateOf(AttendanceSummaryScope.THIS_MONTH) }
    var showScopeMenu by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var customStartDate by remember {
        mutableStateOf(
            String.format(Locale.US, "%04d-%02d-01", initCal.get(Calendar.YEAR), initCal.get(Calendar.MONTH) + 1)
        )
    }
    var customEndDate by remember { mutableStateOf(todayIso) }

    fun computeCellAnchorRect(col: Int, row: Int): Rect? {
        val coords = calendarGridCoords ?: return null
        if (!coords.isAttached) return null
        val pos = coords.positionInWindow() - rootOriginInWindow
        val cellW = coords.size.width / 7f
        val cellH = coords.size.height / 6f
        val left = pos.x + col * cellW
        val top = pos.y + row * cellH
        return Rect(
            left = left,
            top = top,
            right = left + cellW,
            bottom = top + cellH
        )
    }

    fun computeAnchorRect(iso: String): Rect? {
        val parts = iso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val m = parts.getOrNull(1)?.toIntOrNull()?.minus(1) ?: return null
        val d = parts.getOrNull(2)?.toIntOrNull() ?: return null
        if (m !in 0..11) return null
        val offset = AppFormatters.dayOfWeekSun0(y, m + 1, 1)
        val idx = (offset + d - 1).coerceIn(0, 41)
        return computeCellAnchorRect(idx % 7, idx / 7)
    }

    fun jumpToIsoDate(iso: String) {
        val parts = iso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()?.minus(1)
        if (y != null && m != null && m in 0..11) {
            navigateToMonth(y, m, animate = false)
            editingAnchorRect = computeAnchorRect(iso)
            editingDate = iso
        }
    }

    BackHandler {
        when {
            showYearView -> showYearView = false
            editingDate != null -> editingDate = null
            showAddSubject -> showAddSubject = false
            showCalculateSalary -> showCalculateSalary = false
            showSalaryRules -> showSalaryRules = false
            showAdvances -> showAdvances = false
            showReports -> showReports = false
            showSearchAttendance -> showSearchAttendance = false
            showSearchNotes -> showSearchNotes = false
            showHelpColours -> showHelpColours = false
            showCustomRangeDialog -> showCustomRangeDialog = false
            showMoreInfo -> showMoreInfo = false
            showMonthlyTrends -> showMonthlyTrends = false
            showMonthPicker -> showMonthPicker = false
            showTitleDialog -> showTitleDialog = false
            else -> onBack()
        }
    }

    val monthPrefix = remember(displayYear, displayMonth) {
        "$displayYear-${saTwoDigits(displayMonth + 1)}-"
    }
    val prevMonthPrefix = remember(displayYear, displayMonth) {
        val prevY = if (displayMonth == 0) displayYear - 1 else displayYear
        val prevM = if (displayMonth == 0) 11 else displayMonth - 1
        "$prevY-${saTwoDigits(prevM + 1)}-"
    }
    val monthHeaderLabel = remember(displayYear, displayMonth) {
        "${SaMonthShortUpper[displayMonth]} $displayYear"
    }

    val allTimeStats = remember(days) { computeStats(days.values) }
    val attendanceSummaryBundle = remember(days, monthPrefix, prevMonthPrefix) {
        val mDays = ArrayList<SelfAttendanceDay>(31)
        val pDays = ArrayList<SelfAttendanceDay>(31)
        for (day in days.values) {
            if (day.date.startsWith(monthPrefix)) mDays.add(day)
            if (day.date.startsWith(prevMonthPrefix)) pDays.add(day)
        }
        Triple(
            mDays,
            computeStats(mDays),
            computeStats(pDays)
        )
    }
    val monthDays = attendanceSummaryBundle.first
    val monthStats = attendanceSummaryBundle.second
    val prevMonthStats = attendanceSummaryBundle.third
    val customBundle = remember(days, customStartDate, customEndDate) {
        val start = if (customStartDate <= customEndDate) customStartDate else customEndDate
        val end = if (customStartDate <= customEndDate) customEndDate else customStartDate
        val cDays = ArrayList<SelfAttendanceDay>()
        for (day in days.values) {
            if (day.date in start..end) cDays.add(day)
        }
        cDays to computeStats(cDays)
    }
    val customDays = customBundle.first
    val customStats = customBundle.second

    val activeScopeDays = when (summaryScope) {
        AttendanceSummaryScope.THIS_MONTH -> monthDays
        AttendanceSummaryScope.ALL_MONTHS -> days.values
        AttendanceSummaryScope.CUSTOM -> customDays
    }
    val activeStats = when (summaryScope) {
        AttendanceSummaryScope.THIS_MONTH -> monthStats
        AttendanceSummaryScope.ALL_MONTHS -> allTimeStats
        AttendanceSummaryScope.CUSTOM -> customStats
    }
    val ringPercentInt = activeStats.percentage.roundToInt().coerceIn(0, 100)
    val scopeTitleLabel = remember(summaryScope, customStartDate, customEndDate) {
        when (summaryScope) {
            AttendanceSummaryScope.THIS_MONTH -> "Attendance for this month"
            AttendanceSummaryScope.ALL_MONTHS -> "Attendance for all months"
            AttendanceSummaryScope.CUSTOM -> {
                val startShort = formatShortDayMonth(customStartDate)
                val endShort = formatShortDayMonth(customEndDate)
                "Custom ($startShort - $endShort)"
            }
        }
    }

    val vsLastMonthText = remember(monthStats, prevMonthStats) {
        if (prevMonthStats.workingDays == 0 && prevMonthStats.otHours <= 0.0) {
            "vs last month: no data"
        } else {
            val pDiff = monthStats.present - prevMonthStats.present
            val aDiff = monthStats.absent - prevMonthStats.absent
            val otDiff = monthStats.otHours - prevMonthStats.otHours
            val pStr = if (pDiff >= 0) "+$pDiff" else "$pDiff"
            val aStr = if (aDiff >= 0) "+$aDiff" else "$aDiff"
            val otAbs = formatHoursCompact(abs(otDiff))
            val otStr = if (otDiff >= 0.0) "+$otAbs" else "-$otAbs"
            "vs last month: $pStr present · $aStr absent · $otStr hrs OT"
        }
    }

    val allMonthsAdvice = remember(allTimeStats, settings.targetPercent) {
        buildAllMonthsAdvice(allTimeStats, settings.targetPercent)
    }

    LiquidGlassBackdrop(
        isDarkMode = isDarkMode,
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
            .onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                if (pos != rootOriginInWindow) {
                    rootOriginInWindow = pos
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Floating Liquid Glass Top Bar (<-  TATA STEEL  [ 📅 2026 ]  ⋮)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .liquidGlassCard(
                        isDarkMode = isDarkMode,
                        shape = SaTopBarShape18,
                        accentTint = SaPresentGreen,
                        elevation = if (isDarkMode) 8.dp else 5.dp
                    )
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("self_attendance_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = saColors.textPrimary
                    )
                }

                Text(
                    text = settings.title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showTitleDialog = true }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )

                if (isCloudAutoBackupEnabled) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(26.dp)
                            .testTag("self_attendance_sync_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isAutoBackingUp) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = saColors.accentGreen
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Auto-backup synced",
                                tint = saColors.accentGreen.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // [ 📅 2026 ] Year View Liquid Glass pill
                Row(
                    modifier = Modifier
                        .liquidGlassPill(
                            isDarkMode = isDarkMode,
                            shape = SaYearPillShape10,
                            isSelected = false,
                            accentColor = SaPresentGreen
                        )
                        .clickable { showYearView = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("self_attendance_year_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = "Year View",
                        tint = saColors.accentGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    SelfAttendanceTargetYearText(
                        pagerState = pagerState,
                        color = saColors.textPrimary
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("self_attendance_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = saColors.textPrimary
                        )
                    }

                    if (showOverflowMenu) {
                        SelfAttendanceOverflowMenu(
                            expanded = true,
                            hideInsights = hideInsights,
                            isDarkMode = isDarkMode,
                            onDismiss = { showOverflowMenu = false },
                            onAddSubject = { showAddSubject = true },
                            onCalculateSalary = { showCalculateSalary = true },
                            onSalaryRules = { showSalaryRules = true },
                            onAdvancesPayments = { showAdvances = true },
                            onOpenReports = { showReports = true },
                            onToggleInsights = {
                                val next = !hideInsights
                                hideInsights = next
                                attendanceStore.saveHideInsights(next)
                                onAttendanceDataChanged()
                            },
                            onSearchAttendance = { showSearchAttendance = true },
                            onSearchNotes = { showSearchNotes = true },
                            onHelpColours = { showHelpColours = true }
                        )
                    }
                }
            }

            // Main Calendar + Summary Card (LazyColumn for silky 90Hz/120Hz scrolling)
            @OptIn(ExperimentalFoundationApi::class)
            val attendanceListState = rememberLazyListState(
                prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
            )
            LazyColumn(
                state = attendanceListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                // 2. Month Switcher Row: [ < PREV ]   DEC 2026 ▾   [ NEXT > ]
                item(key = "sa_month_switcher", contentType = "sa_month_switcher") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlossyGreenPillButton(
                        onClick = { stepMonth(-1) },
                        saColors = saColors,
                        modifier = Modifier
                            .width(102.dp)
                            .height(32.dp)
                            .testTag("self_attendance_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous Month",
                            tint = saColors.accentGreen,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PREV",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = saColors.pillText
                        )
                    }

                    Row(
                        modifier = Modifier
                            .width(154.dp)
                            .liquidGlassPill(
                                isDarkMode = isDarkMode,
                                shape = SaMonthPillShape12,
                                isSelected = false,
                                accentColor = SaPresentGreen
                            )
                            .clip(SaMonthPillShape12)
                            .clickable { showMonthPicker = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clipToBounds()
                                .graphicsLayer(),
                            contentAlignment = Alignment.Center
                        ) {
                            SelfAttendanceTargetMonthLabel(
                                pagerState = pagerState,
                                textColor = saColors.textPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Pick Month",
                            tint = saColors.accentGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    GlossyGreenPillButton(
                        onClick = { stepMonth(1) },
                        saColors = saColors,
                        modifier = Modifier
                            .width(102.dp)
                            .height(32.dp)
                            .testTag("self_attendance_next_btn")
                    ) {
                        Text(
                            text = "NEXT",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = saColors.pillText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next Month",
                            tint = saColors.accentGreen,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                }

                // 3. Weekday Header Row
                item(key = "sa_weekday_header", contentType = "sa_weekday_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    SaWeekdayLabels.forEach { day ->
                        Text(
                            text = day,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = saColors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                }

                // 4. Full 6-Row x 7-Column Calendar Grid (stationary glass card + GPU-cached single-leaf HorizontalPager)
                item(key = "sa_calendar_grid", contentType = "sa_calendar_grid") {
                val pagerSnapSpring = remember {
                    spring<Float>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 380f,
                        visibilityThreshold = 0.001f
                    )
                }
                val calendarPagerFling = PagerDefaults.flingBehavior(
                    state = pagerState,
                    pagerSnapDistance = PagerSnapDistance.atMost(1),
                    snapPositionalThreshold = 0.22f,
                    snapAnimationSpec = pagerSnapSpring
                )
                val onTapCalendarCell = remember {
                    { iso: String, col: Int, row: Int ->
                        editingAnchorRect = computeCellAnchorRect(col, row)
                        editingDate = iso
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(336.dp)
                        .onGloballyPositioned { coords ->
                            calendarGridCoords = coords
                        }
                        .graphicsLayer()
                        .liquidGlassCard(
                            isDarkMode = isDarkMode,
                            shape = SaCalCardShape16,
                            elevation = if (isDarkMode) 10.dp else 6.dp,
                            clipContent = true
                        )
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 2,
                        pageSpacing = 6.dp,
                        flingBehavior = calendarPagerFling,
                        key = { it },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val (pageYear, pageMonth) = remember(page) { saPageToYearMonth(page) }
                        val ymPrefix = remember(pageYear, pageMonth) { "$pageYear-${saTwoDigits(pageMonth + 1)}-" }
                        val pageTodayIso = remember(todayIso, ymPrefix) {
                            todayIso.takeIf { it.startsWith(ymPrefix) }
                        }
                        val pageEditingDate = editingDate?.takeIf { it.startsWith(ymPrefix) }

                        SaCalendarMonthPage(
                            pageYear = pageYear,
                            pageMonth = pageMonth,
                            days = days,
                            todayIso = pageTodayIso,
                            editingDate = pageEditingDate,
                            isDarkMode = isDarkMode,
                            saColors = saColors,
                            textMeasurer = calendarTextMeasurer,
                            onTapCell = onTapCalendarCell
                        )
                    }
                }
                }

                // 5. Liquid Glass Bottom Monthly Summary Hero Card
                item(key = "sa_summary_card", contentType = "sa_summary_card") {
                Spacer(modifier = Modifier.height(7.dp))
                val animatedRingFractionState = animateFloatAsState(
                    targetValue = (activeStats.percentage / 100.0).toFloat().coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 460, easing = AppSilkEase),
                    label = "attendance_ring_sweep"
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .liquidGlassHeroCard(
                            isDarkMode = isDarkMode,
                            shape = SaHeroCardShape18,
                            accentTint = SaPresentGreen
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AnimatedVisibility(
                        visible = !hideInsights,
                        enter = appExpandPanelEnter(),
                        exit = appExpandPanelExit()
                    ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Top Row: Circular % Ring + Monthly trends › + vs last month
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SaRowShape6)
                            .clickable { showMonthlyTrends = true }
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithCache {
                                        val strokePx = 3.2.dp.toPx()
                                        val inset = strokePx / 2f + 1.dp.toPx()
                                        val arcSize = Size(
                                            width = (size.width - inset * 2f).coerceAtLeast(1f),
                                            height = (size.height - inset * 2f).coerceAtLeast(1f)
                                        )
                                        val topLeft = Offset(inset, inset)
                                        val trackStroke = Stroke(width = strokePx)
                                        val sweepStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        val trackColor = saColors.ringTrack
                                        onDrawBehind {
                                            drawArc(
                                                color = trackColor,
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = trackStroke
                                            )
                                            drawArc(
                                                color = SaPresentGreen,
                                                startAngle = -90f,
                                                sweepAngle = animatedRingFractionState.value * 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = sweepStroke
                                            )
                                        }
                                    }
                            )
                            Text(
                                text = "$ringPercentInt%",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = saColors.textPrimary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.5.dp)
                                        .background(if (isDarkMode) Color.White else Color(0xFFDBEAFE), SaBadgeShape3),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BarChart,
                                        contentDescription = null,
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                }
                                Text(
                                    text = "Monthly trends ›",
                                    fontSize = 12.8.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = saColors.textPrimary
                                )
                            }
                            Text(
                                text = vsLastMonthText,
                                fontSize = 10.2.sp,
                                lineHeight = 13.sp,
                                color = saColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = saColors.divider
                    )
                    }
                    }

                    // Section Title + Green-Bordered Dropdown Menu Trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showScopeMenu = true }
                            .testTag("self_attendance_scope_row"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = scopeTitleLabel,
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal,
                            color = saColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box {
                            GlossyGreenPillButton(
                                onClick = { showScopeMenu = true },
                                saColors = saColors,
                                modifier = Modifier
                                    .size(width = 24.dp, height = 20.dp)
                                    .testTag("self_attendance_scope_dropdown_btn"),
                                cornerRadius = 4.5.dp,
                                horizontalPadding = 1.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select attendance period",
                                    tint = saColors.pillText,
                                    modifier = Modifier.size(15.5.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showScopeMenu,
                                onDismissRequest = { showScopeMenu = false },
                                offset = DpOffset(x = (-100).dp, y = 4.dp),
                                shape = SaMenuShape14,
                                containerColor = liquidGlassDropdownBg(isDarkMode),
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .widthIn(min = 205.dp)
                                    .border(
                                        0.9.dp,
                                        if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color(0xFFCBD5E1),
                                        SaMenuShape14
                                    )
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "This month",
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = saColors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        summaryScope = AttendanceSummaryScope.THIS_MONTH
                                        showScopeMenu = false
                                    },
                                    modifier = Modifier.testTag("self_attendance_scope_this_month")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "All months",
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = saColors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        summaryScope = AttendanceSummaryScope.ALL_MONTHS
                                        showScopeMenu = false
                                    },
                                    modifier = Modifier.testTag("self_attendance_scope_all_months")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Custom attendance",
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = saColors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        showScopeMenu = false
                                        showCustomRangeDialog = true
                                    },
                                    modifier = Modifier.testTag("self_attendance_scope_custom")
                                )
                            }
                        }
                    }

                    // 2x2 Stats Grid: Present / Absent, Half Days / OT
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatSquareItem(
                                color = SaPresentGreen,
                                text = "Present : ${activeStats.present}",
                                textColor = saColors.textBody,
                                modifier = Modifier.weight(1f)
                            )
                            StatSquareItem(
                                color = SaAbsentRed,
                                text = "Absent : ${activeStats.absent}",
                                textColor = saColors.textBody,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatSquareItem(
                                color = SaHalfDayOrange,
                                text = "Half Days : ${activeStats.halfDays}",
                                textColor = saColors.textBody,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 17.5.dp, height = 14.5.dp)
                                        .background(SaPresentGreen, SaBadgeShape3),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "OT",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0A2E14)
                                    )
                                }
                                Text(
                                    text = "OT : ${formatHoursCompact(activeStats.otHours)} hrs - ${activeStats.otDays} days",
                                    fontSize = 13.sp,
                                    lineHeight = 15.5.sp,
                                    fontWeight = FontWeight.Light,
                                    color = saColors.textBody,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Percentage + [ ➔≡ More Info ] Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, "Percentage : %.2f%%", activeStats.percentage),
                            fontSize = 13.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = saColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        GlossyGreenPillButton(
                            onClick = { showMoreInfo = true },
                            saColors = saColors,
                            modifier = Modifier
                                .weight(1f)
                                .height(27.dp)
                                .testTag("self_attendance_more_info_btn"),
                            cornerRadius = 5.5.dp,
                            horizontalPadding = 10.dp
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                                contentDescription = null,
                                tint = saColors.accentGreen,
                                modifier = Modifier.size(15.5.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "More Info",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = saColors.pillText
                            )
                        }
                    }

                    // Footer Guidance Line
                    Text(
                        text = allMonthsAdvice,
                        fontSize = 10.8.sp,
                        lineHeight = 13.5.sp,
                        color = saColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }
        }

        // Floating Date Action Popup Overlay anchored so one corner touches the tapped date cell
        var lastEditingDate by remember { mutableStateOf<String?>(null) }
        var lastAnchorRect by remember { mutableStateOf<Rect?>(null) }
        val activeEditIso = editingDate
        val resolvedActiveRect = if (activeEditIso != null) {
            editingAnchorRect ?: computeAnchorRect(activeEditIso)
        } else null
        SideEffect {
            if (activeEditIso != null) {
                if (lastEditingDate != activeEditIso) lastEditingDate = activeEditIso
                if (resolvedActiveRect != null && lastAnchorRect != resolvedActiveRect) {
                    lastAnchorRect = resolvedActiveRect
                }
            }
        }
        val displayedIso = activeEditIso ?: lastEditingDate
        val displayedRect = resolvedActiveRect ?: lastAnchorRect

        AnimatedVisibility(
            visible = activeEditIso != null,
            enter = fadeIn(tween(200, easing = AppSilkEase)),
            exit = fadeOut(tween(160, easing = AppExitEase))
        ) {
            displayedIso?.let { iso ->
                DateActionPopupOverlay(
                    isoDate = iso,
                    existing = days[iso],
                    anchorRect = displayedRect,
                    isDarkMode = isDarkMode,
                    onDismiss = { editingDate = null },
                    onSaveDay = onSaveDay,
                    onClearDay = { onClearDay(iso) }
                )
            }
        }

        // Full-Screen Year View Overlay with smooth open/close slide + scale + fade animation
        AnimatedVisibility(
            visible = showYearView,
            enter = slideInVertically(
                initialOffsetY = { it / 7 },
                animationSpec = tween(270, easing = AppSilkEase)
            ) + fadeIn(tween(220, easing = AppSilkEase)) + scaleIn(
                initialScale = 0.96f,
                animationSpec = tween(270, easing = AppSilkEase)
            ),
            exit = slideOutVertically(
                targetOffsetY = { it / 7 },
                animationSpec = tween(210, easing = AppExitEase)
            ) + fadeOut(tween(170, easing = AppExitEase)) + scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(210, easing = AppExitEase)
            )
        ) {
            SelfAttendanceYearViewScreen(
                initialYear = displayYear,
                title = settings.title,
                days = days,
                isDarkMode = isDarkMode,
                onSelectMonth = { y, m ->
                    navigateToMonth(y, m, animate = true)
                },
                onDismiss = { showYearView = false }
            )
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            currentYear = displayYear,
            currentMonth = displayMonth,
            isDarkMode = isDarkMode,
            onSelect = { y, m ->
                navigateToMonth(y, m, animate = true)
            },
            onDismiss = { showMonthPicker = false }
        )
    }

    if (showMoreInfo) {
        key(attendanceRevision) {
            SelfAttendanceMoreInfoDialog(
                scopedDays = activeScopeDays,
                allDays = days.values,
                isDarkMode = isDarkMode,
                onAttendanceDataChanged = onAttendanceDataChanged,
                onDismiss = { showMoreInfo = false }
            )
        }
    }

    if (showMonthlyTrends) {
        SelfAttendanceMonthlyTrendsDialog(
            title = settings.title,
            monthLabel = monthHeaderLabel,
            monthStats = monthStats,
            allTimeStats = allTimeStats,
            allDays = days,
            targetPercent = settings.targetPercent,
            isDarkMode = isDarkMode,
            onUpdateTargetPercent = onUpdateTargetPercent,
            onDismiss = { showMonthlyTrends = false }
        )
    }

    if (showTitleDialog) {
        EditAttendanceTitleDialog(
            currentTitle = settings.title,
            isDarkMode = isDarkMode,
            onSave = onUpdateTitle,
            onDismiss = { showTitleDialog = false }
        )
    }

    if (showCustomRangeDialog) {
        CustomAttendanceRangeDialog(
            initialStartIso = customStartDate,
            initialEndIso = customEndDate,
            allDays = days,
            isDarkMode = isDarkMode,
            onApply = { startIso, endIso ->
                customStartDate = startIso
                customEndDate = endIso
                summaryScope = AttendanceSummaryScope.CUSTOM
            },
            onDismiss = { showCustomRangeDialog = false }
        )
    }

    if (showAddSubject) {
        key(attendanceRevision) {
            AddSubjectDialog(
                subjects = subjects.ifEmpty {
                    listOf(
                        SelfAttendanceSubjectSummary(
                            id = "default",
                            title = settings.title,
                            targetPercent = settings.targetPercent,
                            dayCount = days.size,
                            isActive = true
                        )
                    )
                },
                isDarkMode = isDarkMode,
                onAddSubject = onAddSubject,
                onSwitchSubject = onSwitchSubject,
                onDeleteSubject = onDeleteSubject,
                onDismiss = { showAddSubject = false }
            )
        }
    }

    if (showCalculateSalary) {
        key(attendanceRevision) {
            CalculateSalaryDialog(
                title = settings.title,
                displayYear = displayYear,
                displayMonth = displayMonth,
                days = days,
                isDarkMode = isDarkMode,
                onOpenSalaryRules = { showSalaryRules = true },
                onOpenAdvances = { showAdvances = true },
                onDismiss = { showCalculateSalary = false }
            )
        }
    }

    if (showSalaryRules) {
        key(attendanceRevision) {
            SalaryRulesDialog(
                isDarkMode = isDarkMode,
                onAttendanceDataChanged = onAttendanceDataChanged,
                onDismiss = { showSalaryRules = false }
            )
        }
    }

    if (showAdvances) {
        key(attendanceRevision) {
            AdvancesPaymentsDialog(
                isDarkMode = isDarkMode,
                onAttendanceDataChanged = onAttendanceDataChanged,
                onDismiss = { showAdvances = false }
            )
        }
    }

    if (showReports) {
        key(attendanceRevision) {
            SelfAttendanceReportsDialog(
                title = settings.title,
                displayYear = displayYear,
                displayMonth = displayMonth,
                days = days,
                isDarkMode = isDarkMode,
                onDismiss = { showReports = false }
            )
        }
    }

    if (showSearchAttendance) {
        SearchAttendanceDialog(
            days = days,
            isDarkMode = isDarkMode,
            onJumpToDate = { iso -> jumpToIsoDate(iso) },
            onDismiss = { showSearchAttendance = false }
        )
    }

    if (showSearchNotes) {
        SearchNotesDialog(
            days = days,
            isDarkMode = isDarkMode,
            onJumpToDate = { iso -> jumpToIsoDate(iso) },
            onDismiss = { showSearchNotes = false }
        )
    }

    if (showHelpColours) {
        HelpColoursMarksDialog(
            isDarkMode = isDarkMode,
            onDismiss = { showHelpColours = false }
        )
    }
}

@Composable
private fun SelfAttendanceTargetYearText(
    pagerState: PagerState,
    color: Color
) {
    val activeYear by remember(pagerState) {
        derivedStateOf { saPageToYearMonth(pagerState.currentPage).first }
    }
    Text(
        text = activeYear.toString(),
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = color
    )
}

@Composable
private fun SelfAttendanceTargetMonthLabel(
    pagerState: PagerState,
    textColor: Color
) {
    val activeLabel by remember(pagerState) {
        derivedStateOf {
            val (lblYear, lblMonth) = saPageToYearMonth(pagerState.currentPage)
            "${SaMonthShortUpper[lblMonth]} $lblYear"
        }
    }
    Text(
        text = activeLabel,
        fontSize = 17.5.sp,
        fontWeight = FontWeight.Bold,
        color = textColor,
        letterSpacing = 0.35.sp,
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Immutable
private class SaMonthPageTemplate(
    val dayNumbers: IntArray,
    val isoDates: Array<String?>
)

private object SaMonthTemplateCache {
    private const val MAX_ENTRIES = 64
    private val cache = object : LinkedHashMap<Int, SaMonthPageTemplate>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, SaMonthPageTemplate>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun getOrBuild(year: Int, monthZeroIndexed: Int): SaMonthPageTemplate {
        val key = year * 12 + monthZeroIndexed
        cache[key]?.let { return it }
        val offset = AppFormatters.dayOfWeekSun0(year, monthZeroIndexed + 1, 1)
        val maxDays = AppFormatters.daysInMonth(year, monthZeroIndexed + 1)
        val ymPrefix = "$year-${saTwoDigits(monthZeroIndexed + 1)}-"
        val dayNumbers = IntArray(42)
        val isoDates = arrayOfNulls<String>(42)
        for (d in 1..maxDays) {
            val idx = offset + d - 1
            if (idx in 0 until 42) {
                dayNumbers[idx] = d
                isoDates[idx] = "$ymPrefix${saTwoDigits(d)}"
            }
        }
        return SaMonthPageTemplate(dayNumbers = dayNumbers, isoDates = isoDates).also {
            cache[key] = it
        }
    }
}

private class SaBadgeDrawSpec(
    val layout: TextLayoutResult,
    val color: Color
)

private fun resolveCellBadgeData(
    record: SelfAttendanceDay?,
    isColoredStatusCell: Boolean,
    textSecondary: Color
): Triple<String, Float, Color>? {
    if (record == null) return null
    return when {
        record.status == SelfAttendanceStatus.WEEKLY_OFF ->
            Triple("Weekly Off", 9.5f, SaWeeklyOffRed)
        record.status == SelfAttendanceStatus.LEAVE ->
            Triple("Leave", 10f, Color.White)
        record.status == SelfAttendanceStatus.HOLIDAY ->
            Triple("Holiday", 9.5f, Color.White)
        record.shift.isNotBlank() && record.otHours > 0.0 ->
            Triple("${record.shift}+${formatHoursCompact(record.otHours)}h", 11f, shiftBadgeColor(record.shift))
        record.otHours > 0.0 ->
            Triple("OT ${formatHoursCompact(record.otHours)}h", 11f, SaOtYellow)
        record.shift.isNotBlank() ->
            Triple(record.shift, 11.5f, shiftBadgeColor(record.shift))
        record.status == SelfAttendanceStatus.HALF_DAY ->
            Triple("Half", 10f, Color.White.copy(alpha = 0.92f))
        record.workMode.isNotBlank() -> {
            val shortMode = when {
                record.workMode.equals("Work From Home", ignoreCase = true) -> "WFH"
                record.workMode.equals("On Site", ignoreCase = true) -> "Site"
                else -> record.workMode.take(6)
            }
            val color = if (isColoredStatusCell) Color.White.copy(alpha = 0.92f) else textSecondary
            Triple(shortMode, 9.5f, color)
        }
        else -> null
    }
}

@Composable
private fun SaCalendarMonthPage(
    pageYear: Int,
    pageMonth: Int,
    days: Map<String, SelfAttendanceDay>,
    todayIso: String?,
    editingDate: String?,
    isDarkMode: Boolean,
    saColors: SelfAttendanceThemeColors,
    textMeasurer: TextMeasurer,
    onTapCell: (iso: String, col: Int, row: Int) -> Unit
) {
    val template = remember(pageYear, pageMonth) {
        SaMonthTemplateCache.getOrBuild(pageYear, pageMonth)
    }
    val dayRecords = remember(template, days) {
        Array(42) { idx -> template.isoDates[idx]?.let { days[it] } }
    }
    val latestOnTapCell by rememberUpdatedState(onTapCell)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer()
            .pointerInput(template) {
                detectTapGestures { offset ->
                    val cellW = size.width / 7f
                    val cellH = size.height / 6f
                    if (cellW > 0f && cellH > 0f) {
                        val col = (offset.x / cellW).toInt().coerceIn(0, 6)
                        val row = (offset.y / cellH).toInt().coerceIn(0, 5)
                        val iso = template.isoDates[row * 7 + col]
                        if (iso != null) {
                            latestOnTapCell(iso, col, row)
                        }
                    }
                }
            }
            .drawWithCache {
                val cellW = size.width / 7f
                val cellH = size.height / 6f
                val cellSize = Size(cellW, cellH)
                val specularH = 18.dp.toPx().coerceAtMost(cellH)
                val specularSize = Size(cellW, specularH)

                val presentBrush = Brush.verticalGradient(
                    colors = listOf(SaPresentGreen.copy(alpha = 0.94f), SaPresentGreen.copy(alpha = 0.80f)),
                    startY = 0f,
                    endY = cellH
                )
                val absentBrush = Brush.verticalGradient(
                    colors = listOf(SaAbsentRed.copy(alpha = 0.94f), SaAbsentRed.copy(alpha = 0.80f)),
                    startY = 0f,
                    endY = cellH
                )
                val halfDayBrush = Brush.verticalGradient(
                    colors = listOf(SaHalfDayOrange.copy(alpha = 0.94f), SaHalfDayOrange.copy(alpha = 0.80f)),
                    startY = 0f,
                    endY = cellH
                )
                val leaveBrush = Brush.verticalGradient(
                    colors = listOf(SaLeaveBlue.copy(alpha = 0.94f), SaLeaveBlue.copy(alpha = 0.80f)),
                    startY = 0f,
                    endY = cellH
                )
                val holidayBrush = Brush.verticalGradient(
                    colors = listOf(SaHolidayPurple.copy(alpha = 0.94f), SaHolidayPurple.copy(alpha = 0.80f)),
                    startY = 0f,
                    endY = cellH
                )
                val weeklyOffBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(Color.White.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.25f))
                    } else {
                        listOf(Color(0xFFF1F5F9).copy(alpha = 0.72f), Color(0xFFE2E8F0).copy(alpha = 0.50f))
                    },
                    startY = 0f,
                    endY = cellH
                )
                val unmarkedBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(Color.White.copy(alpha = 0.025f), Color.Transparent)
                    } else {
                        listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.28f))
                    },
                    startY = 0f,
                    endY = cellH
                )
                val specularBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                    startY = 0f,
                    endY = specularH
                )

                val normalBw = 0.55.dp.toPx()
                val normalHalf = normalBw * 0.5f
                val normalTopLeft = Offset(normalHalf, normalHalf)
                val normalRectSize = Size((cellW - normalBw).coerceAtLeast(1f), (cellH - normalBw).coerceAtLeast(1f))
                val normalStroke = Stroke(width = normalBw)

                val coloredBorderColor = Color.White.copy(alpha = 0.18f)
                val defaultBorderColor = if (isDarkMode) Color.White.copy(alpha = 0.09f) else Color(0xFFCBD5E1).copy(alpha = 0.65f)

                val dotRadius = 2.5.dp.toPx()
                val dotCenter = Offset(cellW - 6.5.dp.toPx(), 6.5.dp.toPx())
                val noteDotColor = Color(0xFFFACC15)
                val coloredTimeDotColor = Color.White.copy(alpha = 0.85f)
                val plainTimeDotColor = Color(0xFF3B82F6)

                val hasActiveEdit = editingDate != null
                val todayBw = (if (hasActiveEdit) 1.2.dp else 2.dp).toPx()
                val todayHalf = todayBw * 0.5f
                val todayTopLeft = Offset(todayHalf, todayHalf)
                val todayRectSize = Size((cellW - todayBw).coerceAtLeast(1f), (cellH - todayBw).coerceAtLeast(1f))
                val todayStroke = Stroke(width = todayBw)
                val todayColor = if (hasActiveEdit) SaSelectedBlueBorder.copy(alpha = 0.45f) else SaSelectedBlueBorder

                val editBw = 2.5.dp.toPx()
                val editHalf = editBw * 0.5f
                val editTopLeft = Offset(editHalf, editHalf)
                val editRectSize = Size((cellW - editBw).coerceAtLeast(1f), (cellH - editBw).coerceAtLeast(1f))
                val editStroke = Stroke(width = editBw)

                val dayTopPad = 7.dp.toPx()
                val badgeBottomPad = 4.dp.toPx()
                val dayNumStyle = TextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
                val dayNumLayouts = Array<TextLayoutResult?>(32) { null }
                for (idx in 0 until 42) {
                    val dNum = template.dayNumbers[idx]
                    if (dNum in 1..31 && dayNumLayouts[dNum] == null) {
                        dayNumLayouts[dNum] = textMeasurer.measure(
                            text = dNum.toString(),
                            style = dayNumStyle,
                            maxLines = 1
                        )
                    }
                }

                val maxBadgeWidthPx = (cellW - 3.dp.toPx()).roundToInt().coerceAtLeast(1)
                val badgeConstraints = Constraints(maxWidth = maxBadgeWidthPx)
                val badgeLayoutCache = HashMap<Long, TextLayoutResult>(8)
                val cellBadges = arrayOfNulls<SaBadgeDrawSpec>(42)
                for (idx in 0 until 42) {
                    val dNum = template.dayNumbers[idx]
                    if (dNum > 0) {
                        val rec = dayRecords[idx]
                        val isColored = rec != null && rec.status != SelfAttendanceStatus.WEEKLY_OFF
                        val resolved = resolveCellBadgeData(rec, isColored, saColors.textSecondary)
                        if (resolved != null) {
                            val (label, sizeSp, color) = resolved
                            val cacheKey = (label.hashCode().toLong() shl 32) or (sizeSp.toRawBits().toLong() and 0xffffffffL)
                            val layout = badgeLayoutCache.getOrPut(cacheKey) {
                                textMeasurer.measure(
                                    text = label,
                                    style = TextStyle(
                                        fontSize = sizeSp.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    constraints = badgeConstraints
                                )
                            }
                            cellBadges[idx] = SaBadgeDrawSpec(layout = layout, color = color)
                        }
                    }
                }

                onDrawBehind {
                    var todayIdx = -1
                    var editIdx = -1

                    for (idx in 0 until 42) {
                        val row = idx / 7
                        val col = idx % 7
                        val iso = template.isoDates[idx]
                        val dNum = template.dayNumbers[idx]
                        val rec = dayRecords[idx]
                        val isColored = rec != null && rec.status != SelfAttendanceStatus.WEEKLY_OFF
                        val bgBrush = when (rec?.status) {
                            SelfAttendanceStatus.PRESENT -> presentBrush
                            SelfAttendanceStatus.ABSENT -> absentBrush
                            SelfAttendanceStatus.HALF_DAY -> halfDayBrush
                            SelfAttendanceStatus.LEAVE -> leaveBrush
                            SelfAttendanceStatus.HOLIDAY -> holidayBrush
                            SelfAttendanceStatus.WEEKLY_OFF -> weeklyOffBrush
                            null -> unmarkedBrush
                        }

                        if (iso != null) {
                            if (todayIso != null && iso == todayIso) todayIdx = idx
                            if (editingDate != null && iso == editingDate) editIdx = idx
                        }

                        translate(left = col * cellW, top = row * cellH) {
                            drawRect(brush = bgBrush, size = cellSize)
                            if (isColored) {
                                drawRect(brush = specularBrush, size = specularSize)
                            }
                            drawRect(
                                color = if (isColored) coloredBorderColor else defaultBorderColor,
                                topLeft = normalTopLeft,
                                size = normalRectSize,
                                style = normalStroke
                            )
                            if (rec != null && (rec.note.isNotBlank() || rec.inTime.isNotBlank() || rec.outTime.isNotBlank())) {
                                val dotColor = when {
                                    rec.note.isNotBlank() -> noteDotColor
                                    isColored -> coloredTimeDotColor
                                    else -> plainTimeDotColor
                                }
                                drawCircle(
                                    color = dotColor,
                                    radius = dotRadius,
                                    center = dotCenter
                                )
                            }
                            if (dNum in 1..31) {
                                val numLayout = dayNumLayouts[dNum]
                                if (numLayout != null) {
                                    drawText(
                                        textLayoutResult = numLayout,
                                        color = if (isColored) Color.White else saColors.textPrimary,
                                        topLeft = Offset(
                                            x = (cellW - numLayout.size.width) * 0.5f,
                                            y = dayTopPad
                                        )
                                    )
                                }
                                val badge = cellBadges[idx]
                                if (badge != null) {
                                    drawText(
                                        textLayoutResult = badge.layout,
                                        color = badge.color,
                                        topLeft = Offset(
                                            x = (cellW - badge.layout.size.width) * 0.5f,
                                            y = cellH - badgeBottomPad - badge.layout.size.height
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (todayIdx >= 0 && todayIdx != editIdx) {
                        val col = todayIdx % 7
                        val row = todayIdx / 7
                        translate(left = col * cellW, top = row * cellH) {
                            drawRect(
                                color = todayColor,
                                topLeft = todayTopLeft,
                                size = todayRectSize,
                                style = todayStroke
                            )
                        }
                    }

                    if (editIdx >= 0) {
                        val col = editIdx % 7
                        val row = editIdx / 7
                        translate(left = col * cellW, top = row * cellH) {
                            drawRect(
                                color = SaSelectedBlueBorder,
                                topLeft = editTopLeft,
                                size = editRectSize,
                                style = editStroke
                            )
                        }
                    }
                }
            }
    )
}

private fun formatShortDayMonth(isoDate: String): String =
    AppFormatters.formatDateShort(isoDate)

@Composable
private fun StatSquareItem(
    color: Color,
    text: String,
    textColor: Color = Color(0xFFE5E7EB),
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.5.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 15.5.sp,
            fontWeight = FontWeight.Light,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GlossyGreenPillButton(
    onClick: () -> Unit,
    saColors: SelfAttendanceThemeColors,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    horizontalPadding: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Row(
        modifier = modifier
            .liquidGlassPill(
                isDarkMode = saColors.isDarkMode,
                shape = shape,
                isSelected = true,
                accentColor = SaPresentGreen
            )
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

private fun buildAllMonthsAdvice(stats: AttendancePeriodStats, targetPercent: Int): String {
    if (stats.workingDays == 0) {
        return "All months: Tap any date to mark Present, Absent, Half Day or OT"
    }
    val target = targetPercent.coerceIn(1, 99)
    val attended = stats.effectiveAttended
    val total = stats.workingDays.toDouble()
    return if (stats.percentage >= target) {
        val canMiss = floor((100.0 * attended / target.toDouble()) - total).toInt().coerceAtLeast(0)
        "All months: You can miss $canMiss more and stay at $target%"
    } else {
        val needed = ceil(((target * total) - (100.0 * attended)) / (100.0 - target)).toInt().coerceAtLeast(1)
        "All months: Attend next $needed day${if (needed == 1) "" else "s"} to reach $target%"
    }
}
