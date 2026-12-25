package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.min
import com.alertslider.macro.ui.design.MacroColors

/**
 * Four colours placed around the ring, clockwise from the bottom right. A single-colour action
 * alternates a bright and a muted shade, which is what gives the ring its lit look.
 */
@Immutable
data class RingPalette(
    val bottomRight: Color,
    val bottomLeft: Color,
    val topLeft: Color,
    val topRight: Color,
    val glow: Float = 1f,
) {
    companion object {
        fun of(bright: Color, muted: Color, glow: Float = 1f) =
            RingPalette(bright, muted, bright, muted, glow)

        val Rainbow = RingPalette(
            bottomRight = Color(0xFFEFB07C),
            bottomLeft = Color(0xFFB08CF5),
            topLeft = Color(0xFF9BF0F2),
            topRight = Color(0xFFA6F58A),
        )
    }
}

private const val RING_ASPECT = 0.515f
private const val STROKE_FRACTION = 0.149f
private const val GLOW_FRACTION = 0.05f
private const val CONTENT_TOP_FRACTION = 0.21f
private const val COLOUR_FADE_MS = 450
private const val DRIFT_MS = 16_000
private const val SHEEN_LAYERS = 10
private const val SHEEN_ALPHA = 0.06f
private const val SWEEP_STEPS = 32

/**
 * The glowing pill ring. It takes the largest size that fits its constraints and lays out
 * [content] inside the dark centre, starting at a fixed height so icons line up between actions.
 */
@Composable
fun ActionRing(
    palette: RingPalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val fade = tween<Color>(COLOUR_FADE_MS)
    val colours = listOf(
        animateColorAsState(palette.bottomRight, fade, label = "ringBottomRight"),
        animateColorAsState(palette.bottomLeft, fade, label = "ringBottomLeft"),
        animateColorAsState(palette.topLeft, fade, label = "ringTopLeft"),
        animateColorAsState(palette.topRight, fade, label = "ringTopRight"),
    )
    val glow by animateFloatAsState(palette.glow, tween(COLOUR_FADE_MS), label = "ringGlow")

    // Compose holds this still when system animations are off or the window is not visible.
    val drift = rememberInfiniteTransition(label = "ringDrift").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DRIFT_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "ringDriftPhase",
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val ringWidth = min(maxWidth, maxHeight * RING_ASPECT)
        val stroke = ringWidth * STROKE_FRACTION

        Box(
            modifier = Modifier.size(ringWidth, ringWidth / RING_ASPECT),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(ringWidth * GLOW_FRACTION, BlurredEdgeTreatment.Unbounded),
            ) {
                // Faded here rather than with Modifier.alpha, which would clip the glow.
                drawRing(stroke.toPx(), sweep(colours.map { it.value }, drift.value), alpha = glow * 0.85f)
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = stroke.toPx()
                drawInterior(strokePx)
                drawRing(strokePx, sweep(colours.map { it.value }, drift.value))
                drawSheen(strokePx, colours, drift.value, glow)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(stroke)
                    .padding(top = ringWidth / RING_ASPECT * CONTENT_TOP_FRACTION),
                contentAlignment = Alignment.TopCenter,
                content = content,
            )
        }
    }
}

private fun DrawScope.drawRing(stroke: Float, brush: Brush, alpha: Float = 1f) {
    val radius = (size.width - stroke) / 2f
    drawRoundRect(
        brush = brush,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(stroke),
        alpha = alpha,
    )
}

private fun DrawScope.drawInterior(stroke: Float) {
    // Overlaps the ring slightly so no backdrop shows through the seam.
    val inset = stroke * 0.9f
    val radius = (size.width - inset * 2f) / 2f
    drawRoundRect(
        color = MacroColors.ringInterior,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        cornerRadius = CornerRadius(radius, radius),
    )
}

/** Soft light along the outer top-left and inner bottom-right edges, clipped to the ring. */
private fun DrawScope.drawSheen(
    stroke: Float,
    colours: List<State<Color>>,
    phase: Float,
    strength: Float,
) {
    if (strength <= 0f) return
    val outer = pill(0f)
    val inner = pill(stroke)
    val ring = Path().apply { op(outer, inner, PathOperation.Difference) }
    val light = colours.map { lerp(it.value, Color.White, 0.35f) }
    val clear = light.map { it.copy(alpha = 0f) }
    val outerBrush = sweep(listOf(clear[0], clear[1], light[2], clear[3]), phase)
    val innerBrush = sweep(listOf(light[0], clear[1], clear[2], clear[3]), phase)
    clipPath(ring) {
        repeat(SHEEN_LAYERS) { layer ->
            val width = stroke * 0.9f * (layer + 1) / SHEEN_LAYERS
            drawPath(outer, outerBrush, alpha = SHEEN_ALPHA * strength, style = Stroke(width))
            drawPath(inner, innerBrush, alpha = SHEEN_ALPHA * strength, style = Stroke(width))
        }
    }
}

private fun DrawScope.pill(inset: Float): Path {
    val radius = (size.width - inset * 2f) / 2f
    return Path().apply {
        addRoundRect(
            RoundRect(
                left = inset,
                top = inset,
                right = size.width - inset,
                bottom = size.height - inset,
                cornerRadius = CornerRadius(radius, radius),
            ),
        )
    }
}

/** Sweep gradient through [corners], turned clockwise by [phase] of a full circle. */
private fun sweep(corners: List<Color>, phase: Float): Brush = object : ShaderBrush() {
    override fun createShader(size: Size) = SweepGradientShader(
        center = Offset(size.width / 2f, size.height / 2f),
        colors = List(SWEEP_STEPS + 1) { step -> colourAt(corners, step / SWEEP_STEPS.toFloat() - phase) },
        colorStops = List(SWEEP_STEPS + 1) { step -> step / SWEEP_STEPS.toFloat() },
    )
}

/** Where each palette corner sits, as a clockwise turn from three o'clock. */
private val CORNER_TURNS = floatArrayOf(0.17f, 0.39f, 0.67f, 0.87f)

private fun colourAt(corners: List<Color>, turn: Float): Color {
    val position = turn.mod(1f)
    val from = CORNER_TURNS.indexOfLast { it <= position }.let { if (it < 0) corners.lastIndex else it }
    val to = (from + 1) % corners.size
    val span = (CORNER_TURNS[to] - CORNER_TURNS[from]).mod(1f)
    return lerp(corners[from], corners[to], (position - CORNER_TURNS[from]).mod(1f) / span)
}
