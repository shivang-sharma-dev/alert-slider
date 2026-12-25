package com.alertslider.macro.ui.design.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.alertslider.macro.ui.design.MacroColors
import kotlinx.coroutines.delay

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
private const val CONTENT_TOP_FRACTION = 0.21f
private const val COLOUR_FADE_MS = 450
private const val DRIFT_MS = 16_000L

/** The drift is slow enough that about 30 redraws a second look the same as 120. */
private const val DRIFT_FRAME_MS = 33L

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
    val glow = animateFloatAsState(palette.glow, tween(COLOUR_FADE_MS), label = "ringGlow")

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val ringWidth = min(maxWidth, maxHeight * RING_ASPECT)
        val stroke = ringWidth * STROKE_FRACTION

        Box(
            modifier = Modifier.size(ringWidth, ringWidth / RING_ASPECT),
            contentAlignment = Alignment.Center,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ShaderRing(stroke, colours, glow)
            } else {
                StillRing(ringWidth, stroke, colours, glow)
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

/** Position of the colours around the ring, from 0 to 1. Stays at 0 when animations are off. */
@Composable
private fun rememberDrift(): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) {
            // Waiting for a frame also pauses the drift while the window is not visible.
            withInfiniteAnimationFrameMillis { now ->
                phase.floatValue = ((now - start) % DRIFT_MS) / DRIFT_MS.toFloat()
            }
            delay(DRIFT_FRAME_MS - VSYNC_MARGIN_MS)
        }
    }
    return phase
}

private const val VSYNC_MARGIN_MS = 5L

/** Draws the ring, its sheen, the dark centre and the glow in a single pass. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ShaderRing(stroke: Dp, colours: List<State<Color>>, glow: State<Float>) {
    val shader = remember { RuntimeShader(RING_SHADER) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val drift = rememberDrift()
    Canvas(modifier = Modifier.fillMaxSize()) {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("stroke", stroke.toPx())
        shader.setFloatUniform("phase", drift.value)
        shader.setFloatUniform("glow", glow.value)
        shader.setColorUniform("interior", MacroColors.ringInterior.toArgb())
        colours.forEachIndexed { index, colour ->
            shader.setColorUniform("c$index", colour.value.toArgb())
        }
        val spill = size.width * GLOW_SPILL
        drawRect(
            brush = brush,
            topLeft = Offset(-spill, -spill),
            size = Size(size.width + spill * 2f, size.height + spill * 2f),
        )
    }
}

private const val GLOW_SPILL = 0.16f

/** Corner n of the palette sits at turn STOPS[n], clockwise from three o'clock. */
private const val RING_SHADER = """
    uniform float2 size;
    uniform float stroke;
    uniform float phase;
    uniform float glow;
    layout(color) uniform half4 interior;
    layout(color) uniform half4 c0;
    layout(color) uniform half4 c1;
    layout(color) uniform half4 c2;
    layout(color) uniform half4 c3;

    const float4 STOPS = float4(0.17, 0.39, 0.67, 0.87);

    // How much of each corner's colour shows at this turn. The four always add up to one.
    float4 cornerWeights(float turn) {
        float t = turn < STOPS.x ? turn + 1.0 : turn;
        float a = smoothstep(STOPS.x, STOPS.y, t);
        float b = smoothstep(STOPS.y, STOPS.z, t);
        float c = smoothstep(STOPS.z, STOPS.w, t);
        float d = smoothstep(STOPS.w, STOPS.x + 1.0, t);
        return float4(1.0 - a + d, a - b, b - c, c - d);
    }

    half4 main(float2 p) {
        float radius = size.x * 0.5;
        float2 q = p - size * 0.5;
        float straight = size.y * 0.5 - radius;
        float outside = length(float2(q.x, max(abs(q.y) - straight, 0.0))) - radius;
        float inside = -outside - stroke;

        float4 w = cornerWeights(fract(atan(q.y, q.x) / 6.2831853 - phase));
        half3 colour = c0.rgb * w.x + c1.rgb * w.y + c2.rgb * w.z + c3.rgb * w.w;

        float reach = stroke * 0.9;
        float outerEdge = clamp(1.0 + outside / reach, 0.0, 1.0);
        float innerEdge = clamp(1.0 + inside / reach, 0.0, 1.0);
        float sheen = glow * 0.5 * max(outerEdge * outerEdge * w.z, innerEdge * innerEdge * w.x);
        half3 ring = mix(colour, mix(colour, half3(1.0), 0.4), sheen * 1.6);

        float spread = size.x * 0.045;
        float halo = glow * 0.5 * exp(-outside * outside / (2.0 * spread * spread));
        float innerHalo = glow * 0.14 * exp(-inside * inside / (0.7 * spread * spread));

        float ringMask = clamp(0.5 - outside, 0.0, 1.0);
        float centreMask = clamp(0.5 + inside, 0.0, 1.0);
        half3 lit = mix(ring, mix(interior.rgb, colour, innerHalo), centreMask);
        half4 result = mix(half4(colour * halo, halo), half4(lit, 1.0), ringMask);

        // A pinch of noise hides the banding that slow gradients show on 8-bit screens.
        float noise = fract(sin(dot(p, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
        result.rgb = clamp(result.rgb + noise / 255.0, half3(0.0), half3(result.a));
        return result;
    }
"""

/** Android 12 has no runtime shaders, so it gets a simpler ring that does not move. */
@Composable
private fun StillRing(width: Dp, stroke: Dp, colours: List<State<Color>>, glow: State<Float>) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .blur(width * 0.05f, BlurredEdgeTreatment.Unbounded),
    ) {
        // Faded here rather than with Modifier.alpha, which would clip the glow.
        drawStillRing(stroke.toPx(), colours, alpha = glow.value * 0.85f)
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRoundRect(MacroColors.ringInterior, cornerRadius = CornerRadius(size.width / 2f))
        drawStillRing(stroke.toPx(), colours, alpha = 1f)
    }
}

private fun DrawScope.drawStillRing(stroke: Float, colours: List<State<Color>>, alpha: Float) {
    val (bottomRight, bottomLeft, topLeft, topRight) = colours.map { it.value }
    val seam = lerp(topRight, bottomRight, 0.43f)
    drawRoundRect(
        brush = Brush.sweepGradient(
            0f to seam,
            0.17f to bottomRight,
            0.39f to bottomLeft,
            0.67f to topLeft,
            0.87f to topRight,
            1f to seam,
        ),
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius((size.width - stroke) / 2f),
        style = Stroke(stroke),
        alpha = alpha,
    )
}
