package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserNote
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

// Core Premium Dark Neon Glassmorphism Palette matching the reference design
internal val NeonPureBlack = Color(0xFF000000)
internal val NeonGold = Color(0xFFFFB800)
internal val NeonGoldBright = Color(0xFFFFD65A)
internal val NeonEmerald = Color(0xFF10F5A0)
internal val NeonEmeraldDeep = Color(0xFF05C46B)
internal val NeonBlue = Color(0xFF18A0FF)
internal val NeonPurple = Color(0xFFC026FF)
internal val NeonCyan = Color(0xFF00E5FF)
internal val NeonLime = Color(0xFF84E818)
internal val NeonCoral = Color(0xFFFF3366)

internal val NeonLightBackdrop = Color(0xFFF3F7FA)
internal val NeonEmeraldLightText = Color(0xFF047857)
internal val NeonGoldLightText = Color(0xFFB45309)
internal val NeonCoralLightText = Color(0xFFBE123C)

@Immutable
internal data class NeonCardPalette(
    val key: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val pillBg: Color,
    val iconTint: Color,
    val lightAccent: Color = primary,
    val pillBrush: Brush = Brush.horizontalGradient(
        colors = listOf(
            pillBg.copy(alpha = 0.88f),
            primary.copy(alpha = 0.28f)
        )
    ),
    val pillBorderColor: Color = primary.copy(alpha = 0.72f)
) {
    fun pillBrushFor(isDarkMode: Boolean): Brush = if (isDarkMode) {
        pillBrush
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                primary.copy(alpha = 0.18f),
                lightAccent.copy(alpha = 0.10f)
            )
        )
    }

    fun pillBorderFor(isDarkMode: Boolean): Color =
        if (isDarkMode) pillBorderColor else lightAccent.copy(alpha = 0.45f)

    fun pillTextColor(isDarkMode: Boolean): Color =
        if (isDarkMode) Color.White else lightAccent

    fun iconTintFor(isDarkMode: Boolean): Color =
        if (isDarkMode) iconTint else lightAccent
}

internal val NotesNeonPalettes = listOf(
    NeonCardPalette(
        key = "AMBER",
        label = "Gold",
        primary = NeonGold,
        secondary = Color(0xFFFF7A00),
        pillBg = Color(0xFF6B4708),
        iconTint = Color(0xFFFFE07A),
        lightAccent = Color(0xFFB45309)
    ),
    NeonCardPalette(
        key = "MINT",
        label = "Emerald",
        primary = NeonEmerald,
        secondary = Color(0xFF00B86B),
        pillBg = Color(0xFF145E2A),
        iconTint = Color(0xFF8BFFB0),
        lightAccent = Color(0xFF047857)
    ),
    NeonCardPalette(
        key = "SKY",
        label = "Blue",
        primary = NeonBlue,
        secondary = Color(0xFF0066FF),
        pillBg = Color(0xFF0C4A7E),
        iconTint = Color(0xFF8CD8FF),
        lightAccent = Color(0xFF0369A1)
    ),
    NeonCardPalette(
        key = "VIOLET",
        label = "Purple",
        primary = NeonPurple,
        secondary = Color(0xFF7C3AED),
        pillBg = Color(0xFF56197A),
        iconTint = Color(0xFFF09BFF),
        lightAccent = Color(0xFF7E22CE)
    ),
    NeonCardPalette(
        key = "CYAN",
        label = "Cyan",
        primary = NeonCyan,
        secondary = Color(0xFF009FB7),
        pillBg = Color(0xFF0B4D59),
        iconTint = Color(0xFF7FF7FF),
        lightAccent = Color(0xFF0E7490)
    ),
    NeonCardPalette(
        key = "GOLD",
        label = "Lime",
        primary = NeonLime,
        secondary = Color(0xFF22C55E),
        pillBg = Color(0xFF285912),
        iconTint = Color(0xFFD0FF66),
        lightAccent = Color(0xFF3F6212)
    ),
    NeonCardPalette(
        key = "CORAL",
        label = "Coral",
        primary = NeonCoral,
        secondary = Color(0xFFFF6B35),
        pillBg = Color(0xFF6B142C),
        iconTint = Color(0xFFFF9BB3),
        lightAccent = Color(0xFFBE123C)
    ),
    NeonCardPalette(
        key = "CRIMSON",
        label = "Red",
        primary = Color(0xFFFF3B30),
        secondary = Color(0xFFDC2626),
        pillBg = Color(0xFF6E1111),
        iconTint = Color(0xFFFF948F),
        lightAccent = Color(0xFFB91C1C)
    ),
    NeonCardPalette(
        key = "ROSE",
        label = "Rose",
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFE11D48),
        pillBg = Color(0xFF66182A),
        iconTint = Color(0xFFFECDD3),
        lightAccent = Color(0xFFBE123C)
    ),
    NeonCardPalette(
        key = "ORANGE",
        label = "Orange",
        primary = Color(0xFFFF7A00),
        secondary = Color(0xFFEA580C),
        pillBg = Color(0xFF6B2D04),
        iconTint = Color(0xFFFDBA74),
        lightAccent = Color(0xFFC2410C)
    ),
    NeonCardPalette(
        key = "PEACH",
        label = "Peach",
        primary = Color(0xFFFDBA74),
        secondary = Color(0xFFF97316),
        pillBg = Color(0xFF663814),
        iconTint = Color(0xFFFED7AA),
        lightAccent = Color(0xFFC2410C)
    ),
    NeonCardPalette(
        key = "YELLOW",
        label = "Yellow",
        primary = Color(0xFFFACC15),
        secondary = Color(0xFFEAB308),
        pillBg = Color(0xFF5C4806),
        iconTint = Color(0xFFFEF08A),
        lightAccent = Color(0xFFA16207)
    ),
    NeonCardPalette(
        key = "TEAL",
        label = "Teal",
        primary = Color(0xFF14B8A6),
        secondary = Color(0xFF0D9488),
        pillBg = Color(0xFF0B4A44),
        iconTint = Color(0xFF99F6E4),
        lightAccent = Color(0xFF0F766E)
    ),
    NeonCardPalette(
        key = "AQUA",
        label = "Aqua",
        primary = Color(0xFF2DD4BF),
        secondary = Color(0xFF06B6D4),
        pillBg = Color(0xFF0B4F4B),
        iconTint = Color(0xFFA5F3FC),
        lightAccent = Color(0xFF0E7490)
    ),
    NeonCardPalette(
        key = "INDIGO",
        label = "Indigo",
        primary = Color(0xFF6366F1),
        secondary = Color(0xFF4F46E5),
        pillBg = Color(0xFF22216B),
        iconTint = Color(0xFFC7D2FE),
        lightAccent = Color(0xFF4338CA)
    ),
    NeonCardPalette(
        key = "ROYAL",
        label = "Royal",
        primary = Color(0xFF3B82F6),
        secondary = Color(0xFF2563EB),
        pillBg = Color(0xFF11326E),
        iconTint = Color(0xFFBFDBFE),
        lightAccent = Color(0xFF1D4ED8)
    ),
    NeonCardPalette(
        key = "LAVENDER",
        label = "Lavender",
        primary = Color(0xFFA78BFA),
        secondary = Color(0xFF7C3AED),
        pillBg = Color(0xFF3B2475),
        iconTint = Color(0xFFDDD6FE),
        lightAccent = Color(0xFF6D28D9)
    ),
    NeonCardPalette(
        key = "MAGENTA",
        label = "Magenta",
        primary = Color(0xFFEC4899),
        secondary = Color(0xFFDB2777),
        pillBg = Color(0xFF66123C),
        iconTint = Color(0xFFFBCFE8),
        lightAccent = Color(0xFFBE185D)
    ),
    NeonCardPalette(
        key = "COPPER",
        label = "Copper",
        primary = Color(0xFFD97706),
        secondary = Color(0xFFB45309),
        pillBg = Color(0xFF5C2F06),
        iconTint = Color(0xFFFDE68A),
        lightAccent = Color(0xFF92400E)
    ),
    NeonCardPalette(
        key = "SILVER",
        label = "Silver",
        primary = Color(0xFFCBD5E1),
        secondary = Color(0xFF64748B),
        pillBg = Color(0xFF2C3544),
        iconTint = Color(0xFFE2E8F0),
        lightAccent = Color(0xFF334155)
    )
)

private val SignatureNeonPalettes = listOf(
    NotesNeonPalettes[0], // Gold
    NotesNeonPalettes[1], // Emerald
    NotesNeonPalettes[2], // Blue
    NotesNeonPalettes[3], // Purple
    NotesNeonPalettes[4]  // Cyan
)

/**
 * Resolves a vibrant neon palette for every note without mutating stored data.
 * Explicit user-chosen colorKeys map directly; legacy DEFAULT notes deterministically
 * cycle through the signature Gold, Emerald, Blue, Purple, Cyan (and Lime for Finance)
 * palette so every card looks vivid and distinct immediately.
 */
internal fun resolveNoteNeonPalette(note: UserNote, fallbackIndex: Int = 0): NeonCardPalette {
    val key = note.colorKey
    if (!key.equals("DEFAULT", ignoreCase = true)) {
        NotesNeonPalettes.firstOrNull { it.key.equals(key, ignoreCase = true) }?.let { return it }
    }

    if (note.category.equals("Finance", ignoreCase = true)) {
        return NotesNeonPalettes[5] // Finance lime-emerald neon like reference card #6
    }
    val idx = if (fallbackIndex >= 0) {
        fallbackIndex % SignatureNeonPalettes.size
    } else {
        abs(note.id.hashCode()) % SignatureNeonPalettes.size
    }
    return SignatureNeonPalettes[idx]
}

internal fun categoryIconFor(category: String): ImageVector = when (category.lowercase()) {
    "personal" -> Icons.Default.Person
    "work" -> Icons.Default.Work
    "finance" -> Icons.Default.AttachMoney
    "ideas" -> Icons.Default.Lightbulb
    "shopping" -> Icons.Default.ShoppingCart
    else -> Icons.AutoMirrored.Filled.Label
}

/**
 * Pure black (#000000) background with subtle emerald and golden ambient lighting
 * plus delicate bottom neon silk light ribbons matching the reference image.
 *
 * All [Brush] and [Path] geometry is cached via [Modifier.drawWithCache]; only the
 * draw-phase alpha is read from [breathAlphaProvider], eliminating 60/90/120Hz recompositions.
 */
@Composable
internal fun NotesNeonBackdrop(
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDarkMode) NeonPureBlack else NeonLightBackdrop)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val bloomMult = if (isDarkMode) 1f else 0.55f

                    val c1 = Offset(w * 0.16f, h * 0.055f)
                    val r1 = (w * 0.56f).coerceAtLeast(1f)
                    val b1 = Brush.radialGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = 0.16f * bloomMult),
                            NeonEmeraldDeep.copy(alpha = 0.05f * bloomMult),
                            Color.Transparent
                        ),
                        center = c1,
                        radius = r1
                    )

                    val c2 = Offset(w * 0.88f, h * 0.06f)
                    val r2 = (w * 0.50f).coerceAtLeast(1f)
                    val b2 = Brush.radialGradient(
                        colors = listOf(
                            NeonGold.copy(alpha = 0.14f * bloomMult),
                            Color(0xFFFF7A00).copy(alpha = 0.04f * bloomMult),
                            Color.Transparent
                        ),
                        center = c2,
                        radius = r2
                    )

                    val c3 = Offset(w * 0.08f, h * 0.96f)
                    val r3 = (w * 0.58f).coerceAtLeast(1f)
                    val b3 = Brush.radialGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = 0.22f * bloomMult),
                            NeonCyan.copy(alpha = 0.06f * bloomMult),
                            Color.Transparent
                        ),
                        center = c3,
                        radius = r3
                    )

                    val c4 = Offset(w * 0.82f, h * 0.95f)
                    val r4 = (w * 0.56f).coerceAtLeast(1f)
                    val b4 = Brush.radialGradient(
                        colors = listOf(
                            NeonGold.copy(alpha = 0.20f * bloomMult),
                            NeonEmerald.copy(alpha = 0.07f * bloomMult),
                            Color.Transparent
                        ),
                        center = c4,
                        radius = r4
                    )

                    val leftWave = Path().apply {
                        moveTo(-w * 0.06f, h * 0.88f)
                        cubicTo(w * 0.08f, h * 0.94f, w * 0.22f, h * 0.97f, w * 0.42f, h * 1.01f)
                    }
                    val leftStrokeSharp = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    val leftStrokeGlow = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    val leftBrushSharp = Brush.horizontalGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = if (isDarkMode) 0.55f else 0.34f),
                            NeonCyan.copy(alpha = if (isDarkMode) 0.22f else 0.16f),
                            Color.Transparent
                        )
                    )
                    val leftBrushGlow = Brush.horizontalGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = if (isDarkMode) 0.18f else 0.10f),
                            Color.Transparent
                        )
                    )

                    val rightWave = Path().apply {
                        moveTo(w * 0.56f, h * 0.99f)
                        cubicTo(w * 0.78f, h * 0.97f, w * 0.92f, h * 0.95f, w * 1.05f, h * 0.91f)
                    }
                    val rightStrokeSharp = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    val rightStrokeGlow = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    val rightBrushSharp = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NeonGold.copy(alpha = if (isDarkMode) 0.42f else 0.28f),
                            NeonGoldBright.copy(alpha = if (isDarkMode) 0.65f else 0.35f)
                        )
                    )
                    val rightBrushGlow = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            NeonGold.copy(alpha = if (isDarkMode) 0.16f else 0.08f)
                        )
                    )

                    onDrawBehind {
                        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
                        drawCircle(brush = b1, radius = r1, center = c1, alpha = alpha)
                        drawCircle(brush = b2, radius = r2, center = c2, alpha = alpha)
                        drawCircle(brush = b3, radius = r3, center = c3, alpha = alpha)
                        drawCircle(brush = b4, radius = r4, center = c4, alpha = alpha)

                        drawPath(path = leftWave, brush = leftBrushSharp, alpha = alpha, style = leftStrokeSharp)
                        drawPath(path = leftWave, brush = leftBrushGlow, alpha = alpha, style = leftStrokeGlow)
                        drawPath(path = rightWave, brush = rightBrushSharp, alpha = alpha, style = rightStrokeSharp)
                        drawPath(path = rightWave, brush = rightBrushGlow, alpha = alpha, style = rightStrokeGlow)
                    }
                }
        )
        content()
    }
}

@Composable
internal fun NotesNeonBackdrop(
    breathAlpha: Float,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) = NotesNeonBackdrop(
    breathAlphaProvider = { breathAlpha },
    isDarkMode = isDarkMode,
    modifier = modifier,
    content = content
)

/**
 * Premium liquid glass header panel with dual emerald & golden neon border,
 * soft outer bloom, and internal sweeping silk light waves.
 */
internal fun Modifier.neonHeaderGlass(
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 28.dp
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val rPx = cornerRadius.toPx()
    val r = CornerRadius(rPx, rPx)
    val glowMult = if (isDarkMode) 1f else 0.40f
    val glowBorder = Brush.linearGradient(
        colors = listOf(
            NeonEmerald.copy(alpha = 0.34f * glowMult),
            NeonEmerald.copy(alpha = 0.10f * glowMult),
            NeonGold.copy(alpha = 0.18f * glowMult),
            NeonGold.copy(alpha = 0.36f * glowMult)
        ),
        start = Offset(0f, 0f),
        end = Offset(w, h)
    )
    val outerStroke = Stroke(width = 8.dp.toPx())
    val innerStroke = Stroke(width = 3.5.dp.toPx())

    val clipRRectPath = Path().apply {
        addRoundRect(RoundRect(0f, 0f, w, h, rPx, rPx))
    }

    val bgBrush = if (isDarkMode) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0A1916).copy(alpha = 0.92f),
                Color(0xFF0B0E13).copy(alpha = 0.92f),
                Color(0xFF15120A).copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFF0FDF8).copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.95f),
                Color(0xFFFFFBEB).copy(alpha = 0.95f)
            )
        )
    }

    val emeraldRibbon = Path().apply {
        moveTo(w * 0.32f, h * 1.05f)
        cubicTo(w * 0.56f, h * 0.78f, w * 0.65f, h * 0.24f, w * 0.88f, -h * 0.08f)
        lineTo(w, -h * 0.08f)
        lineTo(w, h * 0.35f)
        cubicTo(w * 0.76f, h * 0.42f, w * 0.64f, h * 0.86f, w * 0.42f, h * 1.05f)
        close()
    }
    val emeraldRibbonBrush = Brush.linearGradient(
        colors = listOf(
            NeonEmerald.copy(alpha = if (isDarkMode) 0.14f else 0.10f),
            NeonEmerald.copy(alpha = 0.03f),
            Color.Transparent
        ),
        start = Offset(w * 0.75f, 0f),
        end = Offset(w * 0.35f, h)
    )

    val goldRibbon = Path().apply {
        moveTo(w * 0.44f, h * 1.02f)
        cubicTo(w * 0.64f, h * 0.84f, w * 0.76f, h * 0.16f, w * 0.98f, h * 0.02f)
    }
    val goldRibbonBrush = Brush.horizontalGradient(
        colors = listOf(
            NeonGold.copy(alpha = 0.06f),
            NeonGold.copy(alpha = if (isDarkMode) 0.48f else 0.32f),
            NeonGoldBright.copy(alpha = if (isDarkMode) 0.70f else 0.42f)
        )
    )
    val goldStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

    val topSheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDarkMode) 0.10f else 0.55f),
            Color.Transparent
        ),
        endY = (h * 0.48f).coerceAtLeast(1f)
    )

    val rimBrush = if (isDarkMode) {
        Brush.linearGradient(
            colors = listOf(
                NeonEmerald.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.42f),
                NeonGold.copy(alpha = 0.55f),
                NeonGoldBright.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.25f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h * 0.4f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF10B981).copy(alpha = 0.60f),
                Color(0xFFCBD5E1).copy(alpha = 0.85f),
                Color(0xFFF59E0B).copy(alpha = 0.55f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h * 0.4f)
        )
    }
    val rimStroke = Stroke(width = 1.4.dp.toPx())

    onDrawWithContent {
        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
        drawRoundRect(brush = glowBorder, cornerRadius = r, alpha = alpha, style = outerStroke)
        drawRoundRect(brush = glowBorder, cornerRadius = r, alpha = alpha, style = innerStroke)
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        clipPath(clipRRectPath) {
            drawPath(path = emeraldRibbon, brush = emeraldRibbonBrush, alpha = alpha)
            drawPath(path = goldRibbon, brush = goldRibbonBrush, alpha = alpha, style = goldStroke)
        }
        drawRoundRect(brush = topSheenBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, alpha = alpha, style = rimStroke)
    }
}

internal fun Modifier.neonHeaderGlass(
    breathAlpha: Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 28.dp
): Modifier = neonHeaderGlass(
    breathAlphaProvider = { breathAlpha },
    isDarkMode = isDarkMode,
    cornerRadius = cornerRadius
)

/**
 * Rounded transparent glass search bar with subtle emerald-cyan neon edge glow.
 */
internal fun Modifier.neonSearchBarGlass(
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 24.dp
): Modifier = this.drawWithCache {
    val r = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val glowMult = if (isDarkMode) 1f else 0.40f
    val glowBrush = Brush.horizontalGradient(
        colors = listOf(
            NeonEmerald.copy(alpha = 0.20f * glowMult),
            NeonCyan.copy(alpha = 0.08f * glowMult),
            NeonEmerald.copy(alpha = 0.20f * glowMult)
        )
    )
    val glowStroke = Stroke(width = 5.dp.toPx())
    val bgBrush = if (isDarkMode) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A1416).copy(alpha = 0.88f),
                Color(0xFF050A0D).copy(alpha = 0.92f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFF3F8FA).copy(alpha = 0.96f)
            )
        )
    }
    val rimBrush = if (isDarkMode) {
        Brush.horizontalGradient(
            colors = listOf(
                NeonEmerald.copy(alpha = 0.85f),
                Color.White.copy(alpha = 0.26f),
                NeonEmerald.copy(alpha = 0.78f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF10B981).copy(alpha = 0.55f),
                Color(0xFFCBD5E1).copy(alpha = 0.90f),
                Color(0xFF10B981).copy(alpha = 0.50f)
            )
        )
    }
    val rimStroke = Stroke(width = 1.25.dp.toPx())
    onDrawWithContent {
        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
        drawRoundRect(brush = glowBrush, cornerRadius = r, alpha = alpha, style = glowStroke)
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, alpha = alpha, style = rimStroke)
    }
}

internal fun Modifier.neonSearchBarGlass(
    breathAlpha: Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 24.dp
): Modifier = neonSearchBarGlass(
    breathAlphaProvider = { breathAlpha },
    isDarkMode = isDarkMode,
    cornerRadius = cornerRadius
)

/**
 * Two-column Note Card surface: rounded 26dp corners, transparent glass,
 * vibrant colorful neon border with soft outer halo, and flowing silk light waves
 * sweeping across the lower-right corner.
 */
internal fun Modifier.neonNoteCardGlass(
    palette: NeonCardPalette,
    breathAlphaProvider: () -> Float,
    isPinned: Boolean = false,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 26.dp
): Modifier = this.drawWithCache {
    val w = size.width
    val h = size.height
    val rPx = cornerRadius.toPx()
    val r = CornerRadius(rPx, rPx)
    val haloStrength = (if (isPinned) 1.0f else 0.85f) * (if (isDarkMode) 1f else 0.36f)
    val haloBrush = Brush.linearGradient(
        colors = listOf(
            palette.primary.copy(alpha = 0.34f * haloStrength),
            palette.primary.copy(alpha = 0.06f * haloStrength),
            palette.secondary.copy(alpha = 0.14f * haloStrength),
            palette.primary.copy(alpha = 0.36f * haloStrength)
        ),
        start = Offset(0f, 0f),
        end = Offset(w, h)
    )
    val outerStroke = Stroke(width = 7.dp.toPx())
    val innerStroke = Stroke(width = 3.dp.toPx())

    val clipRRectPath = Path().apply {
        addRoundRect(RoundRect(0f, 0f, w, h, rPx, rPx))
    }

    val bgBrush = if (isDarkMode) {
        Brush.linearGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.13f),
                Color(0xFF070A0F).copy(alpha = 0.94f),
                Color(0xFF05070B).copy(alpha = 0.96f),
                palette.primary.copy(alpha = 0.10f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color(0xFFFAFBFD),
                Color(0xFFF6F9FC)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    }

    val bloomCenter = Offset(w * 0.14f, h * 0.12f)
    val bloomRadius = (w * 0.58f).coerceAtLeast(1f)
    val bloomBrush = Brush.radialGradient(
        colors = listOf(
            palette.primary.copy(alpha = if (isDarkMode) 0.22f else 0.14f),
            Color.Transparent
        ),
        center = bloomCenter,
        radius = bloomRadius
    )

    val glowFill = Path().apply {
        moveTo(w * 0.22f, h * 1.02f)
        cubicTo(w * 0.56f, h * 0.88f, w * 0.78f, h * 0.62f, w * 1.04f, h * 0.42f)
        lineTo(w * 1.04f, h * 1.04f)
        close()
    }
    val glowFillBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            palette.secondary.copy(alpha = if (isDarkMode) 0.16f else 0.10f),
            palette.primary.copy(alpha = if (isDarkMode) 0.30f else 0.18f)
        ),
        start = Offset(w * 0.3f, h * 0.9f),
        end = Offset(w, h * 0.55f)
    )

    val wave1 = Path().apply {
        moveTo(w * 0.24f, h * 1.02f)
        cubicTo(w * 0.54f, h * 0.88f, w * 0.76f, h * 0.66f, w * 1.03f, h * 0.46f)
    }
    val wave1SharpBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            palette.primary.copy(alpha = if (isDarkMode) 0.70f else 0.45f),
            if (isDarkMode) Color.White.copy(alpha = 0.85f) else palette.lightAccent.copy(alpha = 0.45f)
        )
    )
    val wave1SharpStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    val wave1GlowBrush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            palette.primary.copy(alpha = if (isDarkMode) 0.28f else 0.14f)
        )
    )
    val wave1GlowStroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)

    val wave2 = Path().apply {
        moveTo(w * 0.46f, h * 1.03f)
        cubicTo(w * 0.70f, h * 0.91f, w * 0.86f, h * 0.78f, w * 1.04f, h * 0.64f)
    }
    val wave2Brush = Brush.horizontalGradient(
        colors = listOf(
            Color.Transparent,
            palette.primary.copy(alpha = if (isDarkMode) 0.52f else 0.32f),
            if (isDarkMode) palette.iconTint.copy(alpha = 0.72f) else palette.lightAccent.copy(alpha = 0.42f)
        )
    )
    val wave2Stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)

    val topSheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDarkMode) 0.08f else 0.55f),
            Color.Transparent
        ),
        endY = (h * 0.34f).coerceAtLeast(1f)
    )

    val rimBrush = if (isDarkMode) {
        Brush.linearGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.98f),
                Color.White.copy(alpha = 0.36f),
                palette.secondary.copy(alpha = 0.30f),
                palette.primary.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.22f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                palette.lightAccent.copy(alpha = 0.62f),
                palette.primary.copy(alpha = 0.48f),
                Color(0xFFCBD5E1).copy(alpha = 0.85f),
                palette.lightAccent.copy(alpha = 0.55f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    }
    val rimStroke = Stroke(width = if (isDarkMode) 1.45.dp.toPx() else 1.25.dp.toPx())

    onDrawWithContent {
        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
        drawRoundRect(brush = haloBrush, cornerRadius = r, alpha = alpha, style = outerStroke)
        drawRoundRect(brush = haloBrush, cornerRadius = r, alpha = alpha, style = innerStroke)
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        clipPath(clipRRectPath) {
            drawCircle(brush = bloomBrush, radius = bloomRadius, center = bloomCenter, alpha = alpha)
            drawPath(path = glowFill, brush = glowFillBrush, alpha = alpha)
            drawPath(path = wave1, brush = wave1SharpBrush, alpha = alpha, style = wave1SharpStroke)
            drawPath(path = wave1, brush = wave1GlowBrush, alpha = alpha, style = wave1GlowStroke)
            drawPath(path = wave2, brush = wave2Brush, alpha = alpha, style = wave2Stroke)
        }
        drawRoundRect(brush = topSheenBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, alpha = alpha, style = rimStroke)
    }
}

internal fun Modifier.neonNoteCardGlass(
    palette: NeonCardPalette,
    breathAlpha: Float,
    isPinned: Boolean = false,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 26.dp
): Modifier = neonNoteCardGlass(
    palette = palette,
    breathAlphaProvider = { breathAlpha },
    isPinned = isPinned,
    isDarkMode = isDarkMode,
    cornerRadius = cornerRadius
)

/**
 * Tactile spring press scale animation for cards and neon buttons.
 * Uses [LayoutModifierNode] + `placeWithLayer` for zero-composition, render-thread scaling.
 */
internal fun Modifier.neonPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = this then NeonPressScaleElement(interactionSource, pressedScale)

private data class NeonPressScaleElement(
    val interactionSource: MutableInteractionSource,
    val pressedScale: Float
) : ModifierNodeElement<NeonPressScaleNode>() {
    override fun create(): NeonPressScaleNode = NeonPressScaleNode(interactionSource, pressedScale)

    override fun update(node: NeonPressScaleNode) {
        node.updateConfig(interactionSource, pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "neonPressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class NeonPressScaleNode(
    private var interactionSource: MutableInteractionSource,
    private var pressedScale: Float
) : Modifier.Node(), LayoutModifierNode {
    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    fun updateConfig(newSource: MutableInteractionSource, newPressedScale: Float) {
        pressedScale = newPressedScale
        if (newSource !== interactionSource) {
            interactionSource = newSource
            startCollecting()
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        animJob?.cancel()
        collectJob = coroutineScope.launch {
            scaleAnim.snapTo(1f)
            val activePresses = ArrayList<PressInteraction.Press>(2)
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val target = if (activePresses.isNotEmpty()) pressedScale else 1f
                animJob?.cancel()
                animJob = launch {
                    scaleAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = 460f,
                            visibilityThreshold = 0.001f
                        )
                    )
                }
            }
        }
    }

    override fun onDetach() {
        collectJob?.cancel()
        animJob?.cancel()
        collectJob = null
        animJob = null
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }
}

/**
 * Sleek Emerald Liquid Glass primary CTA pill button for "New Note", "Save", and primary actions.
 */
internal fun Modifier.neonGoldEmeraldButton(
    breathAlphaProvider: () -> Float,
    cornerRadius: Dp = 28.dp
): Modifier = this.drawWithCache {
    val r = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val outerBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF34D399).copy(alpha = 0.22f),
            NeonEmerald.copy(alpha = 0.28f)
        )
    )
    val innerBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF6EE7B7).copy(alpha = 0.30f),
            NeonEmerald.copy(alpha = 0.34f)
        )
    )
    val outerStroke = Stroke(width = 7.dp.toPx())
    val innerStroke = Stroke(width = 3.dp.toPx())
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF16C784),
            Color(0xFF0B9E66),
            Color(0xFF066E47)
        )
    )
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.30f),
            Color.Transparent
        ),
        endY = (size.height * 0.44f).coerceAtLeast(1f)
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.62f),
            Color(0xFF34D399).copy(alpha = 0.90f)
        )
    )
    val rimStroke = Stroke(width = 1.35.dp.toPx())
    onDrawWithContent {
        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
        drawRoundRect(brush = outerBrush, cornerRadius = r, alpha = alpha, style = outerStroke)
        drawRoundRect(brush = innerBrush, cornerRadius = r, alpha = alpha, style = innerStroke)
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        drawRoundRect(brush = sheenBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, style = rimStroke)
    }
}

internal fun Modifier.neonGoldEmeraldButton(
    breathAlpha: Float,
    cornerRadius: Dp = 28.dp
): Modifier = neonGoldEmeraldButton(breathAlphaProvider = { breathAlpha }, cornerRadius = cornerRadius)

/**
 * Dark translucent glass Checklist button with glowing emerald-cyan bottom halo.
 */
internal fun Modifier.neonChecklistButton(
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 28.dp
): Modifier = this.drawWithCache {
    val r = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val glowMult = if (isDarkMode) 1f else 0.42f
    val glowBrush = Brush.verticalGradient(
        colors = listOf(
            NeonCyan.copy(alpha = 0.14f * glowMult),
            NeonEmerald.copy(alpha = 0.34f * glowMult)
        )
    )
    val glowStroke = Stroke(width = 8.dp.toPx())
    val bgBrush = if (isDarkMode) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0E171A).copy(alpha = 0.92f),
                Color(0xFF071316).copy(alpha = 0.96f),
                Color(0xFF082221).copy(alpha = 0.96f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White,
                Color(0xFFF0FDF8)
            )
        )
    }
    val sheenBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDarkMode) 0.10f else 0.50f),
            Color.Transparent
        ),
        endY = (size.height * 0.45f).coerceAtLeast(1f)
    )
    val rimBrush = if (isDarkMode) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f),
                NeonCyan.copy(alpha = 0.75f),
                NeonEmerald.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFCBD5E1),
                NeonEmeraldLightText.copy(alpha = 0.55f)
            )
        )
    }
    val rimStroke = Stroke(width = 1.35.dp.toPx())
    onDrawWithContent {
        val alpha = breathAlphaProvider().coerceIn(0f, 1f)
        drawRoundRect(brush = glowBrush, cornerRadius = r, alpha = alpha, style = glowStroke)
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        drawRoundRect(brush = sheenBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, alpha = alpha, style = rimStroke)
    }
}

internal fun Modifier.neonChecklistButton(
    breathAlpha: Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 28.dp
): Modifier = neonChecklistButton(
    breathAlphaProvider = { breathAlpha },
    isDarkMode = isDarkMode,
    cornerRadius = cornerRadius
)

/**
 * Compact rounded glass category chip with glowing active neon border & ambient fill.
 */
internal fun Modifier.neonCategoryChip(
    isActive: Boolean,
    accentColor: Color,
    breathAlphaProvider: () -> Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 22.dp
): Modifier = this.drawWithCache {
    val r = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val haloBrush = if (isActive) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isDarkMode) 0.40f else 0.20f),
                accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.12f)
            )
        )
    } else null
    val haloStroke = Stroke(width = 7.dp.toPx())
    val bgBrush = when {
        isActive && isDarkMode -> Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.34f),
                Color(0xFF1A1408).copy(alpha = 0.92f),
                accentColor.copy(alpha = 0.22f)
            )
        )
        isActive && !isDarkMode -> Brush.verticalGradient(
            colors = listOf(
                Color.White,
                accentColor.copy(alpha = 0.14f)
            )
        )
        !isActive && isDarkMode -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF131820).copy(alpha = 0.86f),
                Color(0xFF0A0D12).copy(alpha = 0.92f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFF3F6FA).copy(alpha = 0.96f)
            )
        )
    }
    val rimBrush = when {
        isActive && isDarkMode -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.98f),
                accentColor.copy(alpha = 0.80f)
            )
        )
        isActive && !isDarkMode -> Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.90f),
                accentColor.copy(alpha = 0.65f)
            )
        )
        !isActive && isDarkMode -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.10f)
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFCBD5E1),
                Color(0xFFE2E8F0)
            )
        )
    }
    val rimStroke = Stroke(width = if (isActive) 1.6.dp.toPx() else 1.dp.toPx())
    onDrawWithContent {
        val alpha = if (isActive) breathAlphaProvider().coerceIn(0f, 1f) else 1f
        if (haloBrush != null) {
            drawRoundRect(brush = haloBrush, cornerRadius = r, alpha = alpha, style = haloStroke)
        }
        drawRoundRect(brush = bgBrush, cornerRadius = r)
        drawContent()
        drawRoundRect(brush = rimBrush, cornerRadius = r, alpha = alpha, style = rimStroke)
    }
}

internal fun Modifier.neonCategoryChip(
    isActive: Boolean,
    accentColor: Color,
    breathAlpha: Float,
    isDarkMode: Boolean = true,
    cornerRadius: Dp = 22.dp
): Modifier = neonCategoryChip(
    isActive = isActive,
    accentColor = accentColor,
    breathAlphaProvider = { breathAlpha },
    isDarkMode = isDarkMode,
    cornerRadius = cornerRadius
)

internal fun Modifier.neonInnerDivider(color: Color = Color.White.copy(alpha = 0.11f)): Modifier =
    this.drawWithCache {
        val y = size.height / 2f
        val start = Offset(0f, y)
        val end = Offset(size.width, y)
        val strokePx = 0.8.dp.toPx()
        onDrawBehind {
            drawLine(
                color = color,
                start = start,
                end = end,
                strokeWidth = strokePx
            )
        }
    }
