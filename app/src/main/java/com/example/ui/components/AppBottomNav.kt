package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AI_HOLD_DELAY_MS = 300L
private val DOCK_TOP_CORNER_RADIUS = 20.dp
private val DOCK_NOTCH_HALF_WIDTH = 48.dp
private val DOCK_NOTCH_DEPTH = 36.5.dp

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

private class LiquidNotchedDockShape(
    private val cornerRadius: Dp = DOCK_TOP_CORNER_RADIUS,
    private val notchHalfWidth: Dp = DOCK_NOTCH_HALF_WIDTH,
    private val notchDepth: Dp = DOCK_NOTCH_DEPTH
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            with(density) {
                traceNotchedTopEdge(
                    width = size.width,
                    topY = 0f,
                    cornerRadius = cornerRadius.toPx(),
                    notchHalfWidth = notchHalfWidth.toPx(),
                    notchDepth = notchDepth.toPx()
                )
            }
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun AppBottomNav(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenAiFriend: () -> Unit = {},
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val inactiveTint = if (isDarkMode) Color(0xFFB8C7D9) else Color(0xFF475569)
    val dockShape = remember { LiquidNotchedDockShape() }

    val baseGlassBrush = if (isDarkMode) {
        Brush.verticalGradient(
            listOf(
                Color(0xD6101D32),
                Color(0xE40B1525),
                Color(0xF008101D)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xDEF8FAFC),
                Color(0xEAEFF4F9),
                Color(0xF5FFFFFF)
            )
        )
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Full-bleed frosted glass bar touching left, right, and bottom edges with center U-cutout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = 6.dp,
                    shape = dockShape,
                    ambientColor = if (isDarkMode) Color(0x40000000) else Color(0x220F172A),
                    spotColor = if (isDarkMode) Color(0x33000000) else Color(0x1A0F172A)
                )
                .clip(dockShape)
                .background(baseGlassBrush)
        ) {
            // Subtle static hairline border hugging the rounded top corners and center U-cutout
            Canvas(modifier = Modifier.matchParentSize()) {
                val topRimPath = Path().apply {
                    traceNotchedTopEdge(
                        width = size.width,
                        topY = 0.75.dp.toPx(),
                        cornerRadius = DOCK_TOP_CORNER_RADIUS.toPx(),
                        notchHalfWidth = DOCK_NOTCH_HALF_WIDTH.toPx(),
                        notchDepth = DOCK_NOTCH_DEPTH.toPx()
                    )
                }
                drawPath(
                    path = topRimPath,
                    color = if (isDarkMode) Color.White.copy(alpha = 0.09f) else Color(0xFFCBD5E1).copy(alpha = 0.75f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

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
                        label = "Dashboard",
                        icon = Icons.Default.Dashboard,
                        isSelected = currentTab == "dashboard",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("dashboard") },
                        testTag = "nav_dashboard",
                        modifier = Modifier.weight(1f)
                    )

                    // 2. Transactions
                    BottomNavItem(
                        label = "Transactions",
                        icon = Icons.Default.Receipt,
                        isSelected = currentTab == "transactions",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("transactions") },
                        testTag = "nav_transactions",
                        modifier = Modifier.weight(1f)
                    )

                    // Center U-Cutout Spacer for the AI Button
                    Spacer(modifier = Modifier.weight(1.08f))

                    // 3. Reports
                    BottomNavItem(
                        label = "Reports",
                        icon = Icons.Default.Assessment,
                        isSelected = currentTab == "reports" || currentTab == "analytics",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("reports") },
                        testTag = "nav_reports",
                        modifier = Modifier.weight(1f)
                    )

                    // 4. Settings
                    BottomNavItem(
                        label = "Settings",
                        icon = Icons.Default.Settings,
                        isSelected = currentTab == "settings",
                        isDarkMode = isDarkMode,
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("settings") },
                        testTag = "nav_settings",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Center AI Orb nestled inside the U-cutout (Quick Tap -> Add Expense, 0.30s Hold -> Live AI)
        val haptics = LocalHapticFeedback.current
        val holdScope = rememberCoroutineScope()
        val latestAddExpense by rememberUpdatedState(onOpenAddExpense)
        val latestOpenAi by rememberUpdatedState(onOpenAiFriend)
        var isPressingPlus by remember { mutableStateOf(false) }

        val pressScale by animateFloatAsState(
            targetValue = if (isPressingPlus) 1.12f else 1.0f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
            label = "plus_hold_scale"
        )
        val holdRingProgress by animateFloatAsState(
            targetValue = if (isPressingPlus) 1f else 0f,
            animationSpec = tween(durationMillis = AI_HOLD_DELAY_MS.toInt()),
            label = "plus_hold_ring"
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Circular AI Orb centered cleanly in the U-cradle with uniform gap
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(bottom = 32.dp)
                    .size(50.dp)
                    .scale(pressScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDarkMode) 0.06f else 0.30f),
                                MintPrimary.copy(alpha = if (isPressingPlus) 0.28f else if (isDarkMode) 0.08f else 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDarkMode) 0.22f else 0.55f),
                                MintPrimary.copy(alpha = 0.22f)
                            )
                        ),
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
                if (holdRingProgress > 0.02f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(MintPrimary, Color(0xFF38BDF8), Color(0xFFA78BFA), MintPrimary)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * holdRingProgress,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // AI Button Core
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isPressingPlus) {
                                    listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA78BFA))
                                } else {
                                    listOf(MintPrimary, TealSecondary, Color(0xFF10B981))
                                }
                            )
                        )
                        .border(
                            0.8.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .size(width = 22.dp, height = 7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    )
                                )
                            )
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
                color = if (isPressingPlus) Color(0xFF38BDF8) else MintPrimary,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }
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
        animationSpec = tween(durationMillis = 200),
        label = "nav_item_tint"
    )
    val itemScale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "nav_item_scale"
    )
    val lensShape = RoundedCornerShape(18.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .scale(itemScale)
            .clip(lensShape)
            .then(
                if (isSelected) {
                    Modifier
                        .background(
                            Brush.verticalGradient(
                                if (isDarkMode) {
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        MintPrimary.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.03f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        MintPrimary.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.35f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkMode) 0.20f else 0.65f),
                                    MintPrimary.copy(alpha = 0.22f)
                                )
                            ),
                            shape = lensShape
                        )
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = MintPrimary),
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
