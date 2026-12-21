package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.example.ui.theme.AppSilkEase
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.liquidGlassPill
import com.example.util.AppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AI_HOLD_DELAY_MS = 300L
private val DOCK_TOP_CORNER_RADIUS = 20.dp
private val DOCK_NOTCH_HALF_WIDTH = 48.dp
private val DOCK_NOTCH_DEPTH = 36.5.dp
private val OrbSheenShape8 = RoundedCornerShape(8.dp)

/**
 * Traces the top edge of the liquid-glass dock: rounded top-left corner, smooth U-shaped
 * cradle cutout in the center for the AI orb, and rounded top-right corner.
 */
private fun Path.traceNotchedTopEdge(
    width: Float,
    topY: Float,
    cornerRadius: Float,
    notchHalfWidth: Float,
    notchDepth: Float
) {
    val cx = width / 2f
    val safeCorner = cornerRadius.coerceAtMost(width * 0.2f)
    val safeHalf = notchHalfWidth.coerceAtMost((cx - safeCorner - 8f).coerceAtLeast(24f))
    val shoulderHandle = safeHalf * 0.6875f // 33 / 48 for smooth C1 shoulder entry
    val valleyHandle = safeHalf * 0.6458f   // 31 / 48 for circular U-shaped cradle walls

    moveTo(0f, topY + safeCorner)
    quadraticTo(0f, topY, safeCorner, topY)

    // Left flat top leading into the U-cutout shoulder
    lineTo(cx - safeHalf, topY)

    // Left half of the U-shaped cradle curving down to the bottom center
    cubicTo(
        cx - shoulderHandle, topY,
        cx - valleyHandle, topY + notchDepth,
        cx, topY + notchDepth
    )

    // Right half of the U-shaped cradle curving smoothly back up to the top edge
    cubicTo(
        cx + valleyHandle, topY + notchDepth,
        cx + shoulderHandle, topY,
        cx + safeHalf, topY
    )

    // Right flat top leading into top-right rounded corner
    lineTo(width - safeCorner, topY)
    quadraticTo(width, topY, width, topY + safeCorner)
}

@Composable
fun AppBottomNav(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenAiFriend: () -> Unit = {},
    isDarkMode: Boolean = true,
    language: String = "en",
    modifier: Modifier = Modifier
) {
    val inactiveTint = if (isDarkMode) Color(0xFFB8C7D9) else Color(0xFF475569)

    val onDashboardClick = remember(onTabSelected) { { onTabSelected("dashboard") } }
    val onTransactionsClick = remember(onTabSelected) { { onTabSelected("transactions") } }
    val onReportsClick = remember(onTabSelected) { { onTabSelected("reports") } }
    val onSettingsClick = remember(onTabSelected) { { onTabSelected("settings") } }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Full-bleed Liquid Glass dock with prismatic top rim and center U-cutout
        // Drawn and cached in a single GPU graphicsLayer Spacer (eliminates concave Outline.Generic clipping)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cornerPx = DOCK_TOP_CORNER_RADIUS.toPx()
                        val notchHalfPx = DOCK_NOTCH_HALF_WIDTH.toPx()
                        val notchDepthPx = DOCK_NOTCH_DEPTH.toPx()
                        val dockFillPath = Path().apply {
                            traceNotchedTopEdge(
                                width = w,
                                topY = 0f,
                                cornerRadius = cornerPx,
                                notchHalfWidth = notchHalfPx,
                                notchDepth = notchDepthPx
                            )
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        val fillBrush = if (isDarkMode) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xE00A0E14),
                                    Color(0xEC06080C),
                                    Color(0xF5030406)
                                ),
                                endY = h.coerceAtLeast(1f)
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xF5FFFFFF),
                                    Color(0xF2FAFBFD),
                                    Color(0xFAFFFFFF)
                                ),
                                endY = h.coerceAtLeast(1f)
                            )
                        }
                        val topRimPath = Path().apply {
                            traceNotchedTopEdge(
                                width = w,
                                topY = 0.75.dp.toPx(),
                                cornerRadius = cornerPx,
                                notchHalfWidth = notchHalfPx,
                                notchDepth = notchDepthPx
                            )
                        }
                        val rimDepthColor = if (isDarkMode) Color.Black.copy(alpha = 0.35f) else Color(0x160F172A)
                        val rimDepthStroke = Stroke(width = 3.2.dp.toPx())
                        val rimBrush = Brush.horizontalGradient(
                            colors = if (isDarkMode) {
                                listOf(
                                    Color.White.copy(alpha = 0.26f),
                                    MintPrimary.copy(alpha = 0.36f),
                                    Color(0xFF38BDF8).copy(alpha = 0.30f),
                                    MintPrimary.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.24f)
                                )
                            } else {
                                listOf(
                                    Color(0xFFCBD5E1),
                                    MintPrimary.copy(alpha = 0.45f),
                                    Color(0xFF38BDF8).copy(alpha = 0.34f),
                                    MintPrimary.copy(alpha = 0.45f),
                                    Color(0xFFCBD5E1)
                                )
                            }
                        )
                        val rimStroke = Stroke(width = 1.2.dp.toPx())
                        onDrawBehind {
                            drawPath(path = dockFillPath, brush = fillBrush)
                            drawPath(
                                path = topRimPath,
                                color = rimDepthColor,
                                style = rimDepthStroke
                            )
                            drawPath(
                                path = topRimPath,
                                brush = rimBrush,
                                style = rimStroke
                            )
                        }
                    }
            )

            // Navigation Tabs Row (padded above system nav bar while glass extends to very bottom)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(62.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Dashboard
                    BottomNavItem(
                        label = AppStrings.t("dashboard", language),
                        icon = Icons.Default.Dashboard,
                        isSelected = currentTab == "dashboard",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = onDashboardClick,
                        testTag = "nav_dashboard",
                        modifier = Modifier.weight(1f)
                    )

                    // 2. Transactions
                    BottomNavItem(
                        label = AppStrings.t("transactions", language),
                        icon = Icons.Default.Receipt,
                        isSelected = currentTab == "transactions",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = onTransactionsClick,
                        testTag = "nav_transactions",
                        modifier = Modifier.weight(1f)
                    )

                    // Center U-Cutout Spacer for the AI Button
                    Spacer(modifier = Modifier.weight(1.08f))

                    // 3. Reports
                    BottomNavItem(
                        label = AppStrings.t("reports", language),
                        icon = Icons.Default.Assessment,
                        isSelected = currentTab == "reports",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = onReportsClick,
                        testTag = "nav_reports",
                        modifier = Modifier.weight(1f)
                    )

                    // 4. Settings
                    BottomNavItem(
                        label = AppStrings.t("settings", language),
                        icon = Icons.Default.Settings,
                        isSelected = currentTab == "settings",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = onSettingsClick,
                        testTag = "nav_settings",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Center AI Orb nestled inside the U-cutout (isolated scope prevents dock/tabs recomposition on touch)
        CenterAiOrbButton(
            isDarkMode = isDarkMode,
            onOpenAddExpense = onOpenAddExpense,
            onOpenAiFriend = onOpenAiFriend,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

@Composable
private fun CenterAiOrbButton(
    isDarkMode: Boolean,
    onOpenAddExpense: () -> Unit,
    onOpenAiFriend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val holdScope = rememberCoroutineScope()
    val latestAddExpense by rememberUpdatedState(onOpenAddExpense)
    val latestOpenAi by rememberUpdatedState(onOpenAiFriend)
    var isPressingPlus by remember { mutableStateOf(false) }

    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressingPlus) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 480f,
            visibilityThreshold = 0.001f
        ),
        label = "plus_hold_scale"
    )
    val holdRingProgressState = animateFloatAsState(
        targetValue = if (isPressingPlus) 1f else 0f,
        animationSpec = tween(durationMillis = AI_HOLD_DELAY_MS.toInt()),
        label = "plus_hold_ring"
    )

    val orbOuterBgIdle = remember(isDarkMode) {
        Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = if (isDarkMode) 0.06f else 0.30f),
                MintPrimary.copy(alpha = if (isDarkMode) 0.08f else 0.12f),
                Color.Transparent
            )
        )
    }
    val orbOuterBgPressed = remember(isDarkMode) {
        Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = if (isDarkMode) 0.06f else 0.30f),
                MintPrimary.copy(alpha = 0.28f),
                Color.Transparent
            )
        )
    }
    val orbOuterBg = if (isPressingPlus) orbOuterBgPressed else orbOuterBgIdle
    val orbOuterBorder = remember(isDarkMode) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isDarkMode) 0.22f else 0.55f),
                MintPrimary.copy(alpha = 0.22f)
            )
        )
    }
    val orbCoreBgIdle = remember {
        Brush.linearGradient(
            listOf(MintPrimary, TealSecondary, Color(0xFF10B981))
        )
    }
    val orbCoreBgPressed = remember {
        Brush.linearGradient(
            listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA78BFA))
        )
    }
    val orbCoreBg = if (isPressingPlus) orbCoreBgPressed else orbCoreBgIdle
    val orbCoreBorder = remember {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
        )
    }
    val orbSheenBrush = remember {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        // Circular AI Orb centered cleanly in the U-cradle with uniform gap
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 32.dp)
                .size(50.dp)
                .graphicsLayer {
                    val s = pressScaleState.value
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(orbOuterBg)
                .border(
                    width = 0.9.dp,
                    brush = orbOuterBorder,
                    shape = CircleShape
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isPressingPlus = true
                        var aiTriggered = false
                        val holdJob = holdScope.launch {
                            delay(AI_HOLD_DELAY_MS)
                            aiTriggered = true
                            isPressingPlus = false
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOpenAi()
                        }
                        val up = waitForUpOrCancellation()
                        holdJob.cancel()
                        isPressingPlus = false
                        if (!aiTriggered && up != null) {
                            latestAddExpense()
                        }
                    }
                }
                .testTag("fab_add_expense")
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val ringBrush = Brush.sweepGradient(
                            listOf(MintPrimary, Color(0xFF38BDF8), Color(0xFFA78BFA), MintPrimary)
                        )
                        val ringStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        onDrawBehind {
                            val p = holdRingProgressState.value
                            if (p > 0.02f) {
                                drawArc(
                                    brush = ringBrush,
                                    startAngle = -90f,
                                    sweepAngle = 360f * p,
                                    useCenter = false,
                                    style = ringStroke
                                )
                            }
                        }
                    }
            )

            // AI Button Core
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(orbCoreBg)
                    .border(0.8.dp, orbCoreBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .size(width = 22.dp, height = 7.dp)
                        .clip(OrbSheenShape8)
                        .background(orbSheenBrush)
                )
                Text(
                    text = "AI",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                    color = Color(0xFF062322)
                )
            }
        }

        // Label tucked neatly below the U-cutout on the frosted glass bridge
        Text(
            text = if (isPressingPlus) "AI লাইভ" else "AI",
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isPressingPlus) {
                if (isDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)
            } else {
                if (isDarkMode) MintPrimary else Color(0xFF047857)
            },
            modifier = Modifier.padding(bottom = 5.dp)
        )
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    isDarkMode: Boolean,
    inactiveTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeTint = if (isDarkMode) MintPrimary else Color(0xFF047857)
    val tintColor by animateColorAsState(
        targetValue = if (isSelected) activeTint else inactiveTint,
        animationSpec = tween(durationMillis = 220, easing = AppSilkEase),
        label = "nav_item_tint"
    )
    val itemScaleState = animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = 440f,
            visibilityThreshold = 0.001f
        ),
        label = "nav_item_scale"
    )
    val selectionAlphaState = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = AppSilkEase),
        label = "nav_item_pill_alpha"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val navRipple = remember { ripple(bounded = true, color = MintPrimary) }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                val s = itemScaleState.value
                scaleX = s
                scaleY = s
            }
            .drawWithCache {
                val radiusPx = 18.dp.toPx()
                val cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx)
                val fillBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(
                            MintPrimary.copy(alpha = 0.28f),
                            MintPrimary.copy(alpha = 0.14f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.94f),
                            MintPrimary.copy(alpha = 0.16f)
                        )
                    }
                )
                val borderBrush = Brush.verticalGradient(
                    colors = if (isDarkMode) {
                        listOf(
                            Color.White.copy(alpha = 0.44f),
                            MintPrimary.copy(alpha = 0.45f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.95f),
                            MintPrimary.copy(alpha = 0.35f)
                        )
                    }
                )
                val borderStroke = Stroke(width = 1.dp.toPx())
                onDrawBehind {
                    val alpha = selectionAlphaState.value
                    if (alpha > 0.01f) {
                        drawRoundRect(
                            brush = fillBrush,
                            cornerRadius = cornerRadius,
                            alpha = alpha
                        )
                        drawRoundRect(
                            brush = borderBrush,
                            cornerRadius = cornerRadius,
                            style = borderStroke,
                            alpha = alpha
                        )
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = navRipple,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(19.dp),
                tint = tintColor
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = tintColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
