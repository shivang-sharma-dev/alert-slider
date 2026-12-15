package com.alertslider.macro.ui.screens.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.sp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.StudioTheme
import com.alertslider.macro.ui.design.components.StudioSpotlightBanner
import com.alertslider.macro.ui.design.components.StudioStatusPill
import kotlinx.coroutines.launch

@Composable
fun ShizukuSetupScreen(
    diagnostics: DiagnosticStatus,
    platformActions: PlatformUiActions,
    onRequestShizuku: suspend () -> Unit,
    onAutoGrantViaShizuku: suspend () -> Result<String>,
    onRefreshDiagnostics: suspend () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Setup",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                )
                Text(
                    text = "Hardware bridge & OxygenOS permissions",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            StudioStatusPill(
                text = "$passedCount/6 Ready",
                dotColor = if (passedCount == 6) colors.studioGreen else colors.amber,
                isPositive = passedCount == 6,
            )
        }

        if (shizukuReady && passedCount < 6) {
            StudioSpotlightBanner(
                title = "Shizuku Ready for Auto-Grant",
                subtitle = "Apply microphone, overlay, DND policy, and OxygenOS Doze whitelist in one tap.",
                actionText = "Auto-Grant All Permissions",
                onClick = {
                    scope.launch {
                        val res = onAutoGrantViaShizuku()
                        feedbackMessage = res.fold(
                            onSuccess = { "All privileged permissions & Doze whitelist applied." },
                            onFailure = { "Auto-grant failed: ${it.message}" },
                        )
                    }
                },
            )
        }

        feedbackMessage?.let { msg ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.studioGreenBg,
                border = BorderStroke(1.dp, colors.studioGreen.copy(alpha = 0.3f)),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.studioGreenText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // Studio Grouped Diagnostic Container
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SetupStudioRow(
                    title = "Shizuku Service",
                    subtitle = when (diagnostics.shizukuStatus) {
                        ShizukuStatus.READY -> "Connected (ADB UID 2000)"
                        ShizukuStatus.PERMISSION_REQUIRED -> "Running — tap to authorize"
                        ShizukuStatus.NOT_RUNNING -> "Installed — start via Wireless Debugging"
                        ShizukuStatus.NOT_INSTALLED -> "Install Shizuku from Play Store / GitHub"
                    },
                    pillText = if (shizukuReady) "Ready" else "Setup",
                    isGranted = shizukuReady,
                    onClick = {
                        scope.launch {
                            when (diagnostics.shizukuStatus) {
                                ShizukuStatus.PERMISSION_REQUIRED, ShizukuStatus.READY -> onRequestShizuku()
                                ShizukuStatus.NOT_RUNNING, ShizukuStatus.NOT_INSTALLED -> platformActions.openShizukuApp()
                            }
                        }
                    },
                )
                RowDivider()

                SetupStudioRow(
                    title = "Mic & Notifications",
                    subtitle = "Background voice recording & timer",
                    pillText = if (diagnostics.hasMicPermission && diagnostics.hasNotificationPermission) "Granted" else "Grant",
                    isGranted = diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
                    onClick = { platformActions.requestMicAndNotificationPermissions() },
                )
                RowDivider()

                SetupStudioRow(
                    title = "Display Over Other Apps",
                    subtitle = "Android 16/17 while-in-use (WIU) exemption",
                    pillText = if (diagnostics.hasSystemAlertWindow) "Granted" else "Allow",
                    isGranted = diagnostics.hasSystemAlertWindow,
                    onClick = { platformActions.openOverlaySettings() },
                )
                RowDivider()

                SetupStudioRow(
                    title = "Do Not Disturb Access",
                    subtitle = "Silent Macro Mode & DND toggle",
                    pillText = if (diagnostics.hasDndPolicyAccess) "Granted" else "Allow",
                    isGranted = diagnostics.hasDndPolicyAccess,
                    onClick = { platformActions.openDndPolicySettings() },
                )
                RowDivider()

                SetupStudioRow(
                    title = "Modify System Settings",
                    subtitle = "Auto-Rotation fallback access",
                    pillText = if (diagnostics.hasWriteSettings) "Granted" else "Allow",
                    isGranted = diagnostics.hasWriteSettings,
                    onClick = { platformActions.openWriteSettings() },
                )
                RowDivider()

                SetupStudioRow(
                    title = "Unrestricted Battery",
                    subtitle = "Prevents OxygenOS / ColorOS background kills",
                    pillText = if (diagnostics.isBatteryOptimizationDisabled) "Granted" else "Allow",
                    isGranted = diagnostics.isBatteryOptimizationDisabled,
                    onClick = { platformActions.openBatteryOptimizationSettings() },
                )
            }
        }

        // Studio Secondary Utilities Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { guideExpanded = !guideExpanded }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "OxygenOS 16 & ColorOS 17 Guide",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                    )
                    Icon(
                        imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.inkSecondary,
                    )
                }

                AnimatedVisibility(visible = guideExpanded) {
                    Column(
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GuideBullet("Disable Permission Monitoring in Developer Options if Shizuku disconnects after reboot.")
                        GuideBullet("ColorOS China ROMs: enable Auto-launch & Lock this app in Recents.")
                        GuideBullet("Use Auto-Grant above to whitelist Battery Doze & AppOps mic access.")
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.border),
                                onClick = { platformActions.openDeveloperOptions() },
                            ) {
                                Text(
                                    text = "Developer Options",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceSubtle,
                                border = BorderStroke(1.dp, colors.border),
                                onClick = { platformActions.openAppDetailsSettings() },
                            ) {
                                Text(
                                    text = "App Info",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                RowDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scope.launch {
                                onRefreshDiagnostics()
                                feedbackMessage = "Diagnostics refreshed."
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Refresh Diagnostics",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.inkPrimary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = StudioTheme.colors.divider,
        thickness = 1.dp,
    )
}

@Composable
private fun SetupStudioRow(
    title: String,
    subtitle: String,
    pillText: String,
    isGranted: Boolean,
    onClick: () -> Unit,
) {
    val colors = StudioTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
            )
        }
        Surface(
            shape = CircleShape,
            color = if (isGranted) colors.studioGreenBg else colors.surfaceSubtle,
            border = BorderStroke(
                width = 1.dp,
                color = if (isGranted) colors.studioGreen.copy(alpha = 0.35f) else colors.border,
            ),
        ) {
            Text(
                text = pillText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isGranted) colors.studioGreenText else colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.inkTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun GuideBullet(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = StudioTheme.colors.inkSecondary,
    )
}
