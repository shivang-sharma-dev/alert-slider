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
import com.alertslider.macro.ui.design.EmeraldReady
import com.alertslider.macro.ui.design.ObsidianElevated
import com.alertslider.macro.ui.design.ObsidianSurface
import com.alertslider.macro.ui.design.PhantomLavender
import com.alertslider.macro.ui.design.PhantomLavenderBright
import com.alertslider.macro.ui.design.PhantomLavenderDeep
import com.alertslider.macro.ui.design.TextPrimaryDark
import com.alertslider.macro.ui.design.VoidBlack

/**
 * Full-screen responsive Alert Slider visual in Phantom Dark + Lavender tones.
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
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left: Responsive dark metallic slider rail
            BoxWithConstraints(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(VoidBlack)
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
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                        )
                    }
                }

                // Phantom Lavender physical slider knob
                Box(
                    modifier = Modifier
                        .offset(y = thumbOffsetY)
                        .width(44.dp)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(PhantomLavenderBright, PhantomLavender),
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
                                    .background(VoidBlack.copy(alpha = 0.7f)),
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
                            PhantomLavenderDeep.copy(alpha = 0.65f)
                        } else {
                            ObsidianElevated
                        },
                        label = "slotRowBg",
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (isSelected) {
                            PhantomLavender.copy(alpha = 0.75f)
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
                                    .background(
                                        if (isSelected) {
                                            PhantomLavender.copy(alpha = 0.18f)
                                        } else {
                                            VoidBlack
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = slot.action.icon(),
                                    contentDescription = null,
                                    tint = if (slot.action is SliderAction.None && !isSelected) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        PhantomLavenderBright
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
                                        color = TextPrimaryDark,
                                    )
                                    PillTag(
                                        text = pos.nativeRingerLabel,
                                        containerColor = VoidBlack.copy(alpha = 0.7f),
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (slot.action !is SliderAction.None) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    onClick = { onTestPosition(pos) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowOutward,
                                            contentDescription = "Test ${pos.displayName}",
                                            tint = VoidBlack,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = slot.action.shortSummary(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimaryDark,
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
                                    containerColor = PhantomLavender.copy(alpha = 0.22f),
                                    contentColor = PhantomLavenderBright,
                                )
                            }
                            if (slot.restorePreviousRingerMode) {
                                PillTag(
                                    text = "Macro Restore",
                                    containerColor = EmeraldReady.copy(alpha = 0.16f),
                                    contentColor = EmeraldReady,
                                )
                            }
                            if (slot.wakeScreenForLaunch) {
                                PillTag(
                                    text = "Wake",
                                    containerColor = VoidBlack.copy(alpha = 0.7f),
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
