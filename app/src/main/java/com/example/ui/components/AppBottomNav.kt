package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBorder
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.Slate400
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppBottomNav(
    currentTab: String,
    onTabSelected: (String) -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenAiVoice: () -> Unit = {},
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val navBg = if (isDarkMode) DarkBackground else MaterialTheme.colorScheme.surface
    val navBorder = if (isDarkMode) DarkCardBorder else Color(0xFFE2E8F0)
    val inactiveTint = if (isDarkMode) Slate400 else Color(0xFF64748B)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentOnAdd by rememberUpdatedState(onOpenAddExpense)
    val currentOnAiVoice by rememberUpdatedState(onOpenAiVoice)

    var isHoldingCenter by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val aiTransition = rememberInfiniteTransition(label = "bottom_ai_logo")
    val aiOrbitAngle by aiTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_orbit_angle"
    )
    val aiBreathScale by aiTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_breath_scale"
    )
    val aiGlowAlpha by aiTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_glow_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(navBg)
            .navigationBarsPadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            color = navBg,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top border line only: no bottom line, no left line, no right line
                androidx.compose.material3.HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = navBorder
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Dashboard
                    BottomNavItem(
                        label = "Dashboard",
                        icon = Icons.Default.Dashboard,
                        isSelected = currentTab == "dashboard",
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
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("transactions") },
                        testTag = "nav_transactions",
                        modifier = Modifier.weight(1f)
                    )

                    // Center FAB space
                    Spacer(modifier = Modifier.weight(1.1f))

                    // 3. Reports
                    BottomNavItem(
                        label = "Reports",
                        icon = Icons.Default.Assessment,
                        isSelected = currentTab == "reports" || currentTab == "analytics",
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
                        inactiveTint = inactiveTint,
                        onClick = { onTabSelected("settings") },
                        testTag = "nav_settings",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Center AI / +Add Button: Tap to add expense, hold 0.5 second (500ms) to open AI Voice
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-13).dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .scale(if (isHoldingCenter) 1.14f else aiBreathScale)
                    .semantics {
                        onClick(label = "Add Expense") {
                            currentOnAdd()
                            true
                        }
                        onLongClick(label = "AI Voice Expense") {
                            currentOnAiVoice()
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            isHoldingCenter = true
                            holdProgress = 0f
                            var longTriggered = false
                            val holdJob = scope.launch {
                                val steps = 20
                                val stepDelay = 500L / steps
                                for (i in 1..steps) {
                                    delay(stepDelay)
                                    holdProgress = i.toFloat() / steps
                                }
                                longTriggered = true
                                isHoldingCenter = false
                                holdProgress = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnAiVoice()
                            }
                            val up = waitForUpOrCancellation()
                            holdJob.cancel()
                            isHoldingCenter = false
                            holdProgress = 0f
                            if (!longTriggered && up != null) {
                                up.consume()
                                currentOnAdd()
                            }
                        }
                    }
                    .testTag("fab_add_expense")
            ) {
                // Soft pulsing halo + orbiting AI shimmer ring
                Canvas(modifier = Modifier.size(50.dp)) {
                    drawCircle(
                        color = MintPrimary.copy(alpha = aiGlowAlpha * 0.4f),
                        radius = size.minDimension * 0.48f
                    )
                    if (holdProgress > 0f) {
                        drawArc(
                            color = Color(0xFF06B6D4),
                            startAngle = -90f,
                            sweepAngle = 360f * holdProgress,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    } else {
                        rotate(aiOrbitAngle) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        MintPrimary.copy(alpha = 0.08f),
                                        Color(0xFF06B6D4).copy(alpha = 0.85f),
                                        Color(0xFFA7F3D0),
                                        MintPrimary.copy(alpha = 0.08f)
                                    )
                                ),
                                radius = size.minDimension * 0.44f,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(MintPrimary, Color(0xFF06B6D4), Color(0xFF10B981))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AI",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF062322),
                        letterSpacing = 0.5.sp
                    )
                }
            }
            Text(
                text = if (isHoldingCenter) "AI..." else "+Add",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isHoldingCenter) Color(0xFF06B6D4) else MintPrimary
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    inactiveTint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(19.dp),
            tint = if (isSelected) MintPrimary else inactiveTint
        )
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MintPrimary else inactiveTint,
            maxLines = 1
        )
    }
}
