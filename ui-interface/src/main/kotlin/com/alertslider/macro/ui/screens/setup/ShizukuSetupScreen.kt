package com.alertslider.macro.ui.screens.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.IosAmber
import com.alertslider.macro.ui.design.IosDivider
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosGreen
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosLabelTertiary
import com.alertslider.macro.ui.design.IosSurface
import kotlinx.coroutines.launch

/**
 * Apple iOS Settings Dark grouped setup screen.
 */
@Composable
fun ShizukuSetupScreen(
    diagnostics: DiagnosticStatus,
    platformActions: PlatformUiActions,
    onRequestShizuku: suspend () -> Unit,
    onAutoGrantViaShizuku: suspend () -> Result<String>,
    onRefreshDiagnostics: suspend () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var guideExpanded by remember { mutableStateOf(false) }

    val shizukuReady = diagnostics.shizukuStatus == ShizukuStatus.READY
    val passedCount = listOf(
        shizukuReady,
        diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
        diagnostics.hasSystemAlertWindow,
        diagnostics.hasDndPolicyAccess,
        diagnostics.hasWriteSettings,
        diagnostics.isBatteryOptimizationDisabled,
    ).count { it }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = IosLabelPrimary,
            )
            Text(
                text = "$passedCount of 6 ready",
                style = MaterialTheme.typography.bodySmall,
                color = if (passedCount == 6) IosGreen else IosLabelSecondary,
            )
        }

        // SHIZUKU SECTION
        SettingsSection(title = "SHIZUKU BRIDGE") {
            SettingsRow(
                title = "Shizuku Service",
                subtitle = when (diagnostics.shizukuStatus) {
                    ShizukuStatus.NOT_INSTALLED -> "Not installed"
                    ShizukuStatus.NOT_RUNNING -> "Stopped • Open Shizuku to start"
                    ShizukuStatus.PERMISSION_REQUIRED -> "Authorization required"
                    ShizukuStatus.READY -> "Connected (ADB UID 2000)"
                },
                statusText = if (shizukuReady) "Ready" else "Setup",
                isReady = shizukuReady,
                onClick = {
                    if (diagnostics.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                        scope.launch { onRequestShizuku() }
                    } else {
                        platformActions.openShizukuApp()
                    }
                },
            )

            if (shizukuReady && passedCount < 6) {
                InsetDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                val res = onAutoGrantViaShizuku()
                                feedbackMessage = res.fold(
                                    onSuccess = { "All privileged permissions & Doze whitelist applied." },
                                    onFailure = { "Error: ${it.message}" },
                                )
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Auto-Grant All Permissions via Shizuku",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IosLabelPrimary,
                    )
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = IosLabelTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = IosGreen,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        // PERMISSIONS SECTION
        SettingsSection(title = "PERMISSIONS") {
            SettingsRow(
                title = "Mic & Notifications",
                subtitle = "Background voice recording & timer",
                statusText = if (diagnostics.hasMicPermission && diagnostics.hasNotificationPermission) {
                    "Granted"
                } else {
                    "Allow"
                },
                isReady = diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
                onClick = { platformActions.requestMicAndNotificationPermissions() },
            )
            InsetDivider()
            SettingsRow(
                title = "Display Over Other Apps",
                subtitle = "While-in-use (WIU) exemption for Android 16/17",
                statusText = if (diagnostics.hasSystemAlertWindow) "Granted" else "Allow",
                isReady = diagnostics.hasSystemAlertWindow,
                onClick = { platformActions.openOverlaySettings() },
            )
            InsetDivider()
            SettingsRow(
                title = "Do Not Disturb Access",
                subtitle = "Silent Macro Mode & DND toggle",
                statusText = if (diagnostics.hasDndPolicyAccess) "Granted" else "Allow",
                isReady = diagnostics.hasDndPolicyAccess,
                onClick = { platformActions.openDndPolicySettings() },
            )
            InsetDivider()
            SettingsRow(
                title = "Modify System Settings",
                subtitle = "Auto-Rotation fallback access",
                statusText = if (diagnostics.hasWriteSettings) "Granted" else "Allow",
                isReady = diagnostics.hasWriteSettings,
                onClick = { platformActions.openWriteSettings() },
            )
            InsetDivider()
            SettingsRow(
                title = "Unrestricted Battery",
                subtitle = "Prevents OxygenOS background kills",
                statusText = if (diagnostics.isBatteryOptimizationDisabled) "Granted" else "Allow",
                isReady = diagnostics.isBatteryOptimizationDisabled,
                onClick = { platformActions.openBatteryOptimizationSettings() },
            )
        }

        // OXYGENOS 16 / COLOROS 17 SECTION
        SettingsSection(title = "OXYGENOS 16 & COLOROS 17") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { guideExpanded = !guideExpanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Background Hardening Guide",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabelPrimary,
                )
                Icon(
                    imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = IosLabelTertiary,
                )
            }

            AnimatedVisibility(visible = guideExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "1. App Info → Battery usage → Allow background activity & Auto-launch (both Alert Slider Macro and Shizuku).\n" +
                            "2. Developer Options → Enable \"Disable ADB authorization timeout\" and \"Disable permission monitoring / system optimization\".\n" +
                            "3. Lock this app in Recent Tasks if Athena closes idle listeners.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosLabelSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IosElevated,
                            onClick = { platformActions.openAppDetailsSettings() },
                        ) {
                            Text(
                                text = "App Info",
                                style = MaterialTheme.typography.labelMedium,
                                color = IosLabelPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IosElevated,
                            onClick = { platformActions.openDeveloperOptions() },
                        ) {
                            Text(
                                text = "Dev Options",
                                style = MaterialTheme.typography.labelMedium,
                                color = IosLabelPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            InsetDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { scope.launch { onRefreshDiagnostics() } }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Refresh Diagnostics",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IosLabelPrimary,
                )
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = IosLabelTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = IosLabelSecondary,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = IosSurface,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    statusText: String,
    isReady: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = IosLabelPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = IosLabelSecondary,
            )
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isReady) IosGreen else IosAmber,
        )
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = IosLabelTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun InsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = IosDivider,
    )
}
