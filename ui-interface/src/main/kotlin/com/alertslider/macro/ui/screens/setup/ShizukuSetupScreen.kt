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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.AmberWarn
import com.alertslider.macro.ui.design.EmeraldReady
import com.alertslider.macro.ui.design.components.PillTag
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
    val scope = rememberCoroutineScope()
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var guideExpanded by remember { mutableStateOf(false) }

    val shizukuReady = diagnostics.shizukuStatus == ShizukuStatus.READY
    val checks = listOf(
        shizukuReady,
        diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
        diagnostics.hasSystemAlertWindow,
        diagnostics.hasDndPolicyAccess,
        diagnostics.hasWriteSettings,
        diagnostics.isBatteryOptimizationDisabled,
    )
    val passedCount = checks.count { it }
    val totalCount = checks.size
    val progress = passedCount.toFloat() / totalCount.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Setup & Permissions",
            style = MaterialTheme.typography.headlineSmall,
        )

        // Setup Progress Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (passedCount == totalCount) {
                    EmeraldReady.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (passedCount == totalCount) {
                            "All checks ready"
                        } else {
                            "Setup Progress"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    PillTag(
                        text = "$passedCount / $totalCount Ready",
                        containerColor = if (passedCount == totalCount) {
                            EmeraldReady.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (passedCount == totalCount) {
                            EmeraldReady
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (passedCount == totalCount) EmeraldReady else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
                Text(
                    text = if (passedCount == totalCount) {
                        "Configured for OxygenOS 16 / ColorOS 17 background reliability."
                    } else {
                        "Complete the highlighted items below for full slider & shortcut reliability."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (shizukuReady && passedCount < totalCount) {
            Button(
                onClick = {
                    scope.launch {
                        val res = onAutoGrantViaShizuku()
                        feedbackMessage = res.fold(
                            onSuccess = { "Privileged permissions & Doze whitelist applied." },
                            onFailure = { "Error: ${it.message}" },
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Auto-Grant Remaining via Shizuku")
            }
        }

        feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        ChecklistRow(
            title = "Shizuku Service",
            subtitle = when (diagnostics.shizukuStatus) {
                ShizukuStatus.NOT_INSTALLED -> "Install Shizuku for Shortcuts, Wi-Fi/BT & BAL bypass"
                ShizukuStatus.NOT_RUNNING -> "Open Shizuku and start via Wireless Debugging"
                ShizukuStatus.PERMISSION_REQUIRED -> "Tap Authorize to grant Shizuku access"
                ShizukuStatus.READY -> "Connected & Ready (ADB UID 2000)"
            },
            isOk = shizukuReady,
            actionLabel = when (diagnostics.shizukuStatus) {
                ShizukuStatus.PERMISSION_REQUIRED -> "Authorize"
                ShizukuStatus.READY -> null
                else -> "Open"
            },
            onActionClick = {
                if (diagnostics.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                    scope.launch { onRequestShizuku() }
                } else {
                    platformActions.openShizukuApp()
                }
            },
        )

        ChecklistRow(
            title = "Mic & Notifications",
            subtitle = "Voice recording and persistent status timer",
            isOk = diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
            actionLabel = if (diagnostics.hasMicPermission && diagnostics.hasNotificationPermission) null else "Grant",
            onActionClick = { platformActions.requestMicAndNotificationPermissions() },
        )

        ChecklistRow(
            title = "Display Over Other Apps",
            subtitle = "While-in-use (WIU) exemption for Android 16/17 background mic & BAL",
            isOk = diagnostics.hasSystemAlertWindow,
            actionLabel = if (diagnostics.hasSystemAlertWindow) null else "Allow",
            onActionClick = { platformActions.openOverlaySettings() },
        )

        ChecklistRow(
            title = "Do Not Disturb Access",
            subtitle = "Silent Macro Mode restoration & DND toggle",
            isOk = diagnostics.hasDndPolicyAccess,
            actionLabel = if (diagnostics.hasDndPolicyAccess) null else "Allow",
            onActionClick = { platformActions.openDndPolicySettings() },
        )

        ChecklistRow(
            title = "Modify System Settings",
            subtitle = "Auto-Rotation fallback permission",
            isOk = diagnostics.hasWriteSettings,
            actionLabel = if (diagnostics.hasWriteSettings) null else "Allow",
            onActionClick = { platformActions.openWriteSettings() },
        )

        ChecklistRow(
            title = "Unrestricted Battery",
            subtitle = "Protects listener from OxygenOS / ColorOS background kills",
            isOk = diagnostics.isBatteryOptimizationDisabled,
            actionLabel = if (diagnostics.isBatteryOptimizationDisabled) null else "Disable",
            onActionClick = { platformActions.openBatteryOptimizationSettings() },
        )

        // Collapsible OxygenOS 16 / ColorOS 17 Hardening Guide
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { guideExpanded = !guideExpanded }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "OxygenOS 16 & ColorOS 17 Guide",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(visible = guideExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "1. App Info -> Battery usage -> Allow background activity + Auto-launch (for both Alert Slider Macro & Shizuku).\n" +
                                "2. Developer Options -> Enable \"Disable ADB authorization timeout\" and \"Disable permission monitoring / system optimization\" so Shizuku stays alive.\n" +
                                "3. Lock this app in Recent Tasks if Athena closes idle listeners.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { platformActions.openAppDetailsSettings() }) {
                                Text("App Info")
                            }
                            OutlinedButton(onClick = { platformActions.openDeveloperOptions() }) {
                                Text("Dev Options")
                            }
                        }
                    }
                }
            }
        }

        FilledTonalButton(
            onClick = { scope.launch { onRefreshDiagnostics() } },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Refresh Status")
        }

        Spacer(Modifier.height(104.dp))
    }
}

@Composable
private fun ChecklistRow(
    title: String,
    subtitle: String,
    isOk: Boolean,
    actionLabel: String?,
    onActionClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isOk) MaterialTheme.colorScheme.outlineVariant else AmberWarn.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (isOk) EmeraldReady else AmberWarn,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (actionLabel != null) {
                FilledTonalButton(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}
