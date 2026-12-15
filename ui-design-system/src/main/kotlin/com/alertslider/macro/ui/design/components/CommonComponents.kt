package com.alertslider.macro.ui.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.StudioTheme

@Composable
fun StudioSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.studioGreen,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = if (colors.isDark) Color(0xFFD4D4D8) else Color.White,
            uncheckedTrackColor = if (colors.isDark) Color(0xFF2E2E35) else Color(0xFFD4D6DE),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Composable
fun StudioStatusPill(
    text: String,
    dotColor: Color,
    isPositive: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable { onClick() }
                } else {
                    Modifier
                },
            ),
        shape = CircleShape,
        color = if (isPositive) colors.studioGreenBg else colors.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPositive) colors.studioGreen.copy(alpha = 0.35f) else colors.border,
        ),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (isPositive) colors.studioGreenText else colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StudioChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    accentColor: Color = StudioTheme.colors.inkPrimary,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) {
            if (colors.isDark) colors.inkPrimary else colors.inkPrimary
        } else {
            colors.surfaceSubtle
        },
        label = "chipBg",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) {
            if (colors.isDark) colors.canvas else Color.White
        } else {
            colors.inkSecondary
        },
        label = "chipInk",
    )

    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        shape = CircleShape,
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) ink else accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                maxLines = 1,
            )
        }
    }
}

/**
 * Apple Action-Button inspired studio icon stage with soft concentric radial glow
 * matching the action's semantic accent color.
 */
@Composable
fun StudioSpotlightHeroIcon(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Box(
        modifier = modifier.size(132.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer radial spotlight aura
        Box(
            modifier = Modifier
                .size(132.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                            accentColor.copy(alpha = 0.0f),
                        ),
                    ),
                    shape = CircleShape,
                ),
        )
        // Inner elevated hardware lens
        Surface(
            modifier = Modifier.size(84.dp),
            shape = CircleShape,
            color = colors.cardElevated,
            border = BorderStroke(1.dp, accentColor.copy(alpha = if (colors.isDark) 0.42f else 0.28f)),
            shadowElevation = if (colors.isDark) 8.dp else 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
    }
}

@Composable
fun StudioSpotlightBanner(
    title: String,
    subtitle: String,
    actionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (colors.isDark) colors.border else Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(colors.spotlightCardStart, colors.spotlightCardEnd),
                    ),
                )
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun RecordingActiveBanner(
    state: RecordingState.Recording,
    elapsedSeconds: Long,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.onePlusRedBg,
        border = BorderStroke(1.dp, colors.onePlusRed.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.onePlusRed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recording Live • ${formatElapsed(elapsedSeconds)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onePlusRed,
                )
                Text(
                    text = "${state.triggerPosition.displayName} • ${state.fileName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onStop() },
                shape = CircleShape,
                color = colors.onePlusRed,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop Recording",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Stop",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun StudioActionAccent(action: SliderAction): Color {
    val colors = StudioTheme.colors
    return when (action) {
        SliderAction.None -> colors.actionSlate
        is SliderAction.VoiceRecording -> colors.onePlusRed
        is SliderAction.SystemToggle -> colors.actionBlue
        is SliderAction.LaunchApp -> colors.actionOrange
        is SliderAction.LaunchShortcut -> colors.actionViolet
        is SliderAction.LaunchDeepLink -> colors.actionTeal
    }
}

fun SystemToggleType.toggleIcon(): ImageVector = when (this) {
    SystemToggleType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    SystemToggleType.WIFI -> Icons.Rounded.Wifi
    SystemToggleType.BLUETOOTH -> Icons.Rounded.Bluetooth
    SystemToggleType.DND -> Icons.Rounded.DoNotDisturbOn
    SystemToggleType.AUTO_ROTATION -> Icons.Rounded.ScreenRotation
}

fun SliderAction.actionIcon(): ImageVector = when (this) {
    SliderAction.None -> Icons.Rounded.VolumeUp
    is SliderAction.VoiceRecording -> Icons.Rounded.Mic
    is SliderAction.SystemToggle -> toggleType.toggleIcon()
    is SliderAction.LaunchApp -> Icons.Rounded.Apps
    is SliderAction.LaunchShortcut -> Icons.Rounded.Bolt
    is SliderAction.LaunchDeepLink -> Icons.Rounded.Link
}

fun SliderAction.heroTitle(): String = when (this) {
    SliderAction.None -> "Default Ringer"
    is SliderAction.VoiceRecording -> "Voice Recording"
    is SliderAction.SystemToggle -> toggleType.displayName
    is SliderAction.LaunchApp -> appLabel
    is SliderAction.LaunchShortcut -> shortcutLabel
    is SliderAction.LaunchDeepLink -> label.ifBlank { "Deep Link" }
}

fun SliderAction.shortSummary(): String = when (this) {
    SliderAction.None -> "Native OxygenOS ringer behavior"
    is SliderAction.VoiceRecording -> when (triggerMode) {
        RecordingTriggerMode.HOLD_IN_POSITION -> "Hold in slot to record • Slide away to save"
        RecordingTriggerMode.TOGGLE -> "Toggle mode • Slide in again or tap Stop"
    }
    is SliderAction.SystemToggle -> "Flips ${toggleType.displayName} cleanly on entry"
    is SliderAction.LaunchApp -> "Opens $appLabel immediately"
    is SliderAction.LaunchShortcut -> "Shizuku shortcut ($packageName)"
    is SliderAction.LaunchDeepLink -> uri
}

private fun formatElapsed(sec: Long): String {
    val mins = sec / 60
    val rem = sec % 60
    return "%02d:%02d".format(mins, rem)
}
