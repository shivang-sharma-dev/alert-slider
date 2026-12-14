package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.IosDivider
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosGreen
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosLabelTertiary
import com.alertslider.macro.ui.design.IosSurface

/**
 * Full-height Apple iOS Control Center dark layout featuring a custom Canvas-drawn
 * metallic OnePlus Alert Slider paired with a single grouped iOS Settings container.
 */
@Composable
fun SliderHardwareVisual(
    currentPosition: SliderPosition,
    configuration: SliderConfiguration,
    onPositionClicked: (SliderPosition) -> Unit,
    onTestPosition: (SliderPosition) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val thumbFraction by animateFloatAsState(
        targetValue = when (currentPosition) {
            SliderPosition.TOP -> 0f
            SliderPosition.MIDDLE -> 0.5f
            SliderPosition.BOTTOM -> 1f
        },
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 440f),
        label = "hardwareThumbFraction",
    )

    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Left: Custom Canvas-drawn anodized metallic hardware Alert Slider
        Canvas(
            modifier = Modifier
                .width(64.dp)
                .fillMaxHeight(),
        ) {
            val w = size.width
            val h = size.height
            val outerCorner = CornerRadius(w / 2f, w / 2f)

            // Outer machined titanium housing with subtle horizontal sheen
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF1A1A1C),
                        Color(0xFF2D2D31),
                        Color(0xFF1C1C1F),
                        Color(0xFF121214),
                    ),
                ),
                cornerRadius = outerCorner,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.04f),
                    ),
                ),
                cornerRadius = outerCorner,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Recessed inner track channel
            val channelPad = 8.dp.toPx()
            val channelW = w - channelPad * 2f
            val channelH = h - channelPad * 2f
            val channelCorner = CornerRadius(channelW / 2f, channelW / 2f)

            drawRoundRect(
                color = Color(0xFF070708),
                topLeft = Offset(channelPad, channelPad),
                size = Size(channelW, channelH),
                cornerRadius = channelCorner,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.05f),
                topLeft = Offset(channelPad, channelPad),
                size = Size(channelW, channelH),
                cornerRadius = channelCorner,
                style = Stroke(width = 0.75.dp.toPx()),
            )

            // Engraved detent markers (Top / Middle / Bottom)
            val thumbH = (channelH * 0.28f).coerceAtLeast(56.dp.toPx())
            val travelH = (channelH - thumbH - 4.dp.toPx()).coerceAtLeast(1f)
            val centerX = w / 2f
            listOf(0f, 0.5f, 1f).forEach { frac ->
                val dotY = channelPad + 2.dp.toPx() + (travelH * frac) + (thumbH / 2f)
                drawCircle(
                    color = Color(0xFF3A3A3E),
                    radius = 2.5.dp.toPx(),
                    center = Offset(centerX, dotY),
                )
            }

            // 3D-shaded brushed-silver knurled physical toggle switch
            val thumbPad = 3.dp.toPx()
            val thumbX = channelPad + thumbPad
            val thumbW = channelW - thumbPad * 2f
            val thumbY = channelPad + 2.dp.toPx() + (travelH * thumbFraction)
            val thumbCorner = CornerRadius(thumbW / 2f, thumbW / 2f)

            // Drop shadow under thumb
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset(thumbX, thumbY + 3.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )

            // Brushed aluminum body
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF8E8E93),
                        Color(0xFFE5E5EA),
                        Color(0xFFF2F2F7),
                        Color(0xFFAEAEB2),
                        Color(0xFF636366),
                    ),
                ),
                topLeft = Offset(thumbX, thumbY),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )

            // Specular highlight rim on the metallic switch
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.75f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.25f),
                    ),
                ),
                topLeft = Offset(thumbX, thumbY),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
                style = Stroke(width = 1.dp.toPx()),
            )

            // Precision horizontal knurling grooves
            val grooveCount = 5
            val grooveSpan = thumbH * 0.34f
            val grooveStartY = thumbY + (thumbH - grooveSpan) / 2f
            val grooveMarginX = thumbW * 0.24f
            for (i in 0 until grooveCount) {
                val y = grooveStartY + (grooveSpan * i / (grooveCount - 1))
                drawLine(
                    color = Color.Black.copy(alpha = 0.38f),
                    start = Offset(thumbX + grooveMarginX, y),
                    end = Offset(thumbX + thumbW - grooveMarginX, y),
                    strokeWidth = 1.3.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(thumbX + grooveMarginX, y + 1.1.dp.toPx()),
                    end = Offset(thumbX + thumbW - grooveMarginX, y + 1.1.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
        }

        // Right: Single unified iOS grouped dark container (#1C1C1E) with hairline dividers
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            color = IosSurface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SliderPosition.entries.forEachIndexed { index, pos ->
                    val slot = configuration.slotFor(pos)
                    val isSelected = pos == currentPosition
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF252529) else IosSurface,
                        label = "iosSlotBg",
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(rowBg)
                            .clickable { onPositionClicked(pos) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) IosLabelPrimary else IosElevated),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = slot.action.icon(),
                                contentDescription = null,
                                tint = if (isSelected) {
                                    Color.Black
                                } else if (slot.action is SliderAction.None) {
                                    IosLabelSecondary
                                } else {
                                    IosLabelPrimary
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = pos.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IosLabelPrimary,
                                )
                                Text(
                                    text = pos.nativeRingerLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosLabelSecondary,
                                )
                                if (slot.restorePreviousRingerMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(IosGreen),
                                    )
                                }
                            }

                            Text(
                                text = slot.action.shortSummary(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (slot.action is SliderAction.None) {
                                    IosLabelSecondary
                                } else {
                                    Color(0xFFD1D1D6)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (slot.restorePreviousRingerMode || slot.wakeScreenForLaunch) {
                                val meta = buildList {
                                    if (slot.restorePreviousRingerMode) add("Macro Restore")
                                    if (slot.wakeScreenForLaunch) add("Wake Screen")
                                }.joinToString(" • ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slot.restorePreviousRingerMode) IosGreen else IosLabelTertiary,
                                )
                            }
                        }

                        if (slot.action !is SliderAction.None) {
                            Surface(
                                shape = CircleShape,
                                color = IosElevated,
                                onClick = { onTestPosition(pos) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Test ${pos.displayName}",
                                        tint = IosLabelPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = IosLabelTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    if (index < SliderPosition.entries.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp),
                            thickness = 0.5.dp,
                            color = IosDivider,
                        )
                    }
                }
            }
        }
    }
}
