package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.StudioTheme
import kotlin.math.roundToInt

/**
 * Horizontal 3-notch brushed anodized metallic Alert Slider rail synchronized with
 * both the Home horizontal carousel and the physical OnePlus Nord 4 hardware switch.
 */
@Composable
fun HorizontalHardwareRail(
    selectedPosition: SliderPosition,
    hardwareLivePosition: SliderPosition,
    isServiceActive: Boolean,
    onSelectPosition: (SliderPosition) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    val positions = SliderPosition.entries
    val targetIndex = positions.indexOf(selectedPosition).coerceIn(0, 2)
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "horizontalRailIndex",
    )

    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .pointerInput(selectedPosition) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulatedX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccumulatedX += dragAmount
                        },
                        onDragEnd = {
                            val step = size.width / 3f
                            val delta = (dragAccumulatedX / (step * 0.45f)).roundToInt()
                            if (delta != 0) {
                                val nextIdx = (targetIndex + delta).coerceIn(0, 2)
                                onSelectPosition(positions[nextIdx])
                            }
                            dragAccumulatedX = 0f
                        },
                    )
                },
            shape = RoundedCornerShape(22.dp),
            color = colors.railBezelOuter,
            border = BorderStroke(1.dp, colors.railBezelBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = 18.dp.toPx()
                    // Recessed machined channel
                    drawRoundRect(
                        color = colors.railTrack,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    drawRoundRect(
                        color = colors.railBezelBorder.copy(alpha = 0.55f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    val slotWidth = size.width / 3f

                    // Precision detent center markers in the recessed track
                    positions.forEachIndexed { idx, pos ->
                        val cx = slotWidth * idx + slotWidth * 0.5f
                        val cy = size.height * 0.5f
                        val isHardware = pos == hardwareLivePosition && isServiceActive
                        drawCircle(
                            color = if (isHardware) colors.onePlusRed.copy(alpha = 0.7f) else colors.railGroove.copy(alpha = 0.45f),
                            radius = if (isHardware) 3.5.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }

                    // Anodized knurled sliding switch block
                    val thumbInset = 3.dp.toPx()
                    val thumbWidth = slotWidth - thumbInset * 2f
                    val thumbHeight = size.height - thumbInset * 2f
                    val thumbLeft = thumbInset + animatedIndex * slotWidth
                    val thumbRadius = CornerRadius(15.dp.toPx(), 15.dp.toPx())

                    // Soft drop shadow beneath physical block
                    drawRoundRect(
                        color = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.12f),
                        topLeft = Offset(thumbLeft, thumbInset + 2.dp.toPx()),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = thumbRadius,
                    )

                    // Metallic gradient cap
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(colors.railThumbTop, colors.railThumbBottom),
                            startY = thumbInset,
                            endY = thumbInset + thumbHeight,
                        ),
                        topLeft = Offset(thumbLeft, thumbInset),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = thumbRadius,
                    )

                    // Specular rim
                    drawRoundRect(
                        color = colors.railThumbBorder.copy(alpha = 0.75f),
                        topLeft = Offset(thumbLeft, thumbInset),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = thumbRadius,
                        style = Stroke(width = 1.dp.toPx()),
                    )

                    // Vertical machined knurl ridges in center of thumb
                    val ridgeSpacing = 6.dp.toPx()
                    val ridgeCenter = thumbLeft + thumbWidth * 0.5f
                    val ridgeTop = thumbInset + thumbHeight * 0.28f
                    val ridgeBottom = thumbInset + thumbHeight * 0.72f
                    for (offset in -2..2) {
                        val x = ridgeCenter + offset * ridgeSpacing
                        drawLine(
                            color = colors.railGroove.copy(alpha = if (colors.isDark) 0.55f else 0.65f),
                            start = Offset(x, ridgeTop),
                            end = Offset(x, ridgeBottom),
                            strokeWidth = 1.4.dp.toPx(),
                        )
                    }
                }

                // 3 equal tap zones over the hardware track
                Row(modifier = Modifier.fillMaxSize()) {
                    positions.forEach { pos ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelectPosition(pos) },
                        )
                    }
                }
            }
        }

        // Tactile position labels aligned 1:1 under each detent
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
        ) {
            positions.forEach { pos ->
                val isSelected = pos == selectedPosition
                val isHardware = pos == hardwareLivePosition && isServiceActive
                val labelColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> colors.inkPrimary
                        else -> colors.inkTertiary
                    },
                    label = "railLabelColor",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelectPosition(pos) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isHardware) {
                        Surface(
                            modifier = Modifier.size(6.dp),
                            shape = CircleShape,
                            color = colors.onePlusRed,
                        ) {}
                        Spacer(modifier = Modifier.size(5.dp))
                    }
                    Text(
                        text = "${pos.displayName} · ${pos.nativeRingerLabel}",
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
