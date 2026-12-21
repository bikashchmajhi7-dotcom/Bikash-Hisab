package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.SelfAttendanceDay
import com.example.data.preferences.SelfAttendanceStatus
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.liquidGlassCard
import com.example.ui.theme.liquidGlassHeroCard
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppFormatters
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val MiniWeeklyOffGray = Color(0xFF7B8089)
private val MiniOvertimeOnlyTeal = Color(0xFF0D9488)
private val MiniNoteDotYellow = Color(0xFFFACC15)
private val YEAR_MONTH_SHORT_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val YEAR_WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")
private val YearTopBarShape18 = RoundedCornerShape(18.dp)
private val YearLegendShape16 = RoundedCornerShape(16.dp)
private val MiniMonthCardShape14 = RoundedCornerShape(14.dp)
private val YearNavPillShape10 = RoundedCornerShape(10.dp)
private val LegendSquareShape4 = RoundedCornerShape(4.dp)

@Immutable
private data class YearAttendanceBundle(
    val yearStats: AttendancePeriodStats,
    val monthDayMaps: List<Map<Int, SelfAttendanceDay>>,
    val monthPctLabels: List<String>,
    val monthFirstOffsets: List<Int>,
    val monthMaxDays: List<Int>
)

@Composable
internal fun SelfAttendanceYearViewScreen(
    initialYear: Int,
    title: String,
    days: Map<String, SelfAttendanceDay>,
    isDarkMode: Boolean = true,
    onSelectMonth: (year: Int, monthZeroIndexed: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val saColors = remember(isDarkMode) { selfAttendanceColors(isDarkMode) }
    val miniUnmarkedBorder = if (isDarkMode) Color(0xFF6B7280) else Color(0xFFCBD5E1)
    var selectedYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    val todayIso = remember { AppFormatters.getTodayDate() }
    val todayYear = remember(todayIso) { todayIso.take(4).toIntOrNull() ?: -1 }
    val todayMonthZero = remember(todayIso) { (todayIso.substring(5, 7).toIntOrNull() ?: 0) - 1 }
    val todayDayNum = remember(todayIso) { todayIso.substring(8, 10).toIntOrNull() ?: -1 }

    // Single O(N) grouping pass for the entire year + all 12 months
    val yearBundle = remember(days, selectedYear) {
        val yearStr = "${selectedYear.toString().padStart(4, '0')}-"
        val perMonthLists = Array(12) { ArrayList<SelfAttendanceDay>() }
        val perMonthMaps = Array(12) { HashMap<Int, SelfAttendanceDay>() }
        val allYearDays = ArrayList<SelfAttendanceDay>()
        for ((iso, rec) in days) {
            if (iso.length >= 10 && iso.startsWith(yearStr)) {
                val monthIdx = (iso.substring(5, 7).toIntOrNull() ?: 0) - 1
                val dayNum = iso.substring(8, 10).toIntOrNull() ?: 0
                if (monthIdx in 0..11 && dayNum in 1..31) {
                    perMonthLists[monthIdx].add(rec)
                    perMonthMaps[monthIdx][dayNum] = rec
                    allYearDays.add(rec)
                }
            }
        }
        val yearStats = computeStats(allYearDays)
        val pctLabels = List(12) { idx ->
            val st = computeStats(perMonthLists[idx])
            if (st.workingDays > 0) "${st.percentage.roundToInt()}%" else "–"
        }
        val cal = Calendar.getInstance()
        val firstOffsets = ArrayList<Int>(12)
        val maxDaysList = ArrayList<Int>(12)
        for (idx in 0 until 12) {
            cal.set(selectedYear, idx, 1)
            firstOffsets.add(cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY)
            maxDaysList.add(cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        YearAttendanceBundle(
            yearStats = yearStats,
            monthDayMaps = perMonthMaps.toList(),
            monthPctLabels = pctLabels,
            monthFirstOffsets = firstOffsets,
            monthMaxDays = maxDaysList
        )
    }
    val yearStats = yearBundle.yearStats
    val sharedTextMeasurer = rememberTextMeasurer()
    val handleMonthSelected = remember(selectedYear, onSelectMonth, onDismiss) {
        { monthIdx: Int ->
            onSelectMonth(selectedYear, monthIdx)
            onDismiss()
        }
    }

    LiquidGlassBackdrop(
        isDarkMode = isDarkMode,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {}
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
            // 1. Floating Liquid Glass Top Bar: <-  Year · TATA STEEL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .liquidGlassCard(
                        isDarkMode = isDarkMode,
                        shape = YearTopBarShape18,
                        accentTint = SaPresentGreen,
                        elevation = if (isDarkMode) 8.dp else 5.dp
                    )
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("year_view_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = saColors.textPrimary
                    )
                }
                Text(
                    text = "Year · $title",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = saColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            val yearListState = rememberLazyListState()
            LazyColumn(
                state = yearListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 2. Year Switcher Row: [ < PREV ]   2026   [ NEXT > ]
                item(key = "year_switcher", contentType = "year_switcher") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        YearNavPillButton(
                            onClick = { selectedYear -= 1 },
                            saColors = saColors,
                            modifier = Modifier
                                .width(96.dp)
                                .height(32.dp)
                                .testTag("year_view_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Year",
                                tint = saColors.accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "PREV",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = saColors.pillText
                            )
                        }

                        Text(
                            text = selectedYear.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = saColors.textPrimary
                        )

                        YearNavPillButton(
                            onClick = { selectedYear += 1 },
                            saColors = saColors,
                            modifier = Modifier
                                .width(96.dp)
                                .height(32.dp)
                                .testTag("year_view_next_btn")
                        ) {
                            Text(
                                text = "NEXT",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = saColors.pillText
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Year",
                                tint = saColors.accentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 3. Liquid Glass Yearly Summary Hero Card
                item(key = "year_hero", contentType = "year_hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassHeroCard(
                                isDarkMode = isDarkMode,
                                shape = YearTopBarShape18,
                                accentTint = SaPresentGreen
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "Percentage : %.2f%%", yearStats.percentage),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = saColors.textPrimary
                        )
                        Text(
                            text = "Present ${yearStats.present} · Absent ${yearStats.absent} · Half days ${yearStats.halfDays} · Leaves ${yearStats.leaves} · OT ${formatHoursCompact(yearStats.otHours)} hrs on ${yearStats.otDays} days",
                            fontSize = 12.5.sp,
                            color = saColors.textSecondary,
                            lineHeight = 18.sp
                        )
                    }
                }

                // 4. 12-Month Mini-Calendar Grid (2 columns x 6 lazy rows)
                items(
                    count = 6,
                    key = { rowIndex -> "year_month_row_${selectedYear}_$rowIndex" },
                    contentType = { "mini_month_row" }
                ) { rowIndex ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIndex in 0 until 2) {
                            val monthIdx = rowIndex * 2 + colIndex
                            MiniMonthCard(
                                year = selectedYear,
                                monthZeroIndexed = monthIdx,
                                firstDayOffset = yearBundle.monthFirstOffsets[monthIdx],
                                maxDays = yearBundle.monthMaxDays[monthIdx],
                                monthName = YEAR_MONTH_SHORT_NAMES[monthIdx],
                                pctText = yearBundle.monthPctLabels[monthIdx],
                                todayDayInMonth = if (selectedYear == todayYear && monthIdx == todayMonthZero) todayDayNum else -1,
                                monthDays = yearBundle.monthDayMaps[monthIdx],
                                textMeasurer = sharedTextMeasurer,
                                saColors = saColors,
                                miniUnmarkedBorder = miniUnmarkedBorder,
                                onSelectMonthIndex = handleMonthSelected,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Complete Color Legend in Liquid Glass Card
                item(key = "year_legend", contentType = "year_legend") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .liquidGlassCard(
                                isDarkMode = isDarkMode,
                                shape = YearLegendShape16,
                                elevation = 5.dp
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LegendRow(
                            badge = { SolidLegendSquare(SaPresentGreen) },
                            text = "Present (incl. shifts and OT)",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(SaAbsentRed) },
                            text = "Absent",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(SaHalfDayOrange) },
                            text = "Half Day",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(SaLeaveBlue) },
                            text = "Leave (PL, CL, SL, other)",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(SaHolidayPurple) },
                            text = "Holiday",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(MiniWeeklyOffGray) },
                            text = "Weekly Off",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = { SolidLegendSquare(MiniOvertimeOnlyTeal) },
                            text = "Overtime only (not counted as present)",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .background(SaPresentGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("M", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            },
                            text = "Text in a day: shift, overtime hours (OT2), leave type, custom shift, option or work mode",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .background(SaPresentGreen)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(MiniNoteDotYellow)
                                    )
                                }
                            },
                            text = "Note (or the note's own calendar indicator)",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .background(SaPresentGreen)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(2.dp)
                                            .size(4.5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF38BDF8))
                                    )
                                }
                            },
                            text = "Advance or payment",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .background(SaPresentGreen)
                                        .border(1.4.dp, saColors.todayBorder, LegendSquareShape4)
                                )
                            },
                            text = "In / Out time",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .border(1.2.dp, SaHolidayPurple, LegendSquareShape4)
                                )
                            },
                            text = "Holiday from Settings (not marked)",
                            textColor = saColors.textBody
                        )
                        LegendRow(
                            badge = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(LegendSquareShape4)
                                        .border(1.2.dp, miniUnmarkedBorder, LegendSquareShape4)
                                )
                            },
                            text = "Weekly off (not marked)",
                            textColor = saColors.textBody
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap a month to open it in the calendar.",
                            fontSize = 12.5.sp,
                            color = saColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Immutable
private data class MiniCellDrawSpec(
    val row: Int,
    val col: Int,
    val fillColor: Color,
    val borderColor: Color,
    val isThickBorder: Boolean,
    val microLabel: String,
    val hasNote: Boolean
)

@Composable
private fun MiniMonthCard(
    year: Int,
    monthZeroIndexed: Int,
    firstDayOffset: Int,
    maxDays: Int,
    monthName: String,
    pctText: String,
    todayDayInMonth: Int,
    monthDays: Map<Int, SelfAttendanceDay>,
    textMeasurer: TextMeasurer,
    saColors: SelfAttendanceThemeColors,
    miniUnmarkedBorder: Color,
    onSelectMonthIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Precompute draw specifications for all days of this month (zero Compose Box nodes!)
    val drawSpecs = remember(year, monthZeroIndexed, firstDayOffset, maxDays, todayDayInMonth, monthDays, saColors.todayBorder, miniUnmarkedBorder) {
        val specs = ArrayList<MiniCellDrawSpec>(maxDays)
        for (d in 1..maxDays) {
            val slot = firstDayOffset + (d - 1)
            val rec = monthDays[d]
            val isToday = d == todayDayInMonth
            val hasInOut = rec != null && (rec.inTime.isNotBlank() || rec.outTime.isNotBlank())
            val hasNote = rec != null && rec.note.isNotBlank()

            val fillColor = when (rec?.status) {
                SelfAttendanceStatus.PRESENT -> SaPresentGreen
                SelfAttendanceStatus.ABSENT -> SaAbsentRed
                SelfAttendanceStatus.HALF_DAY -> SaHalfDayOrange
                SelfAttendanceStatus.WEEKLY_OFF -> MiniWeeklyOffGray
                SelfAttendanceStatus.LEAVE -> SaLeaveBlue
                SelfAttendanceStatus.HOLIDAY -> SaHolidayPurple
                null -> Color.Transparent
            }

            val borderColor = when {
                isToday || hasInOut -> saColors.todayBorder
                rec == null -> miniUnmarkedBorder
                else -> Color.Transparent
            }

            val microLabel = when {
                rec == null -> ""
                rec.shift.isNotBlank() && rec.otHours > 0.0 -> "${rec.shift}+${formatHoursCompact(rec.otHours)}h"
                rec.otHours > 0.0 -> "OT${formatHoursCompact(rec.otHours)}h"
                rec.shift.isNotBlank() -> rec.shift
                rec.status == SelfAttendanceStatus.LEAVE -> "L"
                rec.status == SelfAttendanceStatus.HOLIDAY -> "H"
                else -> ""
            }

            specs.add(
                MiniCellDrawSpec(
                    row = slot / 7,
                    col = slot % 7,
                    fillColor = fillColor,
                    borderColor = borderColor,
                    isThickBorder = isToday || hasInOut,
                    microLabel = microLabel,
                    hasNote = hasNote
                )
            )
        }
        specs
    }

    Column(
        modifier = modifier
            .liquidGlassCard(
                isDarkMode = saColors.isDarkMode,
                shape = MiniMonthCardShape14,
                elevation = if (saColors.isDarkMode) 6.dp else 4.dp
            )
            .clickable { onSelectMonthIndex(monthZeroIndexed) }
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Month title & percentage
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = saColors.textPrimary
            )
            Text(
                text = pctText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = saColors.textSecondary
            )
        }

        // S M T W T F S header
        Row(modifier = Modifier.fillMaxWidth()) {
            YEAR_WEEKDAY_HEADERS.forEach { d ->
                Text(
                    text = d,
                    fontSize = 9.sp,
                    color = saColors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Single-pass GPU-cached 7x6 mini rounded-square day grid (replaces 42 nested Compose Box nodes!)
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(7f / 6f)
                .drawWithCache {
                    val gapPx = 3.dp.toPx()
                    val cellSize = ((size.width - gapPx * 6f) / 7f).coerceAtLeast(1f)
                    val cornerPx = 4.dp.toPx()
                    val cornerRadius = CornerRadius(cornerPx, cornerPx)
                    val thickStroke = Stroke(width = 1.2.dp.toPx())
                    val thinStroke = Stroke(width = 0.9.dp.toPx())
                    val dotRadius = 1.75.dp.toPx()
                    val dotPad = 1.5.dp.toPx()
                    val shortLabelStyle = TextStyle(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    val longLabelStyle = TextStyle(
                        fontSize = 5.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    val measuredLabels = HashMap<String, androidx.compose.ui.text.TextLayoutResult>()
                    for (spec in drawSpecs) {
                        if (spec.microLabel.isNotEmpty() && !measuredLabels.containsKey(spec.microLabel)) {
                            val style = if (spec.microLabel.length <= 2) shortLabelStyle else longLabelStyle
                            measuredLabels[spec.microLabel] = textMeasurer.measure(
                                text = spec.microLabel,
                                style = style,
                                maxLines = 1
                            )
                        }
                    }
                    val cellSizeObj = Size(cellSize, cellSize)

                    onDrawBehind {
                        for (spec in drawSpecs) {
                            val left = spec.col * (cellSize + gapPx)
                            val top = spec.row * (cellSize + gapPx)
                            val topLeft = Offset(left, top)

                            if (spec.fillColor != Color.Transparent) {
                                drawRoundRect(
                                    color = spec.fillColor,
                                    topLeft = topLeft,
                                    size = cellSizeObj,
                                    cornerRadius = cornerRadius
                                )
                            }
                            if (spec.borderColor != Color.Transparent) {
                                val stroke = if (spec.isThickBorder) thickStroke else thinStroke
                                val inset = stroke.width * 0.5f
                                drawRoundRect(
                                    color = spec.borderColor,
                                    topLeft = Offset(left + inset, top + inset),
                                    size = Size(
                                        (cellSize - stroke.width).coerceAtLeast(0f),
                                        (cellSize - stroke.width).coerceAtLeast(0f)
                                    ),
                                    cornerRadius = cornerRadius,
                                    style = stroke
                                )
                            }
                            if (spec.microLabel.isNotEmpty()) {
                                val layout = measuredLabels[spec.microLabel]
                                if (layout != null) {
                                    drawText(
                                        textLayoutResult = layout,
                                        topLeft = Offset(
                                            left + (cellSize - layout.size.width) * 0.5f,
                                            top + (cellSize - layout.size.height) * 0.5f
                                        )
                                    )
                                }
                            }
                            if (spec.hasNote) {
                                drawCircle(
                                    color = MiniNoteDotYellow,
                                    radius = dotRadius,
                                    center = Offset(
                                        left + cellSize - dotPad - dotRadius,
                                        top + dotPad + dotRadius
                                    )
                                )
                            }
                        }
                    }
                }
        )
    }
}

@Composable
private fun LegendRow(
    badge: @Composable () -> Unit,
    text: String,
    textColor: Color = Color(0xFFD1D5DB)
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        badge()
        Text(
            text = text,
            fontSize = 13.sp,
            color = textColor,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun SolidLegendSquare(color: Color) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(LegendSquareShape4)
            .background(color)
    )
}

@Composable
private fun YearNavPillButton(
    onClick: () -> Unit,
    saColors: SelfAttendanceThemeColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .liquidGlassPill(
                isDarkMode = saColors.isDarkMode,
                shape = YearNavPillShape10,
                isSelected = true,
                accentColor = SaPresentGreen
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}
