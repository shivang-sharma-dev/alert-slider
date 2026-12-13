package com.alertslider.macro.ui.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.ui.design.AmberWarn
import com.alertslider.macro.ui.design.EmeraldReady

fun SliderAction.shortSummary(): String = when (this) {
    is SliderAction.None -> "Default OS ringer only"
    is SliderAction.VoiceRecording -> {
        val mode = if (triggerMode == RecordingTriggerMode.HOLD_IN_POSITION) "Hold" else "Toggle"
        "Voice Recording • $mode"
    }
    is SliderAction.LaunchApp -> "Open $appLabel"
    is SliderAction.LaunchShortcut -> shortcutLabel
    is SliderAction.LaunchDeepLink -> "Link • $label"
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
fun PillTag(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun SlotSummaryCard(
    slot: SlotConfig,
    isCurrentPosition: Boolean,
    onEditClick: () -> Unit,
    onTestClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isCurrentPosition) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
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
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (slot.action is SliderAction.None) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = slot.action.icon(),
                        contentDescription = null,
                        tint = if (slot.action is SliderAction.None) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = slot.position.displayName,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        PillTag(text = slot.position.nativeRingerLabel)
                        if (isCurrentPosition) {
                            PillTag(
                                text = "Active",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = slot.action.shortSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (slot.action !is SliderAction.None) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        onClick = onTestClick,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Test action",
                                modifier = Modifier.size(16.dp),
                            )
                            Text("Test", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (slot.restorePreviousRingerMode || slot.wakeScreenForLaunch) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (slot.restorePreviousRingerMode) {
                        PillTag(
                            text = "Macro Restore ON",
                            containerColor = EmeraldReady.copy(alpha = 0.14f),
                            contentColor = EmeraldReady,
                        )
                    }
                    if (slot.wakeScreenForLaunch) {
                        PillTag(text = "Wake Screen")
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
    setupScoreText: String,
    onSetupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReady = shizukuStatus == ShizukuStatus.READY && isServiceRunning
    val accent = if (isReady) EmeraldReady else AmberWarn
    val title = when {
        shizukuStatus == ShizukuStatus.NOT_INSTALLED -> "Shizuku required"
        shizukuStatus == ShizukuStatus.NOT_RUNNING -> "Shizuku not running"
        shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED -> "Authorize Shizuku"
        !isServiceRunning -> "Listener paused"
        else -> "Engine Ready"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        onClick = onSetupClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isReady) {
                        "OxygenOS 16 / ColorOS 17 • $setupScoreText checks passed"
                    } else {
                        "Tap to finish setup ($setupScoreText ready)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recording • $timer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = recordingState.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
