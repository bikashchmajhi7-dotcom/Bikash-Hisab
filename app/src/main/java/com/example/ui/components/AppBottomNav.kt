package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.TealSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AI_HOLD_DELAY_MS = 50L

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

    val glassTransition = rememberInfiniteTransition(label = "liquid_glass_dock")
    val liquidDrift by glassTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquid_caustic_drift"
    )

    val capsuleShape = RoundedCornerShape(30.dp)

    val baseGlassBrush = if (isDarkMode) {
        Brush.verticalGradient(
            listOf(
                Color(0xB8111F36),
                Color(0x9E0B1526),
                Color(0xBA09111F)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xCCF8FAFC),
                Color(0xAAE2E8F0),
                Color(0xCEFFFFFF)
            )
        )
    }

    val specularRimBrush = if (isDarkMode) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.44f),
                MintPrimary.copy(alpha = 0.34f),
                TealSecondary.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                MintPrimary.copy(alpha = 0.38f),
                TealSecondary.copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.68f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 2.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            // Floating Liquid Glass Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .align(Alignment.BottomCenter)
                    .shadow(
                        elevation = 18.dp,
                        shape = capsuleShape,
                        ambientColor = if (isDarkMode) MintPrimary.copy(alpha = 0.22f) else Color(0x400F172A),
                        spotColor = if (isDarkMode) TealSecondary.copy(alpha = 0.26f) else Color(0x330F172A)
                    )
                    .clip(capsuleShape)
                    .background(baseGlassBrush)
                    .border(width = 1.25.dp, brush = specularRimBrush, shape = capsuleShape)
            ) {
                // Internal optical liquid caustics (softly blurred on API 31+ for rich liquid depth)
                val causticModifier = Modifier
                    .fillMaxSize()
                    .let { base ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            base.blur(18.dp)
                        } else {
                            base
                        }
                    }

                Canvas(modifier = causticModifier) {
                    val w = size.width
                    val h = size.height

                    // Drifting emerald liquid lobe
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MintPrimary.copy(alpha = if (isDarkMode) 0.28f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(w * liquidDrift, h * 0.48f),
                            radius = w * 0.24f
                        ),
                        radius = w * 0.24f,
                        center = Offset(w * liquidDrift, h * 0.48f)
                    )

                    // Counter-drifting cyan refraction lobe
                    val secondX = w * (1f - liquidDrift * 0.85f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                TealSecondary.copy(alpha = if (isDarkMode) 0.22f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(secondX, h * 0.62f),
                            radius = w * 0.22f
                        ),
                        radius = w * 0.22f,
                        center = Offset(secondX, h * 0.62f)
                    )
                }

                // Convex glass meniscus highlight & bottom rim reflection (crisp, unblurred)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Top convex specular sheen along the curved glass roof
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDarkMode) 0.22f else 0.56f),
                                Color.White.copy(alpha = if (isDarkMode) 0.04f else 0.12f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h * 0.48f
                        ),
                        topLeft = Offset(3.dp.toPx(), 1.5.dp.toPx()),
                        size = Size(w - 6.dp.toPx(), h * 0.46f),
                        cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx())
                    )

                    // Subtle bottom edge caustic bounce
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                MintPrimary.copy(alpha = if (isDarkMode) 0.28f else 0.22f),
                                Color.White.copy(alpha = if (isDarkMode) 0.22f else 0.45f),
                                TealSecondary.copy(alpha = if (isDarkMode) 0.28f else 0.22f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(w * 0.12f, h - 1.5.dp.toPx()),
                        end = Offset(w * 0.88f, h - 1.5.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                // Navigation Tabs Row
                Row(
                    modifier = Modifier
                        .fillMaxSize()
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

                    // Center Add Button Spacer
                    Spacer(modifier = Modifier.weight(0.95f))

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

            // Center Liquid Glass + Button (Quick Tap -> Add Expense, 0.05s Hold -> Live Bengali AI Friend)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-11).dp)
            ) {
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
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .scale(pressScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkMode) 0.14f else 0.65f),
                                    MintPrimary.copy(alpha = if (isPressingPlus) 0.36f else if (isDarkMode) 0.12f else 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkMode) 0.42f else 0.88f),
                                    MintPrimary.copy(alpha = 0.30f)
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

                    // Glossy Liquid Add Button Core
                    Box(
                        modifier = Modifier
                            .size(42.dp)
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
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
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
                                .size(width = 26.dp, height = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.48f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tap to Add Expense, Press 0.05s for Live AI",
                            tint = Color(0xFF062322),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = if (isPressingPlus) "AI লাইভ" else "+Add",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPressingPlus) Color(0xFF38BDF8) else MintPrimary
                )
            }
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
        targetValue = if (isSelected) 1.04f else 1.0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "nav_item_scale"
    )
    val lensShape = RoundedCornerShape(22.dp)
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
                                        Color.White.copy(alpha = 0.16f),
                                        MintPrimary.copy(alpha = 0.15f),
                                        Color.White.copy(alpha = 0.05f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        MintPrimary.copy(alpha = 0.18f),
                                        Color.White.copy(alpha = 0.55f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkMode) 0.42f else 0.95f),
                                    MintPrimary.copy(alpha = 0.30f)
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
