package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private val HeroZoomInEase = CubicBezierEasing(0.18f, 0.96f, 0.28f, 1.0f)
private val HeroZoomOutEase = CubicBezierEasing(0.28f, 0.0f, 0.24f, 1.0f)

/**
 * Orchestrates the smooth Glassmorphism Zoom transition from a Note Card's
 * window bounds into the full-screen Note Editor (and cleanly reverses on close):
 * 1. Smooth gradual zoom-in from card bounds to full screen.
 * 2. Frosted translucent glassmorphism surface + subtle specular rim highlight.
 * 3. Seamless crossfade + centered scale morph into NoteEditorOverlay without re-layout.
 * 4. Synchronized fade/recession of the underlying Notes screen (driven via [heroProgress]).
 */
@Composable
internal fun NoteHeroTransitionContainer(
    isOpen: Boolean,
    isHostVisible: Boolean,
    heroProgress: Animatable<Float, AnimationVector1D>,
    sourceRectWindowProvider: () -> Rect?,
    rootPosInWindow: Offset,
    rootSize: IntSize,
    sourceCornerRadius: Dp = 26.dp,
    isDarkMode: Boolean = true,
    onAnimationSettledClosed: () -> Unit,
    content: @Composable () -> Unit
) {
    LaunchedEffect(isOpen) {
        if (isOpen) {
            heroProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 470,
                    easing = HeroZoomInEase
                )
            )
        } else if (isHostVisible || heroProgress.value > 0.001f) {
            heroProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 380,
                    easing = HeroZoomOutEase
                )
            )
            onAnimationSettledClosed()
        }
    }

    if (!isHostVisible) return

    val density = LocalDensity.current
    val sourceCornerPx = with(density) { sourceCornerRadius.toPx() }
    val innerBevelPx = with(density) { 1.15.dp.toPx() }

    val cardClipPath = remember { Path() }

    val resolveLocalSourceRect = remember(rootPosInWindow, rootSize) {
        {
            val w = rootSize.width.toFloat().coerceAtLeast(1f)
            val h = rootSize.height.toFloat().coerceAtLeast(1f)
            val winRect = sourceRectWindowProvider()
            if (winRect != null && winRect.width > 4f && winRect.height > 4f) {
                val local = winRect.translate(-rootPosInWindow)
                Rect(
                    left = local.left.coerceIn(-w * 0.25f, w * 0.95f),
                    top = local.top.coerceIn(-h * 0.25f, h * 0.95f),
                    right = local.right.coerceAtLeast(local.left + 24f).coerceIn(24f, w * 1.25f),
                    bottom = local.bottom.coerceAtLeast(local.top + 24f).coerceIn(24f, h * 1.25f)
                )
            } else {
                Rect(
                    left = w * 0.14f,
                    top = h * 0.34f,
                    right = w * 0.86f,
                    bottom = h * 0.66f
                )
            }
        }
    }

    // Full-screen Backdrop Scrim + Expanding Frosted Glass Container + Editor Content
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isOpen) {}
            .drawWithContent {
                val p = heroProgress.value.coerceIn(0f, 1f)
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)

                // Backdrop scrim smoothly darkens the fading Notes screen behind the glass card
                if (p < 0.998f) {
                    val scrimAlpha = (p * if (isDarkMode) 0.78f else 0.48f).coerceIn(0f, 0.85f)
                    if (scrimAlpha > 0.002f) {
                        drawRect(
                            color = if (isDarkMode) {
                                Color(0xFF05080D).copy(alpha = scrimAlpha)
                            } else {
                                Color(0xFF0F172A).copy(alpha = scrimAlpha)
                            }
                        )
                    }
                }

                // When settled completely open, draw content cleanly with zero extra shader layers
                if (p >= 0.998f) {
                    drawContent()
                    return@drawWithContent
                }

                val src = resolveLocalSourceRect()
                val curLeft = lerp(src.left, 0f, p)
                val curTop = lerp(src.top, 0f, p)
                val curRight = lerp(src.right, w, p)
                val curBottom = lerp(src.bottom, h, p)
                val curW = (curRight - curLeft).coerceAtLeast(1f)
                val curH = (curBottom - curTop).coerceAtLeast(1f)
                val cornerPhase = (p * 1.10f).coerceIn(0f, 1f)
                val curCorner = lerp(sourceCornerPx, 0f, cornerPhase)
                val cr = CornerRadius(curCorner, curCorner)
                val cardTopLeft = Offset(curLeft, curTop)
                val cardSize = Size(curW, curH)

                val rawBell = sin(p * PI).toFloat().coerceAtLeast(0f)
                val glassEdgeIntensity = (rawBell.pow(0.65f) * 1.08f).coerceIn(0f, 1f)

                cardClipPath.reset()
                cardClipPath.addRoundRect(
                    RoundRect(
                        left = curLeft,
                        top = curTop,
                        right = curRight,
                        bottom = curBottom,
                        cornerRadius = cr
                    )
                )

                clipPath(cardClipPath) {
                    // Clean translucent frosted glass surface during zoom transition
                    val glassAlpha = ((1f - p) * 0.74f + rawBell * 0.30f).coerceIn(0f, 0.90f)
                    if (glassAlpha > 0.01f) {
                        val glassBrush = if (isDarkMode) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF131A24).copy(alpha = glassAlpha * 0.90f),
                                    Color(0xFF0A0E14).copy(alpha = glassAlpha * 0.86f),
                                    Color(0xFF111822).copy(alpha = glassAlpha * 0.92f)
                                ),
                                start = cardTopLeft,
                                end = Offset(curRight, curBottom)
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFFFFF).copy(alpha = glassAlpha * 0.92f),
                                    Color(0xFFF1F5F9).copy(alpha = glassAlpha * 0.86f),
                                    Color(0xFFF8FAFC).copy(alpha = glassAlpha * 0.92f)
                                ),
                                start = cardTopLeft,
                                end = Offset(curRight, curBottom)
                            )
                        }
                        drawRect(brush = glassBrush, topLeft = cardTopLeft, size = cardSize)

                        // Subtle neutral frosted glass top sheen
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (if (isDarkMode) 0.12f else 0.42f) * glassEdgeIntensity),
                                    Color.Transparent
                                ),
                                startY = curTop,
                                endY = curTop + curH * 0.34f
                            ),
                            topLeft = cardTopLeft,
                            size = Size(curW, curH * 0.34f)
                        )
                    }

                    // Smooth crossfading + zooming NoteEditorOverlay inside the clipped glass frame
                    this@drawWithContent.drawContent()
                }

                // Delicate clear glass specular rim over the expanding card edge
                if (glassEdgeIntensity > 0.01f) {
                    val glassRimBrush = if (isDarkMode) {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f * glassEdgeIntensity),
                                Color.White.copy(alpha = 0.12f * glassEdgeIntensity),
                                Color.White.copy(alpha = 0.30f * glassEdgeIntensity)
                            ),
                            start = cardTopLeft,
                            end = Offset(curRight, curBottom)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * glassEdgeIntensity),
                                Color(0xFFCBD5E1).copy(alpha = 0.55f * glassEdgeIntensity),
                                Color.White.copy(alpha = 0.72f * glassEdgeIntensity)
                            ),
                            start = cardTopLeft,
                            end = Offset(curRight, curBottom)
                        )
                    }
                    drawRoundRect(
                        brush = glassRimBrush,
                        topLeft = Offset(curLeft + innerBevelPx * 0.5f, curTop + innerBevelPx * 0.5f),
                        size = Size(
                            (curW - innerBevelPx).coerceAtLeast(1f),
                            (curH - innerBevelPx).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(
                            (curCorner - innerBevelPx * 0.5f).coerceAtLeast(0f),
                            (curCorner - innerBevelPx * 0.5f).coerceAtLeast(0f)
                        ),
                        style = Stroke(width = innerBevelPx)
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = heroProgress.value.coerceIn(0f, 1f)
                    if (p < 0.998f) {
                        val w = size.width.coerceAtLeast(1f)
                        val h = size.height.coerceAtLeast(1f)
                        val src = resolveLocalSourceRect()
                        val zoomScale = lerp(0.84f, 1.0f, p)
                        val editorAlpha = ((p - 0.14f) / 0.58f).coerceIn(0f, 1f)
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = (src.center.x - w * 0.5f) * (1f - p)
                        translationY = (src.center.y - h * 0.5f) * (1f - p)
                        alpha = editorAlpha
                    }
                }
        ) {
            content()
        }
    }
}
