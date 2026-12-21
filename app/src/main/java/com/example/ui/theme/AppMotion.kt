package com.example.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset

/**
 * Shared silky motion physics across Bikash Hisab for consistent 90Hz/120Hz fluidity.
 */
internal val AppSilkEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
internal val AppExitEase = CubicBezierEasing(0.32f, 0.0f, 0.24f, 1.0f)

internal fun appHorizontalOverlayEnter(divisor: Int = 5): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { it / divisor },
        animationSpec = tween(durationMillis = 270, easing = AppSilkEase)
    ) + fadeIn(tween(durationMillis = 220, easing = AppSilkEase))

internal fun appHorizontalOverlayExit(divisor: Int = 5): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { it / divisor },
        animationSpec = tween(durationMillis = 220, easing = AppExitEase)
    ) + fadeOut(tween(durationMillis = 180, easing = AppExitEase))

internal fun appFullScreenSlideEnter(): EnterTransition =
    slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = tween(durationMillis = 280, easing = AppSilkEase)
    )

internal fun appFullScreenSlideExit(): ExitTransition =
    slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(durationMillis = 240, easing = AppExitEase)
    )

internal fun appFloatingWindowEnter(): EnterTransition =
    fadeIn(tween(durationMillis = 240, easing = AppSilkEase)) +
        scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 360f
            )
        ) +
        slideInVertically(
            initialOffsetY = { it / 14 },
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 360f
            )
        )

internal fun appFloatingWindowExit(): ExitTransition =
    fadeOut(tween(durationMillis = 190, easing = AppExitEase)) +
        scaleOut(
            targetScale = 0.92f,
            animationSpec = tween(durationMillis = 210, easing = AppExitEase)
        ) +
        slideOutVertically(
            targetOffsetY = { it / 16 },
            animationSpec = tween(durationMillis = 210, easing = AppExitEase)
        )

internal fun appScrimEnter(): EnterTransition =
    fadeIn(animationSpec = tween(durationMillis = 250, easing = AppSilkEase))

internal fun appScrimExit(): ExitTransition =
    fadeOut(animationSpec = tween(durationMillis = 210, easing = AppExitEase))

internal fun appExpandPanelEnter(): EnterTransition =
    expandVertically(
        animationSpec = tween(durationMillis = 250, easing = AppSilkEase)
    ) + fadeIn(tween(durationMillis = 210, easing = AppSilkEase))

internal fun appExpandPanelExit(): ExitTransition =
    shrinkVertically(
        animationSpec = tween(durationMillis = 200, easing = AppExitEase)
    ) + fadeOut(tween(durationMillis = 160, easing = AppExitEase))

internal fun appIntOffsetSpring() = spring<IntOffset>(
    dampingRatio = 0.90f,
    stiffness = Spring.StiffnessMediumLow
)
