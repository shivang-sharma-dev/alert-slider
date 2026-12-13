package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.AzureLight
import com.alertslider.macro.ui.design.AzurePrimary
import com.alertslider.macro.ui.design.EmeraldReady
import com.alertslider.macro.ui.design.ObsidianDark

/**
 * Full-screen responsive Alert Slider visual in pure white & sky-azure tones.
 */
@Composable
fun SliderHardwareVisual(
    currentPosition: SliderPosition,
    configuration: SliderConfiguration,
    onPositionClicked: (SliderPosition) -> Unit,
    onTestPosition: (SliderPosition) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left: Responsive physical slider rail
            BoxWithConstraints(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(28.dp),
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                val trackInset = 6.dp
                val thumbHeight = ((maxHeight - 28.dp) / 3f).coerceAtLeast(64.dp)
                val thumbOffsetY by animateDpAsState(
                    targetValue = when (currentPosition) {
                        SliderPosition.TOP -> trackInset
                        SliderPosition.MIDDLE -> (maxHeight - thumbHeight) / 2f
                        SliderPosition.BOTTOM -> maxHeight - thumbHeight - trackInset
                    },
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                    label = "sliderThumbOffset",
                )

                // Detent dots
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = thumbHeight / 2f + trackInset),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                        )
                    }
                }

                // Sky-Azure physical slider knob
                Box(
                    modifier = Modifier
                        .offset(y = thumbOffsetY)
                        .width(44.dp)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(AzureLight, AzurePrimary),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(5) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(1.5.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color.White.copy(alpha = 0.92f)),
                            )
                        }
                    }
                }
            }

            // Right: 3 equal-height position cards filling full slider height
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SliderPosition.entries.forEach { pos ->
                    val slot = configuration.slotFor(pos)
                    val isSelected = pos == currentPosition
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        label = "slotRowBg",
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (isSelected) {
                            AzurePrimary.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "slotRowBorder",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(rowBg)
                            .border(1.dp, rowBorder, RoundedCornerShape(20.dp))
                            .clickable { onPositionClicked(pos) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = slot.action.icon(),
                                    contentDescription = null,
                                    tint = if (slot.action is SliderAction.None && !isSelected) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        AzurePrimary
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = pos.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ObsidianDark,
                                    )
                                    PillTag(
                                        text = pos.nativeRingerLabel,
                                        containerColor = Color.White,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (slot.action !is SliderAction.None) {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianDark,
                                    onClick = { onTestPosition(pos) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowOutward,
                                            contentDescription = "Test ${pos.displayName}",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = slot.action.shortSummary(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ObsidianDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isSelected) {
                                PillTag(
                                    text = "Current",
                                    containerColor = AzurePrimary.copy(alpha = 0.14f),
                                    contentColor = AzurePrimary,
                                )
                            }
                            if (slot.restorePreviousRingerMode) {
                                PillTag(
                                    text = "Macro Restore",
                                    containerColor = EmeraldReady.copy(alpha = 0.14f),
                                    contentColor = EmeraldReady,
                                )
                            }
                            if (slot.wakeScreenForLaunch) {
                                PillTag(
                                    text = "Wake",
                                    containerColor = Color.White,
                                )
                            }
                            if (!isSelected && !slot.restorePreviousRingerMode && !slot.wakeScreenForLaunch) {
                                Text(
                                    text = "Tap to configure",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
