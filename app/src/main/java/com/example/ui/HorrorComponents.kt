package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.GraphicsQuality
import com.example.ui.theme.AgedWoodDark
import com.example.ui.theme.AgedWoodHighlight
import com.example.ui.theme.AgedWoodMid
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.BrassBright
import com.example.ui.theme.BrassGlow
import com.example.ui.theme.BrassTarnished
import com.example.ui.theme.ColdStormBlue
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrtDarkBg
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenDim
import com.example.ui.theme.Parchment
import com.example.ui.theme.WarningCrimson
import kotlin.math.abs
import kotlin.math.sin

/**
 * Aged wood & tarnished brass panel with procedural wood grain, scratches, double brass bevels,
 * and 4 corner rivets.
 */
@Composable
fun WoodBrassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    accentBorder: Color = BrassAmber,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    alpha: Float = 0.94f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = accentBorder.copy(alpha = 0.25f))
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = cornerRadius.toPx()

                // Deep aged wood base gradient
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            AgedWoodHighlight.copy(alpha = alpha),
                            AgedWoodMid.copy(alpha = alpha),
                            AgedWoodDark.copy(alpha = (alpha + 0.04f).coerceAtMost(1f))
                        )
                    ),
                    cornerRadius = CornerRadius(r, r)
                )

                // Procedural horizontal wood grain streaks
                val plankCount = (h / 18f).toInt().coerceIn(4, 34)
                for (i in 0 until plankCount) {
                    val yBase = (i + 0.5f) * (h / plankCount)
                    val path = Path().apply {
                        moveTo(0f, yBase)
                        var x = 0f
                        while (x <= w) {
                            val wobble = sin(x * 0.022f + i * 1.7f) * 2.8f + sin(x * 0.06f + i * 3.1f) * 1.1f
                            lineTo(x, yBase + wobble)
                            x += 28f
                        }
                    }
                    val tone = if (i % 3 == 0) Color(0xFF0A0604) else Color(0xFF5A3B24)
                    drawPath(
                        path = path,
                        color = tone.copy(alpha = if (i % 3 == 0) 0.24f else 0.11f),
                        style = Stroke(width = if (i % 2 == 0) 1.3f else 0.8f)
                    )
                }

                // Subtle worn diagonal scratches
                for (s in 0 until 5) {
                    val sx = w * ((s * 0.23f + 0.11f) % 0.9f)
                    val sy = h * ((s * 0.31f + 0.17f) % 0.8f)
                    drawLine(
                        color = Color(0xFFD9C3A3).copy(alpha = 0.07f),
                        start = Offset(sx, sy),
                        end = Offset(sx + 26f + s * 4f, sy + 7f),
                        strokeWidth = 0.8f
                    )
                }

                // Inner vignette shadow for recessed depth
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                        center = Offset(w / 2f, h / 2f),
                        radius = maxOf(w, h) * 0.72f
                    ),
                    cornerRadius = CornerRadius(r, r)
                )

                // Outer oxidized brass bevel border
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            accentBorder.copy(alpha = 0.85f),
                            BrassTarnished.copy(alpha = 0.75f),
                            accentBorder.copy(alpha = 0.65f)
                        )
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 2.4f)
                )

                // Inner fine hairline trim
                val inset = 5.dp.toPx()
                drawRoundRect(
                    color = BrassBright.copy(alpha = 0.22f),
                    topLeft = Offset(inset, inset),
                    size = Size((w - inset * 2).coerceAtLeast(0f), (h - inset * 2).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((r - 4f).coerceAtLeast(2f), (r - 4f).coerceAtLeast(2f)),
                    style = Stroke(width = 1f)
                )

                // 4 corner brass rivets
                val rivetOffset = 11.dp.toPx()
                val rivetR = 3.2.dp.toPx()
                val corners = listOf(
                    Offset(rivetOffset, rivetOffset),
                    Offset(w - rivetOffset, rivetOffset),
                    Offset(rivetOffset, h - rivetOffset),
                    Offset(w - rivetOffset, h - rivetOffset)
                )
                for (pt in corners) {
                    drawCircle(Color.Black.copy(alpha = 0.65f), radius = rivetR + 1.2f, center = pt + Offset(0.8f, 1.2f))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(BrassBright, BrassAmber, BrassTarnished),
                            center = pt - Offset(1f, 1f),
                            radius = rivetR * 1.4f
                        ),
                        radius = rivetR,
                        center = pt
                    )
                }
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Phosphor green CRT glass terminal panel with subtle animated scanlines & glowing neon green frame.
 */
@Composable
fun CrtPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(18.dp, shape, ambientColor = NeonGreen.copy(alpha = 0.25f), spotColor = NeonGreen.copy(alpha = 0.45f))
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0A2415), CrtDarkBg, Color(0xFF020805)),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = maxOf(w, h) * 0.78f
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
                // Subtle CRT scanlines
                var y = 0f
                while (y < h) {
                    drawLine(
                        color = NeonGreen.copy(alpha = 0.045f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f
                    )
                    y += 5f
                }
                // Glowing neon green border
                drawRoundRect(
                    color = NeonGreen.copy(alpha = 0.24f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 7f)
                )
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(NeonGreen, NeonGreenDim, NeonGreen)),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 2.2f)
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Aged warm parchment card with subtle creases & brass border for order bubbles and diary entries.
 */
@Composable
fun ParchmentCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BrassAmber,
    darkMode: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = Color.Black, spotColor = borderColor.copy(alpha = 0.3f))
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = 14.dp.toPx()
                val colors = if (darkMode) {
                    listOf(Color(0xEE2B1F17), Color(0xF21D1510))
                } else {
                    listOf(Color(0xF02E241B), Color(0xF41E1712))
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(colors),
                    cornerRadius = CornerRadius(r, r)
                )
                // Paper horizontal ledger lines
                var ly = 26f
                while (ly < h - 8f) {
                    drawLine(
                        color = Parchment.copy(alpha = 0.045f),
                        start = Offset(14f, ly),
                        end = Offset(w - 14f, ly),
                        strokeWidth = 1f
                    )
                    ly += 22f
                }
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.25f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 5f)
                )
                drawRoundRect(
                    color = borderColor.copy(alpha = 0.9f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.8f)
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Large, thumb-friendly 3D beveled brass button with spring press animation, glow rim,
 * top specular highlight, dark bottom lip, and optional custom SVG icon.
 */
@Composable
fun BrassActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = BrassAmber,
    textColor: Color = Color(0xFF1A1006),
    primary: Boolean = true,
    enabled: Boolean = true,
    minHeight: Dp = 52.dp,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.945f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "brass_btn_scale"
    )
    val shape = RoundedCornerShape(14.dp)
    val effectiveAccent = if (enabled) accentColor else Color(0xFF55524E)
    val contentCol = when {
        !enabled -> Parchment.copy(alpha = 0.4f)
        primary -> textColor
        else -> Parchment
    }

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed && enabled) 3f else 0f
            }
            .shadow(
                elevation = if (pressed) 2.dp else if (primary) 10.dp else 5.dp,
                shape = shape,
                ambientColor = effectiveAccent.copy(alpha = 0.3f),
                spotColor = effectiveAccent.copy(alpha = 0.55f)
            )
            .clip(shape)
            .drawBehind {
                val r = 14.dp.toPx()
                val w = size.width
                val h = size.height
                if (primary) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                effectiveAccent.copy(alpha = 0.98f),
                                effectiveAccent.copy(alpha = 0.85f),
                                Color.lerp(effectiveAccent, Color.Black, 0.38f)
                            )
                        ),
                        cornerRadius = CornerRadius(r, r)
                    )
                } else {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(AgedWoodHighlight.copy(alpha = 0.95f), AgedWoodDark.copy(alpha = 0.98f))
                        ),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                // Top glossy highlight edge
                drawLine(
                    color = if (primary) Color.White.copy(alpha = 0.45f) else effectiveAccent.copy(alpha = 0.35f),
                    start = Offset(r * 0.7f, 2.5f),
                    end = Offset(w - r * 0.7f, 2.5f),
                    strokeWidth = 2f
                )
                // Bottom recessed bevel lip
                drawLine(
                    color = Color.Black.copy(alpha = 0.48f),
                    start = Offset(r * 0.7f, h - 2.5f),
                    end = Offset(w - r * 0.7f, h - 2.5f),
                    strokeWidth = 3f
                )
                // Glow border
                drawRoundRect(
                    color = effectiveAccent.copy(alpha = if (pressed) 0.95f else 0.72f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = if (pressed) 2.6f else 1.7f)
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = if (primary) Color.White else effectiveAccent),
                onClick = onClick
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = if (primary) contentCol else effectiveAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentCol,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Phosphor green glowing CRT button for terminal orders, model viewer, and horror accents.
 */
@Composable
fun NeonTerminalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.945f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "neon_btn_scale"
    )
    val shape = RoundedCornerShape(12.dp)
    val rim = if (enabled) NeonGreen else Color(0xFF4A5450)
    val fg = when {
        !enabled -> Parchment.copy(alpha = 0.35f)
        active -> Color(0xFF04140B)
        else -> NeonGreen
    }

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (active && enabled) 12.dp else 4.dp,
                shape = shape,
                ambientColor = rim.copy(alpha = 0.3f),
                spotColor = rim.copy(alpha = 0.55f)
            )
            .clip(shape)
            .drawBehind {
                val r = 12.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (active && enabled) {
                            listOf(NeonGreen, Color(0xFF28B562))
                        } else {
                            listOf(Color(0xE80D2B1A), Color(0xF406150C))
                        }
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = rim.copy(alpha = if (pressed) 1f else 0.72f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = if (active || pressed) 2.2f else 1.5f)
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = NeonGreen),
                onClick = onClick
            )
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ornate brass-framed progress bar with glowing inner fill.
 */
@Composable
fun OrnateProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    fillColor: Color = BrassAmber,
    trackColor: Color = Color(0xFF140F0B),
    height: Dp = 10.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
            .border(1.dp, BrassTarnished.copy(alpha = 0.8f), RoundedCornerShape(height / 2))
            .padding(1.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.lerp(fillColor, Color.Black, 0.25f),
                            fillColor,
                            Color.lerp(fillColor, Color.White, 0.35f)
                        )
                    )
                )
        )
    }
}

/**
 * Screen-space atmospheric post-processing overlay:
 * - Warm/cold edge vignette that intensifies with deep crimson tint when sanity drops.
 * - Subtle animated procedural film grain (disabled on GraphicsQuality.LOW or reduceFlashing).
 */
@Composable
fun FilmGrainAndVignetteOverlay(
    quality: GraphicsQuality,
    sanity: Int,
    reduceFlashing: Boolean,
    modifier: Modifier = Modifier
) {
    val animateGrain = quality != GraphicsQuality.LOW && !reduceFlashing
    val phase = if (animateGrain) {
        val transition = rememberInfiniteTransition(label = "film_grain_phase")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 100f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "grain_tick"
        )
        p
    } else {
        0f
    }

    val madness = ((65 - sanity).coerceAtLeast(0) / 65f).coerceIn(0f, 1f)
    val vignetteEdge = if (madness > 0.25f) {
        Color.lerp(ColdStormBlue.copy(alpha = 0.5f), CrimsonDeep.copy(alpha = 0.72f), madness)
    } else {
        Color(0xFF04070B).copy(alpha = 0.56f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Atmospheric radial vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    vignetteEdge.copy(alpha = vignetteEdge.alpha * 0.65f),
                    Color.Black.copy(alpha = 0.68f + madness * 0.14f)
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.76f
            )
        )

        // Subtle procedural film grain specks
        if (quality != GraphicsQuality.LOW) {
            val dotCount = if (quality == GraphicsQuality.HIGH) 140 else 65
            val step = phase.toInt()
            for (i in 0 until dotCount) {
                val hx = abs(sin((i * 127.1 + step * 31.7)))
                val hy = abs(sin((i * 311.7 + step * 17.3)))
                val bright = (i + step) % 2 == 0
                val x = (hx * w).toFloat()
                val y = (hy * h).toFloat()
                val speckAlpha = if (reduceFlashing) 0.022f else (0.042f + madness * 0.025f)
                drawCircle(
                    color = if (bright) Parchment.copy(alpha = speckAlpha) else Color.Black.copy(alpha = speckAlpha * 1.4f),
                    radius = if (i % 5 == 0) 1.7f else 1.1f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

private fun Color.Companion.lerp(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}
