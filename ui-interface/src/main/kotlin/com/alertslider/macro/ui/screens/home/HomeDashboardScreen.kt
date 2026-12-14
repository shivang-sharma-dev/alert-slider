package com.alertslider.macro.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.ui.design.IosAmber
import com.alertslider.macro.ui.design.IosGreen
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosRed
import com.alertslider.macro.ui.design.IosSurface
import com.alertslider.macro.ui.design.components.IosSwitch
import com.alertslider.macro.ui.design.components.RecordingActiveBanner
import com.alertslider.macro.ui.design.components.SliderHardwareVisual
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

    val isReady = diagnostics.shizukuStatus == ShizukuStatus.READY && liveState.isServiceRunning
    val statusDotColor = if (isReady) IosGreen else IosAmber

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Minimal iOS top status strip (no title bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
                Text(
                    text = liveState.lastTriggeredSummary
                        ?: if (config.serviceEnabled) "Active" else "Paused",
                    style = MaterialTheme.typography.titleSmall,
                    color = IosLabelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (liveState.lastTriggeredSummary == null && !isReady) {
                    Text(
                        text = "• Check Setup",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosLabelSecondary,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            IosSwitch(
                checked = config.serviceEnabled,
                onCheckedChange = onToggleService,
            )
        }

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
                shape = RoundedCornerShape(14.dp),
                color = IosSurface,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = errorMsg,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosRed,
                    )
                    TextButton(onClick = onClearError) {
                        Text("Dismiss", color = IosLabelPrimary)
                    }
                }
            }
        }

        // Full-height Realistic Metallic Alert Slider + iOS Grouped Slots
        SliderHardwareVisual(
            currentPosition = liveState.currentPosition,
            configuration = config,
            onPositionClicked = onEditSlot,
            onTestPosition = onTestSlot,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}
