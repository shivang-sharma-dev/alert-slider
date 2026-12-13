package com.alertslider.macro.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.components.DiagnosticStatusBanner
import com.alertslider.macro.ui.design.components.PillTag
import com.alertslider.macro.ui.design.components.RecordingActiveBanner
import com.alertslider.macro.ui.design.components.SliderHardwareVisual
import com.alertslider.macro.ui.design.components.SlotSummaryCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun HomeDashboardScreen(
    config: SliderConfiguration,
    liveState: EngineLiveState,
    diagnostics: DiagnosticStatus,
    onToggleService: (Boolean) -> Unit,
    onEditSlot: (SliderPosition) -> Unit,
    onTestSlot: (SliderPosition) -> Unit,
    onStopRecording: () -> Unit,
    onOpenSetup: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    val recState = liveState.recordingState

    LaunchedEffect(recState) {
        if (recState is RecordingState.Recording) {
            while (isActive) {
                elapsedSec = ((System.currentTimeMillis() - recState.startedAtEpochMs) / 1000L)
                    .coerceAtLeast(0L)
                delay(500L)
            }
        } else {
            elapsedSec = 0L
        }
    }

    val passedChecks = remember(diagnostics) {
        listOf(
            diagnostics.shizukuStatus == ShizukuStatus.READY,
            diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
            diagnostics.hasSystemAlertWindow,
            diagnostics.hasDndPolicyAccess,
            diagnostics.hasWriteSettings,
            diagnostics.isBatteryOptimizationDisabled,
        ).count { it }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Minimal Header + Master Switch
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Alert Slider Macro",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        PillTag(text = "OOS 16")
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (config.serviceEnabled) {
                            "Active • Tap any slot below to customize"
                        } else {
                            "Paused • Enable switch to activate macros"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = config.serviceEnabled,
                    onCheckedChange = onToggleService,
                )
            }
        }

        DiagnosticStatusBanner(
            shizukuStatus = diagnostics.shizukuStatus,
            isServiceRunning = liveState.isServiceRunning,
            setupScoreText = "$passedChecks/6",
            onSetupClick = onOpenSetup,
        )

        if (recState is RecordingState.Recording) {
            RecordingActiveBanner(
                recordingState = recState,
                elapsedSeconds = elapsedSec,
                onStopClick = onStopRecording,
            )
        }

        liveState.lastError?.let { errorMsg ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = errorMsg,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    TextButton(onClick = onClearError) {
                        Text("Dismiss")
                    }
                }
            }
        }

        SliderHardwareVisual(
            currentPosition = liveState.currentPosition,
            configuration = config,
            onPositionClicked = onEditSlot,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Configured Positions",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            liveState.lastTriggeredSummary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        SliderPosition.entries.forEach { pos ->
            SlotSummaryCard(
                slot = config.slotFor(pos),
                isCurrentPosition = liveState.currentPosition == pos,
                onEditClick = { onEditSlot(pos) },
                onTestClick = { onTestSlot(pos) },
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}
