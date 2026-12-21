package com.example.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Pre-cached immutable color palettes so scrolled cards/pills avoid per-item lerp & list allocations
private val DarkCardTopDefault = Color(0xFF1D232E)
private val DarkCardTopHighlighted = Color(0xFF282E3A)
private val DarkCardMidDefault = Color(0xFF0B0F16)
private val DarkCardCausticDefault = Color(0xFF0A121C) // lerp(0xFF06090F, 0xFF38BDF8, 0.08f)
private val LightCardMidDefault = Color(0xFFFAFBFD)
private val LightCardCausticDefault = Color(0xFFF3FDF9) // lerp(White, MintPrimary, 0.06f)

private val DarkCardDefaultBorderColors = listOf(
    Color.White.copy(alpha = 0.22f),
    MintPrimary.copy(alpha = 0.14f),
    Color.White.copy(alpha = 0.11f)
)
private val DarkCardHighlightBorderColors = listOf(
    Color.White.copy(alpha = 0.34f),
    MintPrimary.copy(alpha = 0.30f),
    Color.White.copy(alpha = 0.11f)
)
private val LightCardDefaultBorderColors = listOf(
    Color(0xFFE2E8F0),
    Color(0xFFCBD5E1).copy(alpha = 0.72f),
    Color(0xFFE2E8F0)
)
private val DarkSideBorderDefault = Color(0xFF29383E)
private val LightSideBorderDefault = Color(0xD9CBD5E1)

private val DarkTopSegBorderColors = listOf(
    Color.White.copy(alpha = 0.22f),
    MintPrimary.copy(alpha = 0.16f),
    DarkSideBorderDefault
)
private val LightTopSegBorderColors = listOf(
    Color(0xFFE2E8F0),
    LightSideBorderDefault,
    Color(0xFFE2E8F0)
)
private val DarkBotSegBorderColors = listOf(
    DarkSideBorderDefault,
    MintPrimary.copy(alpha = 0.14f),
    Color.White.copy(alpha = 0.11f)
)
private val LightBotSegBorderColors = listOf(
    LightSideBorderDefault,
    Color(0xFFE2E8F0),
    LightSideBorderDefault
)

private val DarkHeroFillColors = listOf(
    Color(0xFF0C2B2D),
    Color(0xFF0A1018),
    Color(0xFF06090F)
)
private val LightHeroFillColors = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFEBFDF7),
    Color(0xFFF8FCFB)
)
private val DarkHeroBorderColors = listOf(
    Color.White.copy(alpha = 0.32f),
    MintPrimary.copy(alpha = 0.40f),
    Color(0xFF38BDF8).copy(alpha = 0.18f),
    Color.White.copy(alpha = 0.12f)
)
private val LightHeroBorderColors = listOf(
    Color(0xFFCBD5E1),
    MintPrimary.copy(alpha = 0.45f),
    Color(0xFF38BDF8).copy(alpha = 0.28f),
    Color(0xFFE2E8F0)
)

private val DarkPillUnselectedBorderColors = listOf(
    Color.White.copy(alpha = 0.22f),
    Color.White.copy(alpha = 0.10f)
)
private val LightPillUnselectedBorderColors = listOf(
    Color(0xFFD5DFEA),
    Color(0xFFCBD5E1)
)
private val DarkInsetDefaultFillColors = listOf(Color(0xFF111621), Color(0xFF070A10))
private val LightInsetDefaultFillColors = listOf(Color(0xFFF8FAFC), Color(0xFFEFF4F9))
private val DarkInsetDefaultBorder = Color.White.copy(alpha = 0.13f)
private val LightInsetDefaultBorder = Color(0xFFD5DFEA)
private val DarkListRowFillColors = listOf(Color(0xFF1B212C), Color(0xFF0B0F16), Color(0xFF091018))
private val LightListRowFillColors = listOf(Color(0xFFFFFFFF), Color(0xFFFAFBFD), Color(0xFFF3FCF9))
private val DarkListRowBorderColor = Color.White.copy(alpha = 0.16f)
private val LightListRowBorderColor = Color(0xFFDDE5EE)

/**
 * Ambient backdrop behind the whole app so Liquid Glass cards, pills,
 * docks, and dialogs look razor-sharp in both pure Black (Dark) and crisp White (Light) modes.
 *
 * Isolates the static radial gradient shaders on a cached [Modifier.graphicsLayer] child [Spacer]
 * so HWUI rasterizes it once into a GPU texture instead of re-running fragment shaders on scroll.
 */
@Composable
fun LiquidGlassBackdrop(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer()
                .drawWithCache {
                val w = size.width
                val h = size.height
                if (isDarkMode) {
                    val orb1Center = Offset(w * 0.14f, h * 0.09f)
                    val orb1Radius = (w * 0.68f).coerceAtLeast(1f)
                    val orb1Brush = Brush.radialGradient(
                        colors = listOf(
                            MintPrimary.copy(alpha = 0.13f),
                            Color(0xFF064E3B).copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = orb1Radius
                    )
                    val orb2Center = Offset(w * 0.90f, h * 0.24f)
                    val orb2Radius = (w * 0.60f).coerceAtLeast(1f)
                    val orb2Brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0EA5E9).copy(alpha = 0.09f),
                            Color(0xFF0284C7).copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = orb2Radius
                    )
                    val orb3Center = Offset(w * 0.82f, h * 0.88f)
                    val orb3Radius = (w * 0.62f).coerceAtLeast(1f)
                    val orb3Brush = Brush.radialGradient(
                        colors = listOf(
                            MintPrimary.copy(alpha = 0.10f),
                            Color(0xFF06B6D4).copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = orb3Center,
                        radius = orb3Radius
                    )
                    onDrawBehind {
                        drawRect(Color.Black)
                        drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                        drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                        drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
                    }
                } else {
                    val bgBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFF6F8FB),
                            Color(0xFFF3F7F6)
                        )
                    )
                    val orb1Center = Offset(w * 0.12f, h * 0.08f)
                    val orb1Radius = (w * 0.68f).coerceAtLeast(1f)
                    val orb1Brush = Brush.radialGradient(
                        colors = listOf(
                            MintPrimary.copy(alpha = 0.09f),
                            Color(0xFF5EEAD4).copy(alpha = 0.03f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = orb1Radius
                    )
                    val orb2Center = Offset(w * 0.90f, h * 0.28f)
                    val orb2Radius = (w * 0.62f).coerceAtLeast(1f)
                    val orb2Brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = orb2Radius
                    )
                    onDrawBehind {
                        drawRect(brush = bgBrush)
                        drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                        drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                    }
                }
            }
        )
        content()
    }
}

/**
 * Resolves uniform corner radius in px for [RoundedCornerShape] / [CircleShape] so Skia draws
 * via its native RRect fast-path (`drawRoundRect`) without allocating [Outline] or [Modifier.clip].
 */
private fun resolveUniformCornerRadiusPx(
    shape: Shape,
    size: Size,
    density: Density
): Float? {
    if (shape === CircleShape) {
        return (minOf(size.width, size.height) * 0.5f).coerceAtLeast(0f)
    }
    if (shape is CornerBasedShape) {
        val maxR = (minOf(size.width, size.height) * 0.5f).coerceAtLeast(0f)
        val tl = shape.topStart.toPx(size, density).coerceIn(0f, maxR)
        val tr = shape.topEnd.toPx(size, density).coerceIn(0f, maxR)
        val br = shape.bottomEnd.toPx(size, density).coerceIn(0f, maxR)
        val bl = shape.bottomStart.toPx(size, density).coerceIn(0f, maxR)
        if (kotlin.math.abs(tl - tr) < 0.5f &&
            kotlin.math.abs(tl - br) < 0.5f &&
            kotlin.math.abs(tl - bl) < 0.5f
        ) {
            return tl
        }
    }
    return null
}

private val DefaultGlassCardShape22 = RoundedCornerShape(22.dp)
private val DefaultGlassHeroShape26 = RoundedCornerShape(26.dp)
private val DefaultGlassPillShape14 = RoundedCornerShape(14.dp)
private val DefaultGlassButtonShape16 = RoundedCornerShape(16.dp)
private val DefaultGlassIconShape14 = RoundedCornerShape(14.dp)
private val DefaultGlassDialogShape28 = RoundedCornerShape(28.dp)
private val DefaultGlassInsetShape16 = RoundedCornerShape(16.dp)

/**
 * Primary Liquid Glass card container with opaque-preblended depth (zero backdrop overdraw
 * behind scrolled cards), specular top sheen, and native RRect fast-path border.
 */
fun Modifier.liquidGlassCard(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassCardShape22,
    accentTint: Color? = null,
    highlighted: Boolean = false,
    elevation: Dp = if (isDarkMode) 10.dp else 8.dp,
    clipContent: Boolean = false
): Modifier {
    val base = if (clipContent) this.clip(shape) else this
    return base.drawWithCache {
        val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
        val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
        val borderWidthPx = 1.dp.toPx()
        val halfBorder = borderWidthPx * 0.5f
        val borderStroke = Stroke(width = borderWidthPx)

        val baseFillTop = if (isDarkMode) {
            if (accentTint != null) {
                lerp(
                    Color(0xFF1A202B),
                    accentTint,
                    if (highlighted) 0.28f else 0.16f
                )
            } else {
                if (highlighted) DarkCardTopHighlighted else DarkCardTopDefault
            }
        } else {
            Color.White
        }
        val baseFillMid = if (isDarkMode) {
            if (accentTint != null) {
                lerp(Color(0xFF0C1018), accentTint, if (highlighted) 0.08f else 0.04f)
            } else {
                DarkCardMidDefault
            }
        } else {
            if (accentTint != null) {
                lerp(Color.White, accentTint, if (highlighted) 0.08f else 0.04f)
            } else {
                LightCardMidDefault
            }
        }
        val causticAccent = if (accentTint == null) {
            if (isDarkMode) DarkCardCausticDefault else LightCardCausticDefault
        } else if (isDarkMode) {
            lerp(Color(0xFF06090F), accentTint, 0.08f)
        } else {
            lerp(Color.White, accentTint, 0.06f)
        }

        val fillBrush = Brush.verticalGradient(
            0.0f to baseFillTop,
            0.24f to baseFillMid,
            1.0f to causticAccent,
            endY = size.height.coerceAtLeast(1f)
        )

        val borderColors = when {
            accentTint == null && isDarkMode -> if (highlighted) DarkCardHighlightBorderColors else DarkCardDefaultBorderColors
            accentTint == null && !isDarkMode && !highlighted -> LightCardDefaultBorderColors
            isDarkMode -> {
                val rimTint = accentTint ?: MintPrimary
                listOf(
                    Color.White.copy(alpha = if (highlighted) 0.34f else 0.22f),
                    rimTint.copy(alpha = if (accentTint != null || highlighted) 0.30f else 0.14f),
                    Color.White.copy(alpha = 0.11f)
                )
            }
            else -> {
                val rimTint = accentTint ?: Color(0xFFCBD5E1)
                listOf(
                    Color(0xFFE2E8F0),
                    rimTint.copy(alpha = if (accentTint != null || highlighted) 0.45f else 0.72f),
                    Color(0xFFE2E8F0)
                )
            }
        }
        val borderBrush = Brush.linearGradient(
            colors = borderColors,
            end = Offset(size.width, size.height)
        )

        if (uniformRadius != null) {
            val cr = CornerRadius(uniformRadius, uniformRadius)
            val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
            val innerCr = CornerRadius(innerR, innerR)
            val borderTopLeft = Offset(halfBorder, halfBorder)
            val borderSize = Size(
                (size.width - borderWidthPx).coerceAtLeast(1f),
                (size.height - borderWidthPx).coerceAtLeast(1f)
            )
            onDrawWithContent {
                drawRoundRect(brush = fillBrush, cornerRadius = cr)
                drawContent()
                drawRoundRect(
                    brush = borderBrush,
                    topLeft = borderTopLeft,
                    size = borderSize,
                    cornerRadius = innerCr,
                    style = borderStroke
                )
            }
        } else {
            val outline = fallbackOutline!!
            onDrawWithContent {
                drawOutline(outline = outline, brush = fillBrush)
                drawContent()
                drawOutline(outline = outline, brush = borderBrush, style = borderStroke)
            }
        }
    }
}

/**
 * High-speed Liquid Glass card for scrolling LazyColumn rows (Transactions / Reports).
 * Uses pre-cached fill color stops and a single-pass hairline border with zero linearGradient
 * border shader or per-row Color.lerp allocations.
 */
fun Modifier.liquidGlassListRow(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassCardShape22
): Modifier = this.drawWithCache {
    val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
    val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
    val borderWidthPx = 1.dp.toPx()
    val halfBorder = borderWidthPx * 0.5f
    val borderStroke = Stroke(width = borderWidthPx)
    val fillBrush = Brush.verticalGradient(
        colors = if (isDarkMode) DarkListRowFillColors else LightListRowFillColors,
        endY = size.height.coerceAtLeast(1f)
    )
    val borderColor = if (isDarkMode) DarkListRowBorderColor else LightListRowBorderColor

    if (uniformRadius != null) {
        val cr = CornerRadius(uniformRadius, uniformRadius)
        val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
        val innerCr = CornerRadius(innerR, innerR)
        val borderTopLeft = Offset(halfBorder, halfBorder)
        val borderSize = Size(
            (size.width - borderWidthPx).coerceAtLeast(1f),
            (size.height - borderWidthPx).coerceAtLeast(1f)
        )
        onDrawWithContent {
            drawRoundRect(brush = fillBrush, cornerRadius = cr)
            drawContent()
            drawRoundRect(
                color = borderColor,
                topLeft = borderTopLeft,
                size = borderSize,
                cornerRadius = innerCr,
                style = borderStroke
            )
        }
    } else {
        val outline = fallbackOutline!!
        onDrawWithContent {
            drawOutline(outline = outline, brush = fillBrush)
            drawContent()
            drawOutline(outline = outline, color = borderColor, style = borderStroke)
        }
    }
}

enum class GlassCardSegment {
    TOP,
    MIDDLE,
    BOTTOM,
    SINGLE
}

/**
 * Renders a seamless Liquid Glass card segment ([TOP], [MIDDLE], [BOTTOM], or [SINGLE]) so
 * multi-row cards can be split into individual LazyColumn items with zero border seams and
 * near-zero per-row draw overhead.
 */
fun Modifier.liquidGlassCardSegment(
    segment: GlassCardSegment,
    isDarkMode: Boolean,
    cornerRadius: Dp = 22.dp,
    accentTint: Color? = null,
    highlighted: Boolean = false
): Modifier {
    if (segment == GlassCardSegment.SINGLE) {
        return this.liquidGlassCard(
            isDarkMode = isDarkMode,
            shape = if (cornerRadius == 22.dp) DefaultGlassCardShape22 else RoundedCornerShape(cornerRadius),
            accentTint = accentTint,
            highlighted = highlighted
        )
    }
    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val r = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
        val borderWidthPx = 1.dp.toPx()
        val halfBorder = borderWidthPx * 0.5f
        val borderStroke = Stroke(width = borderWidthPx)

        val baseFillMid = if (isDarkMode) {
            if (accentTint != null) {
                lerp(Color(0xFF0C1018), accentTint, if (highlighted) 0.08f else 0.04f)
            } else {
                DarkCardMidDefault
            }
        } else {
            if (accentTint != null) {
                lerp(Color.White, accentTint, if (highlighted) 0.08f else 0.04f)
            } else {
                LightCardMidDefault
            }
        }

        val sideBorderColor = if (accentTint == null && !highlighted) {
            if (isDarkMode) DarkSideBorderDefault else LightSideBorderDefault
        } else if (isDarkMode) {
            val rimTint = accentTint ?: MintPrimary
            lerp(Color.White.copy(alpha = 0.18f), rimTint.copy(alpha = 0.28f), 0.4f)
        } else {
            LightSideBorderDefault
        }

        when (segment) {
            GlassCardSegment.TOP -> {
                val baseFillTop = if (isDarkMode) {
                    if (accentTint != null) {
                        lerp(Color(0xFF1A202B), accentTint, if (highlighted) 0.28f else 0.16f)
                    } else {
                        if (highlighted) DarkCardTopHighlighted else DarkCardTopDefault
                    }
                } else {
                    Color.White
                }
                val fillBrush = Brush.verticalGradient(
                    0.0f to baseFillTop,
                    0.75f to baseFillMid,
                    1.0f to baseFillMid,
                    endY = h.coerceAtLeast(1f)
                )
                val fillPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, r)
                    quadraticTo(0f, 0f, r, 0f)
                    lineTo(w - r, 0f)
                    quadraticTo(w, 0f, w, r)
                    lineTo(w, h)
                    close()
                }
                val innerR = (r - halfBorder).coerceAtLeast(0f)
                val borderPath = Path().apply {
                    moveTo(halfBorder, h)
                    lineTo(halfBorder, halfBorder + innerR)
                    quadraticTo(halfBorder, halfBorder, halfBorder + innerR, halfBorder)
                    lineTo(w - halfBorder - innerR, halfBorder)
                    quadraticTo(w - halfBorder, halfBorder, w - halfBorder, halfBorder + innerR)
                    lineTo(w - halfBorder, h)
                }
                val topBorderColors = when {
                    accentTint == null && !highlighted -> if (isDarkMode) DarkTopSegBorderColors else LightTopSegBorderColors
                    isDarkMode -> {
                        val rimTint = accentTint ?: MintPrimary
                        listOf(
                            Color.White.copy(alpha = if (highlighted) 0.34f else 0.22f),
                            rimTint.copy(alpha = 0.30f),
                            sideBorderColor
                        )
                    }
                    else -> LightTopSegBorderColors
                }
                val topBorderBrush = Brush.horizontalGradient(colors = topBorderColors)
                onDrawWithContent {
                    drawPath(path = fillPath, brush = fillBrush)
                    drawContent()
                    drawPath(path = borderPath, brush = topBorderBrush, style = borderStroke)
                }
            }
            GlassCardSegment.MIDDLE -> {
                val leftStart = Offset(halfBorder, 0f)
                val leftEnd = Offset(halfBorder, h)
                val rightStart = Offset(w - halfBorder, 0f)
                val rightEnd = Offset(w - halfBorder, h)
                onDrawWithContent {
                    drawRect(color = baseFillMid)
                    drawContent()
                    drawLine(color = sideBorderColor, start = leftStart, end = leftEnd, strokeWidth = borderWidthPx)
                    drawLine(color = sideBorderColor, start = rightStart, end = rightEnd, strokeWidth = borderWidthPx)
                }
            }
            GlassCardSegment.BOTTOM -> {
                val causticAccent = if (accentTint == null) {
                    if (isDarkMode) DarkCardCausticDefault else LightCardCausticDefault
                } else if (isDarkMode) {
                    lerp(Color(0xFF06090F), accentTint, 0.08f)
                } else {
                    lerp(Color.White, accentTint, 0.06f)
                }
                val fillBrush = Brush.verticalGradient(
                    0.0f to baseFillMid,
                    1.0f to causticAccent,
                    endY = h.coerceAtLeast(1f)
                )
                val fillPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h - r)
                    quadraticTo(w, h, w - r, h)
                    lineTo(r, h)
                    quadraticTo(0f, h, 0f, h - r)
                    close()
                }
                val innerR = (r - halfBorder).coerceAtLeast(0f)
                val borderPath = Path().apply {
                    moveTo(halfBorder, 0f)
                    lineTo(halfBorder, h - halfBorder - innerR)
                    quadraticTo(halfBorder, h - halfBorder, halfBorder + innerR, h - halfBorder)
                    lineTo(w - halfBorder - innerR, h - halfBorder)
                    quadraticTo(w - halfBorder, h - halfBorder, w - halfBorder, h - halfBorder - innerR)
                    lineTo(w - halfBorder, 0f)
                }
                val botBorderColors = when {
                    accentTint == null && !highlighted -> if (isDarkMode) DarkBotSegBorderColors else LightBotSegBorderColors
                    isDarkMode -> {
                        val rimTint = accentTint ?: MintPrimary
                        listOf(
                            sideBorderColor,
                            rimTint.copy(alpha = 0.26f),
                            Color.White.copy(alpha = 0.11f)
                        )
                    }
                    else -> LightBotSegBorderColors
                }
                val botBorderBrush = Brush.horizontalGradient(colors = botBorderColors)
                onDrawWithContent {
                    drawPath(path = fillPath, brush = fillBrush)
                    drawContent()
                    drawPath(path = borderPath, brush = botBorderBrush, style = borderStroke)
                }
            }
            GlassCardSegment.SINGLE -> onDrawWithContent { drawContent() }
        }
    }
}

/**
 * Hero Liquid Glass banner card (Dashboard, Transactions, Reports) with extra
 * emerald-cyan luminous depth and crisp top specular refraction.
 * Renders the internal radial bloom with native `drawRoundRect` — zero `clipPath` / stencil overhead.
 */
fun Modifier.liquidGlassHeroCard(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassHeroShape26,
    accentTint: Color = MintPrimary,
    clipContent: Boolean = false
): Modifier {
    val base = if (clipContent) this.clip(shape) else this
    return base.drawWithCache {
            val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
            val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
            val borderWidthPx = 1.1.dp.toPx()
            val halfBorder = borderWidthPx * 0.5f
            val borderStroke = Stroke(width = borderWidthPx)

            val fillColors = if (accentTint == MintPrimary) {
                if (isDarkMode) DarkHeroFillColors else LightHeroFillColors
            } else if (isDarkMode) {
                listOf(lerp(Color(0xFF0A141A), accentTint, 0.22f), Color(0xFF0A1018), Color(0xFF06090F))
            } else {
                listOf(Color.White, lerp(Color.White, accentTint, 0.09f), Color(0xFFF8FCFB))
            }
            val fillBrush = Brush.linearGradient(
                colors = fillColors,
                end = Offset(size.width, size.height)
            )

            val borderColors = if (accentTint == MintPrimary) {
                if (isDarkMode) DarkHeroBorderColors else LightHeroBorderColors
            } else if (isDarkMode) {
                listOf(
                    Color.White.copy(alpha = 0.32f),
                    accentTint.copy(alpha = 0.40f),
                    Color(0xFF38BDF8).copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.12f)
                )
            } else {
                listOf(
                    Color(0xFFCBD5E1),
                    accentTint.copy(alpha = 0.45f),
                    Color(0xFF38BDF8).copy(alpha = 0.28f),
                    Color(0xFFE2E8F0)
                )
            }
            val borderBrush = Brush.linearGradient(
                colors = borderColors,
                end = Offset(size.width, size.height)
            )

            val bloomCenter = Offset(size.width * 0.88f, size.height * 0.85f)
            val bloomRadius = (size.width * 0.52f).coerceAtLeast(1f)
            val bloomBrush = Brush.radialGradient(
                colors = listOf(
                    accentTint.copy(alpha = if (isDarkMode) 0.14f else 0.10f),
                    Color.Transparent
                ),
                center = bloomCenter,
                radius = bloomRadius
            )

            if (uniformRadius != null) {
                val cr = CornerRadius(uniformRadius, uniformRadius)
                val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
                val innerCr = CornerRadius(innerR, innerR)
                val borderTopLeft = Offset(halfBorder, halfBorder)
                val borderSize = Size(
                    (size.width - borderWidthPx).coerceAtLeast(1f),
                    (size.height - borderWidthPx).coerceAtLeast(1f)
                )
                onDrawWithContent {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawRoundRect(brush = bloomBrush, cornerRadius = cr)
                    drawContent()
                    drawRoundRect(
                        brush = borderBrush,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = innerCr,
                        style = borderStroke
                    )
                }
            } else {
                val outline = fallbackOutline!!
                onDrawWithContent {
                    drawOutline(outline = outline, brush = fillBrush)
                    drawOutline(outline = outline, brush = bloomBrush)
                    drawContent()
                    drawOutline(outline = outline, brush = borderBrush, style = borderStroke)
                }
            }
        }
}

/**
 * Liquid Glass pill / option / filter chip / toggle button / dropdown button.
 * Works both unselected (frosted neutral glass) and selected (luminous tinted glass lens).
 */
fun Modifier.liquidGlassPill(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassPillShape14,
    isSelected: Boolean = false,
    accentColor: Color = MintPrimary,
    clipContent: Boolean = false
): Modifier {
    val base = if (clipContent) this.clip(shape) else this
    return base.drawWithCache {
            val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
            val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
            val borderWidthPx = 1.dp.toPx()
            val halfBorder = borderWidthPx * 0.5f
            val borderStroke = Stroke(width = borderWidthPx)

            // Single-pass vertical gradient with baked-in top glass specular sheen
            val fillBrush = when {
                isSelected && isDarkMode -> Brush.verticalGradient(
                    0.0f to lerp(accentColor.copy(alpha = 0.40f), Color.White.copy(alpha = 0.40f), 0.24f),
                    0.50f to accentColor.copy(alpha = 0.26f),
                    1.0f to accentColor.copy(alpha = 0.18f),
                    endY = size.height.coerceAtLeast(1f)
                )
                isSelected && !isDarkMode -> Brush.verticalGradient(
                    0.0f to lerp(accentColor.copy(alpha = 0.22f), Color.White.copy(alpha = 0.75f), 0.35f),
                    0.50f to accentColor.copy(alpha = 0.15f),
                    1.0f to accentColor.copy(alpha = 0.10f),
                    endY = size.height.coerceAtLeast(1f)
                )
                isDarkMode -> Brush.verticalGradient(
                    0.0f to Color(0xFF232B38),
                    0.46f to Color(0xFF121824),
                    1.0f to Color(0xFF0D121B),
                    endY = size.height.coerceAtLeast(1f)
                )
                else -> Brush.verticalGradient(
                    0.0f to Color(0xFFFFFFFF),
                    0.50f to Color(0xFFFAFBFD),
                    1.0f to Color(0xFFF3F6FA),
                    endY = size.height.coerceAtLeast(1f)
                )
            }

            val borderBrush = when {
                isSelected -> Brush.linearGradient(
                    colors = listOf(
                        if (isDarkMode) Color.White.copy(alpha = 0.45f) else accentColor.copy(alpha = 0.55f),
                        accentColor.copy(alpha = 0.70f),
                        accentColor.copy(alpha = 0.35f)
                    ),
                    end = Offset(size.width, size.height)
                )
                isDarkMode -> Brush.verticalGradient(colors = DarkPillUnselectedBorderColors)
                else -> Brush.verticalGradient(colors = LightPillUnselectedBorderColors)
            }

            if (uniformRadius != null) {
                val cr = CornerRadius(uniformRadius, uniformRadius)
                val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
                val innerCr = CornerRadius(innerR, innerR)
                val borderTopLeft = Offset(halfBorder, halfBorder)
                val borderSize = Size(
                    (size.width - borderWidthPx).coerceAtLeast(1f),
                    (size.height - borderWidthPx).coerceAtLeast(1f)
                )
                onDrawWithContent {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawContent()
                    drawRoundRect(
                        brush = borderBrush,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = innerCr,
                        style = borderStroke
                    )
                }
            } else {
                val outline = fallbackOutline!!
                onDrawWithContent {
                    drawOutline(outline = outline, brush = fillBrush)
                    drawContent()
                    drawOutline(outline = outline, brush = borderBrush, style = borderStroke)
                }
            }
        }
}

/**
 * Liquid Glass primary action CTA button (e.g., Record Expense, Add Expense, Print PDF,
 * Set New Budget, Save) — luminous glossy gradient with top specular reflection.
 */
fun Modifier.liquidGlassButton(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassButtonShape16,
    accentColor: Color = MintPrimary,
    secondaryAccent: Color = Color(0xFF059669),
    clipContent: Boolean = false
): Modifier {
    val base = if (clipContent) this.clip(shape) else this
    return base.drawWithCache {
            val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
            val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
            val borderWidthPx = 1.dp.toPx()
            val halfBorder = borderWidthPx * 0.5f
            val borderStroke = Stroke(width = borderWidthPx)

            val topHighlight = lerp(accentColor, Color.White, 0.34f).copy(alpha = if (isDarkMode) 0.94f else 0.96f)
            val midColor = accentColor.copy(alpha = if (isDarkMode) 0.92f else 0.94f)
            val fillBrush = Brush.verticalGradient(
                0.0f to topHighlight,
                0.46f to midColor,
                1.0f to secondaryAccent.copy(alpha = if (isDarkMode) 0.88f else 0.92f),
                endY = size.height.coerceAtLeast(1f)
            )
            val borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.75f),
                    accentColor.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.30f)
                ),
                end = Offset(size.width, size.height)
            )

            if (uniformRadius != null) {
                val cr = CornerRadius(uniformRadius, uniformRadius)
                val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
                val innerCr = CornerRadius(innerR, innerR)
                val borderTopLeft = Offset(halfBorder, halfBorder)
                val borderSize = Size(
                    (size.width - borderWidthPx).coerceAtLeast(1f),
                    (size.height - borderWidthPx).coerceAtLeast(1f)
                )
                onDrawWithContent {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawContent()
                    drawRoundRect(
                        brush = borderBrush,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = innerCr,
                        style = borderStroke
                    )
                }
            } else {
                val outline = fallbackOutline!!
                onDrawWithContent {
                    drawOutline(outline = outline, brush = fillBrush)
                    drawContent()
                    drawOutline(outline = outline, brush = borderBrush, style = borderStroke)
                }
            }
        }
}

/**
 * Liquid Glass tinted icon badge / circular or rounded-square icon well.
 * Uses native `drawRoundRect` + single vertical gradient + crisp solid tint border
 * so list rows render 100% smoothly without per-badge shader switching.
 */
fun Modifier.liquidGlassIconBox(
    isDarkMode: Boolean,
    accentColor: Color,
    shape: Shape = DefaultGlassIconShape14
): Modifier {
    return this.drawWithCache {
        val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
        val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
        val borderWidthPx = 1.dp.toPx()
        val halfBorder = borderWidthPx * 0.5f
        val borderStroke = Stroke(width = borderWidthPx)

        val fillBrush = Brush.verticalGradient(
            0.0f to lerp(
                accentColor.copy(alpha = if (isDarkMode) 0.30f else 0.22f),
                Color.White.copy(alpha = if (isDarkMode) 0.28f else 0.65f),
                if (isDarkMode) 0.26f else 0.38f
            ),
            1.0f to accentColor.copy(alpha = if (isDarkMode) 0.13f else 0.10f),
            endY = size.height.coerceAtLeast(1f)
        )
        val borderColor = lerp(
            accentColor.copy(alpha = if (isDarkMode) 0.42f else 0.34f),
            Color.White.copy(alpha = if (isDarkMode) 0.30f else 0.55f),
            0.30f
        )

        if (uniformRadius != null) {
            val cr = CornerRadius(uniformRadius, uniformRadius)
            val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
            val innerCr = CornerRadius(innerR, innerR)
            val borderTopLeft = Offset(halfBorder, halfBorder)
            val borderSize = Size(
                (size.width - borderWidthPx).coerceAtLeast(1f),
                (size.height - borderWidthPx).coerceAtLeast(1f)
            )
            onDrawWithContent {
                drawRoundRect(brush = fillBrush, cornerRadius = cr)
                drawContent()
                drawRoundRect(
                    color = borderColor,
                    topLeft = borderTopLeft,
                    size = borderSize,
                    cornerRadius = innerCr,
                    style = borderStroke
                )
            }
        } else {
            val outline = fallbackOutline!!
            onDrawWithContent {
                drawOutline(outline = outline, brush = fillBrush)
                drawContent()
                drawOutline(outline = outline, color = borderColor, style = borderStroke)
            }
        }
    }
}

/**
 * Liquid Glass modal / dialog / sheet container with strong frosted legibility
 * and prismatic specular edge border.
 */
fun Modifier.liquidGlassDialog(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassDialogShape28,
    accentTint: Color = MintPrimary,
    clipContent: Boolean = false
): Modifier {
    val base = if (clipContent) this.clip(shape) else this
    return base.drawWithCache {
            val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
            val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
            val borderWidthPx = 1.2.dp.toPx()
            val halfBorder = borderWidthPx * 0.5f
            val borderStroke = Stroke(width = borderWidthPx)

            val fillBrush = if (isDarkMode) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF151B26),
                        Color(0xFF0A0E16),
                        Color(0xFF06080D)
                    ),
                    endY = size.height.coerceAtLeast(1f)
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFFAFBFD),
                        Color(0xFFFFFFFF)
                    ),
                    endY = size.height.coerceAtLeast(1f)
                )
            }

            val borderBrush = if (isDarkMode) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        accentTint.copy(alpha = 0.36f),
                        Color(0xFF38BDF8).copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.12f)
                    ),
                    end = Offset(size.width, size.height)
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFCBD5E1),
                        accentTint.copy(alpha = 0.40f),
                        Color(0xFFCBD5E1),
                        Color(0xFFE2E8F0)
                    ),
                    end = Offset(size.width, size.height)
                )
            }

            if (uniformRadius != null) {
                val cr = CornerRadius(uniformRadius, uniformRadius)
                val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
                val innerCr = CornerRadius(innerR, innerR)
                val borderTopLeft = Offset(halfBorder, halfBorder)
                val borderSize = Size(
                    (size.width - borderWidthPx).coerceAtLeast(1f),
                    (size.height - borderWidthPx).coerceAtLeast(1f)
                )
                onDrawWithContent {
                    drawRoundRect(brush = fillBrush, cornerRadius = cr)
                    drawContent()
                    drawRoundRect(
                        brush = borderBrush,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = innerCr,
                        style = borderStroke
                    )
                }
            } else {
                val outline = fallbackOutline!!
                onDrawWithContent {
                    drawOutline(outline = outline, brush = fillBrush)
                    drawContent()
                    drawOutline(outline = outline, brush = borderBrush, style = borderStroke)
                }
            }
        }
}

/**
 * Liquid Glass sub-surface (inset metric box, nested option row, or progress track).
 */
fun Modifier.liquidGlassInset(
    isDarkMode: Boolean,
    shape: Shape = DefaultGlassInsetShape16,
    accentTint: Color? = null
): Modifier {
    return this.drawWithCache {
        val uniformRadius = resolveUniformCornerRadiusPx(shape, size, this)
        val fallbackOutline = if (uniformRadius == null) shape.createOutline(size, layoutDirection, this) else null
        val borderWidthPx = 1.dp.toPx()
        val halfBorder = borderWidthPx * 0.5f
        val borderStroke = Stroke(width = borderWidthPx)

        val fillBrush = if (accentTint == null) {
            Brush.verticalGradient(
                colors = if (isDarkMode) DarkInsetDefaultFillColors else LightInsetDefaultFillColors,
                endY = size.height.coerceAtLeast(1f)
            )
        } else if (isDarkMode) {
            Brush.verticalGradient(
                colors = listOf(lerp(Color(0xFF10151F), accentTint, 0.12f), Color(0xFF070A10)),
                endY = size.height.coerceAtLeast(1f)
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFF8FAFC), lerp(Color(0xFFF1F5F9), accentTint, 0.08f)),
                endY = size.height.coerceAtLeast(1f)
            )
        }
        val borderColor = if (accentTint == null) {
            if (isDarkMode) DarkInsetDefaultBorder else LightInsetDefaultBorder
        } else if (isDarkMode) {
            lerp(Color.White.copy(alpha = 0.14f), accentTint.copy(alpha = 0.24f), 0.5f)
        } else {
            accentTint.copy(alpha = 0.34f)
        }

        if (uniformRadius != null) {
            val cr = CornerRadius(uniformRadius, uniformRadius)
            val innerR = (uniformRadius - halfBorder).coerceAtLeast(0f)
            val innerCr = CornerRadius(innerR, innerR)
            val borderTopLeft = Offset(halfBorder, halfBorder)
            val borderSize = Size(
                (size.width - borderWidthPx).coerceAtLeast(1f),
                (size.height - borderWidthPx).coerceAtLeast(1f)
            )
            onDrawWithContent {
                drawRoundRect(brush = fillBrush, cornerRadius = cr)
                drawContent()
                drawRoundRect(
                    color = borderColor,
                    topLeft = borderTopLeft,
                    size = borderSize,
                    cornerRadius = innerCr,
                    style = borderStroke
                )
            }
        } else {
            val outline = fallbackOutline!!
            onDrawWithContent {
                drawOutline(outline = outline, brush = fillBrush)
                drawContent()
                drawOutline(outline = outline, color = borderColor, style = borderStroke)
            }
        }
    }
}

/**
 * Single-pass pill/badge background + hairline border using cached native RRect
 * `drawRoundRect` — zero [Outline] allocations and half the modifier nodes of `.background().border()`.
 */
fun Modifier.fastGlassBadge(
    backgroundColor: Color,
    borderColor: Color,
    cornerRadius: Dp = 8.dp,
    borderWidth: Dp = 0.8.dp
): Modifier = this.drawWithCache {
    val r = cornerRadius.toPx().coerceIn(0f, minOf(size.width, size.height) * 0.5f)
    val cr = CornerRadius(r, r)
    val bw = borderWidth.toPx()
    val halfBw = bw * 0.5f
    val innerR = (r - halfBw).coerceAtLeast(0f)
    val innerCr = CornerRadius(innerR, innerR)
    val borderTopLeft = Offset(halfBw, halfBw)
    val borderSize = Size(
        (size.width - bw).coerceAtLeast(1f),
        (size.height - bw).coerceAtLeast(1f)
    )
    val stroke = Stroke(width = bw)
    onDrawBehind {
        drawRoundRect(color = backgroundColor, cornerRadius = cr)
        drawRoundRect(
            color = borderColor,
            topLeft = borderTopLeft,
            size = borderSize,
            cornerRadius = innerCr,
            style = stroke
        )
    }
}

/**
 * Liquid Glass DropdownMenu background container color.
 */
fun liquidGlassDropdownBg(isDarkMode: Boolean): Color =
    if (isDarkMode) Color(0xF50E121A) else Color(0xFAFFFFFF)

/**
 * Standardized Liquid Glass OutlinedTextField colors for dark and light modes.
 */
@Composable
fun liquidGlassTextFieldColors(
    isDarkMode: Boolean,
    accentColor: Color = MintPrimary
): TextFieldColors {
    val textColor = if (isDarkMode) Color.White else SlateTextPrimary
    val mutedColor = if (isDarkMode) Color(0xFF94A3B8) else Slate600
    val resolvedAccent = if (!isDarkMode && accentColor == MintPrimary) MintDark else accentColor
    val containerColor = if (isDarkMode) Color.White.copy(alpha = 0.06f) else Color(0xFFFFFFFF)
    val unfocusedBorder = if (isDarkMode) Color.White.copy(alpha = 0.22f) else Color(0xFFCBD5E1)
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        focusedBorderColor = resolvedAccent.copy(alpha = 0.90f),
        unfocusedBorderColor = unfocusedBorder,
        focusedLabelColor = resolvedAccent,
        unfocusedLabelColor = mutedColor,
        focusedPlaceholderColor = mutedColor,
        unfocusedPlaceholderColor = mutedColor,
        cursorColor = resolvedAccent
    )
}
