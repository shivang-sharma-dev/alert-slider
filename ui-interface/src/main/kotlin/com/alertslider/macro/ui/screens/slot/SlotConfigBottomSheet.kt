package com.alertslider.macro.ui.screens.slot

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.components.PillTag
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
        containerColor = MaterialTheme.colorScheme.surface,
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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${slot.position.displayName} Position",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        PillTag(text = slot.position.nativeRingerLabel)
                    }
                    Text(
                        text = slot.action.shortSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2x3 Visual Action Grid
            Text(
                text = "Choose Action",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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
                                    .clip(RoundedCornerShape(16.dp))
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
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Stop Behavior",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = currentMode == RecordingTriggerMode.HOLD_IN_POSITION,
                                    onClick = {
                                        slot = slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.HOLD_IN_POSITION,
                                            ),
                                        )
                                    },
                                    label = { Text("Hold in Position") },
                                )
                                FilterChip(
                                    selected = currentMode == RecordingTriggerMode.TOGGLE,
                                    onClick = {
                                        slot = slot.copy(
                                            action = SliderAction.VoiceRecording(
                                                RecordingTriggerMode.TOGGLE,
                                            ),
                                        )
                                    },
                                    label = { Text("Toggle") },
                                )
                            }
                            Text(
                                text = if (currentMode == RecordingTriggerMode.HOLD_IN_POSITION) {
                                    "Slide into ${slot.position.displayName} to record; slide away to stop & save."
                                } else {
                                    "Slide into ${slot.position.displayName} to start; re-enter or tap Stop in notification."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            FilterChip(
                                selected = selectedToggle == toggle,
                                onClick = {
                                    slot = slot.copy(action = SliderAction.SystemToggle(toggle))
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = toggle.icon(),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(toggle.displayName) },
                            )
                        }
                    }
                }

                ActionCategory.LAUNCH_APP -> {
                    val selectedApp = (slot.action as? SliderAction.LaunchApp)?.appLabel
                    OutlinedButton(
                        onClick = { onOpenAppPicker(false, slot) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(selectedApp?.let { "Selected: $it (Tap to change)" } ?: "Choose Installed App")
                    }
                }

                ActionCategory.LAUNCH_SHORTCUT -> {
                    val selectedShortcut = (slot.action as? SliderAction.LaunchShortcut)?.shortcutLabel
                    OutlinedButton(
                        onClick = { onOpenAppPicker(true, slot) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            selectedShortcut?.let { "Selected: $it (Tap to change)" }
                                ?: "Choose App & Shortcut (Shizuku)",
                        )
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

            // Macro Mode switch
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Macro Mode (Restore Ringer)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Runs action and immediately restores previous Ring/Vibrate/Silent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = slot.restorePreviousRingerMode,
                        onCheckedChange = { slot = slot.copy(restorePreviousRingerMode = it) },
                    )
                }
            }

            if (selectedCategory == ActionCategory.LAUNCH_APP ||
                selectedCategory == ActionCategory.LAUNCH_SHORTCUT ||
                selectedCategory == ActionCategory.DEEP_LINK
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wake Screen on Lock",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Wakes display when locked; launches immediately on unlock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = slot.wakeScreenForLaunch,
                            onCheckedChange = { slot = slot.copy(wakeScreenForLaunch = it) },
                        )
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Save Slot")
            }
        }
    }
}
