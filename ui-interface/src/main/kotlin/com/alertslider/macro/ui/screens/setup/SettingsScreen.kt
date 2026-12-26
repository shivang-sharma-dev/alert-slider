package com.alertslider.macro.ui.screens.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.GlassButton
import com.alertslider.macro.ui.design.components.MacroCard
import com.alertslider.macro.ui.design.components.MacroDivider
import com.alertslider.macro.ui.design.components.ScreenHeader
import com.alertslider.macro.ui.design.components.SwitchRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    normalSlider: Boolean,
    wakeScreen: Boolean,
    diagnostics: DiagnosticStatus,
    platformActions: PlatformUiActions,
    onNormalSliderChange: (Boolean) -> Unit,
    onWakeScreenChange: (Boolean) -> Unit,
    onRequestShizuku: suspend () -> Unit,
    onAutoGrant: suspend () -> Result<String>,
    onRunGuide: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val shizukuStep = diagnostics.shizukuStatus.nextStep()

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            MacroCard {
                SwitchRow(
                    title = "Normal Alert Slider",
                    subtitle = if (normalSlider) {
                        "On, for Ring, Vibrate and Silent"
                    } else {
                        "Off, the slider only runs your macros"
                    },
                    checked = normalSlider,
                    onCheckedChange = onNormalSliderChange,
                )
                MacroDivider()
                SwitchRow(
                    title = "Wake screen",
                    subtitle = "Lights up a locked phone to open an app",
                    checked = wakeScreen,
                    onCheckedChange = onWakeScreenChange,
                )
            }

            MacroCard {
                StatusRow(
                    title = "Shizuku",
                    subtitle = shizukuStep?.message ?: "Connected",
                    done = shizukuStep == null,
                    actionText = shizukuStep?.button,
                    onClick = {
                        if (diagnostics.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED) {
                            scope.launch { onRequestShizuku() }
                        } else {
                            platformActions.openShizukuApp()
                        }
                    },
                )
            }

            PermissionList(status = diagnostics, actions = platformActions)

            if (shizukuStep == null && !diagnostics.allPermissionsGranted()) {
                GlassButton(
                    text = "Allow all with Shizuku",
                    light = MacroColors.green,
                    onClick = {
                        scope.launch {
                            message = onAutoGrant().fold(
                                onSuccess = { null },
                                onFailure = { "Couldn't allow everything: ${it.message}" },
                            )
                        }
                    },
                )
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MacroColors.red)
            }

            MacroCard {
                LinkRow("Run setup guide again", onRunGuide)
                MacroDivider()
                LinkRow("Developer options", platformActions::openDeveloperOptions)
                MacroDivider()
                LinkRow("App info", platformActions::openAppDetailsSettings)
            }

            Text(
                text = "If Shizuku stops after a restart, turn on Disable permission monitoring in " +
                    "Developer options. If actions stop working, allow Auto-launch in App info and " +
                    "lock MacroAlerts in recent apps.",
                style = MaterialTheme.typography.bodySmall,
                color = MacroColors.textDim,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MacroColors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MacroColors.textDim,
            modifier = Modifier.size(20.dp),
        )
    }
}
