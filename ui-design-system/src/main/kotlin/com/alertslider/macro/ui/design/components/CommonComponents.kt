package com.alertslider.macro.ui.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.ui.design.AmberWarn
import com.alertslider.macro.ui.design.EmeraldReady

fun SliderAction.shortSummary(): String = when (this) {
    is SliderAction.None -> "No custom action (native only)"
    is SliderAction.VoiceRecording -> {
        val mode = if (triggerMode == RecordingTriggerMode.HOLD_IN_POSITION) "Hold" else "Toggle"
        "Voice Recording ($mode)"
    }
    is SliderAction.LaunchApp -> "Open $appLabel"
    is SliderAction.LaunchShortcut -> "Shortcut: $shortcutLabel"
    is SliderAction.LaunchDeepLink -> "Deep link: $label"
    is SliderAction.SystemToggle -> "Toggle ${toggleType.displayName}"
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
fun SlotSummaryCard(
    slot: SlotConfig,
    isCurrentPosition: Boolean,
    onEditClick: () -> Unit,
    onTestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentPosition) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
            },
        ),
        onClick = onEditClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = slot.action.icon(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${slot.position.displayName} • ${slot.position.nativeRingerLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = slot.action.shortSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (slot.action !is SliderAction.None) {
                    IconButton(onClick = onTestClick) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Test action",
                        )
                    }
                }
            }

            if (slot.restorePreviousRingerMode || slot.wakeScreenForLaunch) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (slot.restorePreviousRingerMode) {
                        AssistChip(
                            onClick = onEditClick,
                            label = { Text("Macro Mode (Restore Ringer)") },
                        )
                    }
                    if (slot.wakeScreenForLaunch) {
                        AssistChip(
                            onClick = onEditClick,
                            label = { Text("Wake Screen") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticStatusBanner(
    shizukuStatus: ShizukuStatus,
    isServiceRunning: Boolean,
    onSetupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReady = shizukuStatus == ShizukuStatus.READY && isServiceRunning
    val badgeColor = if (isReady) EmeraldReady else AmberWarn
    val title = when {
        shizukuStatus == ShizukuStatus.NOT_INSTALLED -> "Shizuku not installed"
        shizukuStatus == ShizukuStatus.NOT_RUNNING -> "Shizuku service stopped"
        shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED -> "Grant Shizuku permission"
        !isServiceRunning -> "Slider listener paused"
        else -> "Shizuku & Listener Ready"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = badgeColor.copy(alpha = 0.14f),
        onClick = onSetupClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = badgeColor,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isReady) {
                        "OxygenOS 16 / ColorOS 17 BAL bypass & shortcuts active"
                    } else {
                        "Tap to configure Shizuku & OxygenOS permissions"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recording Active • $timer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = recordingState.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                )
            }
            FilledTonalButton(onClick = onStopClick) {
                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Stop")
            }
        }
    }
}
