package com.alertslider.macro.ui.screens.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.MacroCard
import com.alertslider.macro.ui.design.components.MacroDivider

private data class PermissionEntry(
    val title: String,
    val reason: String,
    val granted: Boolean,
    val onRequest: () -> Unit,
)

private fun permissionEntries(status: DiagnosticStatus, actions: PlatformUiActions) = listOf(
    PermissionEntry(
        title = "Microphone and notifications",
        reason = "Record voice notes and show the timer",
        granted = status.hasMicPermission && status.hasNotificationPermission,
        onRequest = actions::requestMicAndNotificationPermissions,
    ),
    PermissionEntry(
        title = "Display over other apps",
        reason = "Start recording while the app is closed",
        granted = status.hasSystemAlertWindow,
        onRequest = actions::openOverlaySettings,
    ),
    PermissionEntry(
        title = "Do Not Disturb access",
        reason = "Switch Do Not Disturb on and off",
        granted = status.hasDndPolicyAccess,
        onRequest = actions::openDndPolicySettings,
    ),
    PermissionEntry(
        title = "Modify system settings",
        reason = "Switch auto-rotate without Shizuku",
        granted = status.hasWriteSettings,
        onRequest = actions::openWriteSettings,
    ),
    PermissionEntry(
        title = "Unrestricted battery",
        reason = "Stop OxygenOS closing the app",
        granted = status.isBatteryOptimizationDisabled,
        onRequest = actions::openBatteryOptimizationSettings,
    ),
)

fun DiagnosticStatus.allPermissionsGranted(): Boolean =
    hasMicPermission && hasNotificationPermission && hasSystemAlertWindow &&
        hasDndPolicyAccess && hasWriteSettings && isBatteryOptimizationDisabled

@Composable
fun PermissionList(
    status: DiagnosticStatus,
    actions: PlatformUiActions,
    modifier: Modifier = Modifier,
) {
    MacroCard(modifier) {
        permissionEntries(status, actions).forEachIndexed { index, entry ->
            if (index > 0) MacroDivider()
            StatusRow(
                title = entry.title,
                subtitle = entry.reason,
                done = entry.granted,
                actionText = "Allow",
                onClick = entry.onRequest,
            )
        }
    }
}

@Composable
fun StatusRow(
    title: String,
    subtitle: String,
    done: Boolean,
    actionText: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !done && actionText != null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MacroColors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MacroColors.textSecondary)
        }
        if (done) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Done",
                tint = MacroColors.green,
                modifier = Modifier.size(22.dp),
            )
        } else if (actionText != null) {
            Text(actionText, style = MaterialTheme.typography.labelMedium, color = MacroColors.amber)
        }
    }
}

/**
 * What the user has to do next to get Shizuku working, or null when it is ready. There is no
 * button for installing it, because which Shizuku version to use is the user's choice.
 */
data class ShizukuStep(val message: String, val button: String?)

fun ShizukuStatus.nextStep(): ShizukuStep? = when (this) {
    ShizukuStatus.NOT_INSTALLED -> ShizukuStep("Not installed. Needed for ADB access.", button = null)
    ShizukuStatus.NOT_RUNNING -> ShizukuStep("Installed, but not running", "Open Shizuku")
    ShizukuStatus.PERMISSION_REQUIRED -> ShizukuStep("Running, waiting for your permission", "Allow access")
    ShizukuStatus.READY -> null
}
