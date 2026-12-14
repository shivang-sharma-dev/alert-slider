package com.alertslider.macro.ui.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosGreen
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosRed
import com.alertslider.macro.ui.design.IosSurface

fun SliderAction.shortSummary(): String = when (this) {
    is SliderAction.None -> "Default OS ringer only"
    is SliderAction.VoiceRecording -> {
        val mode = if (triggerMode == RecordingTriggerMode.HOLD_IN_POSITION) "Hold" else "Toggle"
        "Voice Recording ($mode)"
    }
    is SliderAction.LaunchApp -> "Open $appLabel"
    is SliderAction.LaunchShortcut -> shortcutLabel
    is SliderAction.LaunchDeepLink -> label
    is SliderAction.SystemToggle -> toggleType.displayName
}

fun SliderAction.icon(): ImageVector = when (this) {
    is SliderAction.None -> Icons.Rounded.Block
    is SliderAction.VoiceRecording -> Icons.Rounded.Mic
    is SliderAction.LaunchApp -> Icons.Rounded.Apps
    is SliderAction.LaunchShortcut -> Icons.Rounded.Bolt
    is SliderAction.LaunchDeepLink -> Icons.Rounded.Link
    is SliderAction.SystemToggle -> Icons.Rounded.Tune
}

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = IosGreen,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFF39393D),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Composable
fun PillTag(
    text: String,
    containerColor: Color = IosElevated,
    contentColor: Color = IosLabelSecondary,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun RecordingActiveBanner(
    recordingState: RecordingState.Recording,
    elapsedSeconds: Long,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val timer = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = IosSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(IosRed),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recording • $timer",
                    style = MaterialTheme.typography.titleSmall,
                    color = IosLabelPrimary,
                )
                Text(
                    text = recordingState.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = IosLabelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = CircleShape,
                color = IosRed,
                onClick = onStopClick,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Stop",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
