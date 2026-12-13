package com.alertslider.macro.ui.screens.setup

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.AmberWarn
import com.alertslider.macro.ui.design.EmeraldReady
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Shizuku & OxygenOS 16 / ColorOS 17 Setup",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        val shizukuReady = diagnostics.shizukuStatus == ShizukuStatus.READY
        ChecklistRow(
            title = "Shizuku Service",
            subtitle = when (diagnostics.shizukuStatus) {
                ShizukuStatus.NOT_INSTALLED -> "Install Shizuku to unlock Shortcuts, Wi-Fi/BT toggles & BAL bypass"
                ShizukuStatus.NOT_RUNNING -> "Open Shizuku and start via Wireless Debugging"
                ShizukuStatus.PERMISSION_REQUIRED -> "Tap Authorize to grant Shizuku access"
                ShizukuStatus.READY -> "Connected & Ready (UID 2000)"
            },
            isOk = shizukuReady,
            actionLabel = when (diagnostics.shizukuStatus) {
                ShizukuStatus.PERMISSION_REQUIRED -> "Authorize"
                ShizukuStatus.READY -> null
                else -> "Open Shizuku"
            },
            onActionClick = {
                if (diagnostics.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                    scope.launch { onRequestShizuku() }
                } else {
                    platformActions.openShizukuApp()
                }
            },
        )

        if (shizukuReady) {
            Button(
                onClick = {
                    scope.launch {
                        val res = onAutoGrantViaShizuku()
                        feedbackMessage = res.fold(
                            onSuccess = { "All privileged permissions & Doze whitelist applied." },
                            onFailure = { "Error: ${it.message}" },
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Auto-Grant Permissions & Doze Whitelist via Shizuku")
            }
        }

        feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        ChecklistRow(
            title = "Mic & Notifications",
            subtitle = "Required for background voice recording & status bar timer",
            isOk = diagnostics.hasMicPermission && diagnostics.hasNotificationPermission,
            actionLabel = if (diagnostics.hasMicPermission && diagnostics.hasNotificationPermission) null else "Grant",
            onActionClick = { platformActions.requestMicAndNotificationPermissions() },
        )

        ChecklistRow(
            title = "Display Over Other Apps (WIU Exemption)",
            subtitle = "Allows background recording & app launches on Android 16 / 17",
            isOk = diagnostics.hasSystemAlertWindow,
            actionLabel = if (diagnostics.hasSystemAlertWindow) null else "Allow",
            onActionClick = { platformActions.openOverlaySettings() },
        )

        ChecklistRow(
            title = "Do Not Disturb Policy Access",
            subtitle = "Required for Silent Macro Mode restoration & DND toggle",
            isOk = diagnostics.hasDndPolicyAccess,
            actionLabel = if (diagnostics.hasDndPolicyAccess) null else "Allow",
            onActionClick = { platformActions.openDndPolicySettings() },
        )

        ChecklistRow(
            title = "Modify System Settings",
            subtitle = "Required for Auto-Rotation toggle",
            isOk = diagnostics.hasWriteSettings,
            actionLabel = if (diagnostics.hasWriteSettings) null else "Allow",
            onActionClick = { platformActions.openWriteSettings() },
        )

        ChecklistRow(
            title = "Unrestricted Battery (Doze)",
            subtitle = "Prevents OxygenOS 16 / ColorOS 17 (Athena) from killing the listener",
            isOk = diagnostics.isBatteryOptimizationDisabled,
            actionLabel = if (diagnostics.isBatteryOptimizationDisabled) null else "Disable",
            onActionClick = { platformActions.openBatteryOptimizationSettings() },
        )

        // OxygenOS 16 / ColorOS 17 OEM Guide Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "OxygenOS 16 & ColorOS 17 Hardening Guide",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "1. App Info -> Battery usage -> Allow background activity + Auto-launch (for both Alert Slider Macro & Shizuku).\n" +
                        "2. Developer Options -> Enable \"Disable ADB authorization timeout\" and \"Disable permission monitoring / system optimization\" so Shizuku stays alive.\n" +
                        "3. Lock this app in Recent Tasks if Athena still closes idle listeners.",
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

        FilledTonalButton(
            onClick = { scope.launch { onRefreshDiagnostics() } },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Refresh Status")
        }

        Spacer(Modifier.height(12.dp))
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
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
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
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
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
