package com.alertslider.macro.ui.screens.slot

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.IosDivider
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosLabelTertiary
import com.alertslider.macro.ui.design.IosSurface
import com.alertslider.macro.ui.design.OledBlack
import com.alertslider.macro.ui.design.components.IosSwitch
import com.alertslider.macro.ui.design.components.shortSummary

private enum class ActionCategory(
    val label: String,
    val icon: ImageVector,
) {
    NONE("None", Icons.Rounded.Block),
    VOICE_RECORDING("Voice Rec", Icons.Rounded.Mic),
    SYSTEM_TOGGLE("Toggle", Icons.Rounded.Tune),
    LAUNCH_APP("Open App", Icons.Rounded.Apps),
    LAUNCH_SHORTCUT("Shortcut", Icons.Rounded.Bolt),
    DEEP_LINK("Deep Link", Icons.Rounded.Link),
}

private fun SystemToggleType.icon(): ImageVector = when (this) {
    SystemToggleType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
    SystemToggleType.WIFI -> Icons.Rounded.Wifi
    SystemToggleType.BLUETOOTH -> Icons.Rounded.Bluetooth
    SystemToggleType.DND -> Icons.Rounded.DoNotDisturbOn
    SystemToggleType.AUTO_ROTATION -> Icons.Rounded.ScreenRotation
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SlotConfigBottomSheet(
    initialSlot: SlotConfig,
    onOpenAppPicker: (shortcutsOnly: Boolean, currentDraft: SlotConfig) -> Unit,
    onSave: (SlotConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var slot by remember(initialSlot) { mutableStateOf(initialSlot) }
    var selectedCategory by remember(initialSlot) {
        mutableStateOf(
            when (initialSlot.action) {
                is SliderAction.None -> ActionCategory.NONE
                is SliderAction.VoiceRecording -> ActionCategory.VOICE_RECORDING
                is SliderAction.SystemToggle -> ActionCategory.SYSTEM_TOGGLE
                is SliderAction.LaunchApp -> ActionCategory.LAUNCH_APP
                is SliderAction.LaunchShortcut -> ActionCategory.LAUNCH_SHORTCUT
                is SliderAction.LaunchDeepLink -> ActionCategory.DEEP_LINK
            },
        )
    }

    var deepLinkUri by remember(initialSlot) {
        mutableStateOf((initialSlot.action as? SliderAction.LaunchDeepLink)?.uri ?: "https://")
    }
    var deepLinkLabel by remember(initialSlot) {
        mutableStateOf((initialSlot.action as? SliderAction.LaunchDeepLink)?.label ?: "Custom Link")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = IosSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${slot.position.displayName} • ${slot.position.nativeRingerLabel}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = IosLabelPrimary,
                )
                Text(
                    text = slot.action.shortSummary(),
                    style = MaterialTheme.typography.bodySmall,
                    color = IosLabelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Monochrome 2x3 Action Grid
            val rows = ActionCategory.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { category ->
                            val isSelected = selectedCategory == category
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedCategory = category
                                        slot = when (category) {
                                            ActionCategory.NONE -> slot.copy(action = SliderAction.None)
                                            ActionCategory.VOICE_RECORDING -> slot.copy(
                                                action = SliderAction.VoiceRecording(
                                                    (slot.action as? SliderAction.VoiceRecording)?.triggerMode
                                                        ?: RecordingTriggerMode.HOLD_IN_POSITION,
                                                ),
                                            )
                                            ActionCategory.SYSTEM_TOGGLE -> slot.copy(
                                                action = SliderAction.SystemToggle(
                                                    (slot.action as? SliderAction.SystemToggle)?.toggleType
                                                        ?: SystemToggleType.FLASHLIGHT,
                                                ),
                                            )
                                            ActionCategory.LAUNCH_APP -> slot
                                            ActionCategory.LAUNCH_SHORTCUT -> slot
                                            ActionCategory.DEEP_LINK -> slot.copy(
                                                action = SliderAction.LaunchDeepLink(
                                                    deepLinkUri,
                                                    deepLinkLabel,
                                                ),
                                            )
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) IosLabelPrimary else IosElevated,
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) OledBlack else IosLabelPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) OledBlack else IosLabelPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category-specific controls
            when (selectedCategory) {
                ActionCategory.VOICE_RECORDING -> {
                    val currentMode = (slot.action as? SliderAction.VoiceRecording)?.triggerMode
                        ?: RecordingTriggerMode.HOLD_IN_POSITION
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IosElevated,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "STOP BEHAVIOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = IosLabelSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MonochromeChoiceChip(
                                    label = "Hold in Position",
                                    selected = currentMode == RecordingTriggerMode.HOLD_IN_POSITION,
                                    onClick = {
                                        slot = slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.HOLD_IN_POSITION,
                                            ),
                                        )
                                    },
                                )
                                MonochromeChoiceChip(
                                    label = "Toggle",
                                    selected = currentMode == RecordingTriggerMode.TOGGLE,
                                    onClick = {
                                        slot = slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.TOGGLE,
                                            ),
                                        )
                                    },
                                )
                            }
                            Text(
                                text = if (currentMode == RecordingTriggerMode.HOLD_IN_POSITION) {
                                    "Slide into ${slot.position.displayName} to record; slide away to stop & save."
                                } else {
                                    "Slide into ${slot.position.displayName} to start; re-enter or tap Stop in notification."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = IosLabelSecondary,
                            )
                        }
                    }
                }

                ActionCategory.SYSTEM_TOGGLE -> {
                    val selectedToggle = (slot.action as? SliderAction.SystemToggle)?.toggleType
                        ?: SystemToggleType.FLASHLIGHT
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SystemToggleType.entries.forEach { toggle ->
                            MonochromeChoiceChip(
                                label = toggle.displayName,
                                icon = toggle.icon(),
                                selected = selectedToggle == toggle,
                                onClick = {
                                    slot = slot.copy(action = SliderAction.SystemToggle(toggle))
                                },
                            )
                        }
                    }
                }

                ActionCategory.LAUNCH_APP -> {
                    val selectedApp = (slot.action as? SliderAction.LaunchApp)?.appLabel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IosElevated,
                        onClick = { onOpenAppPicker(false, slot) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selectedApp ?: "Choose Installed App",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IosLabelPrimary,
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = IosLabelTertiary,
                            )
                        }
                    }
                }

                ActionCategory.LAUNCH_SHORTCUT -> {
                    val selectedShortcut = (slot.action as? SliderAction.LaunchShortcut)?.shortcutLabel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IosElevated,
                        onClick = { onOpenAppPicker(true, slot) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selectedShortcut ?: "Choose App & Shortcut",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IosLabelPrimary,
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = IosLabelTertiary,
                            )
                        }
                    }
                }

                ActionCategory.DEEP_LINK -> {
                    OutlinedTextField(
                        value = deepLinkLabel,
                        onValueChange = { deepLinkLabel = it },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = deepLinkUri,
                        onValueChange = { deepLinkUri = it },
                        label = { Text("URI (e.g. tg://, upi://, https://)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ActionCategory.NONE -> Unit
            }

            // Grouped iOS Settings switches
            val showWakeOption = selectedCategory == ActionCategory.LAUNCH_APP ||
                selectedCategory == ActionCategory.LAUNCH_SHORTCUT ||
                selectedCategory == ActionCategory.DEEP_LINK

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = IosElevated,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Macro Mode (Restore Ringer)",
                                style = MaterialTheme.typography.titleSmall,
                                color = IosLabelPrimary,
                            )
                            Text(
                                text = "Runs action and restores previous Ring/Vibrate/Silent.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IosLabelSecondary,
                            )
                        }
                        IosSwitch(
                            checked = slot.restorePreviousRingerMode,
                            onCheckedChange = { slot = slot.copy(restorePreviousRingerMode = it) },
                        )
                    }

                    if (showWakeOption) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 14.dp),
                            thickness = 0.5.dp,
                            color = IosDivider,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wake Screen on Lock",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IosLabelPrimary,
                                )
                                Text(
                                    text = "Wakes display when locked; launches on unlock.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosLabelSecondary,
                                )
                            }
                            IosSwitch(
                                checked = slot.wakeScreenForLaunch,
                                onCheckedChange = { slot = slot.copy(wakeScreenForLaunch = it) },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val finalSlot = if (selectedCategory == ActionCategory.DEEP_LINK) {
                        slot.copy(
                            action = SliderAction.LaunchDeepLink(
                                uri = deepLinkUri.trim(),
                                label = deepLinkLabel.trim().ifBlank { "Deep Link" },
                            ),
                        )
                    } else {
                        slot
                    }
                    onSave(finalSlot)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = IosLabelPrimary,
                    contentColor = OledBlack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MonochromeChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) IosLabelPrimary else Color(0xFF3A3A3C),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) OledBlack else IosLabelPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) OledBlack else IosLabelPrimary,
            )
        }
    }
}
