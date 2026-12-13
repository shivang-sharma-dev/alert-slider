package com.alertslider.macro.ui.screens.slot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.components.shortSummary

private enum class ActionCategory(val label: String) {
    NONE("None"),
    VOICE_RECORDING("Voice Recording"),
    SYSTEM_TOGGLE("System Toggle"),
    LAUNCH_APP("Launch App"),
    LAUNCH_SHORTCUT("App Shortcut"),
    DEEP_LINK("Deep Link URI"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SlotConfigScreen(
    initialSlot: SlotConfig,
    onOpenAppPicker: (shortcutsOnly: Boolean, currentDraft: SlotConfig) -> Unit,
    onSave: (SlotConfig) -> Unit,
    onBack: () -> Unit,
) {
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("${slot.position.displayName} (${slot.position.nativeRingerLabel})")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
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
                        .padding(16.dp),
                ) {
                    Text("Save Slot Configuration")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Current Action: ${slot.action.shortSummary()}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )

            Text(
                text = "Action Type",
                style = MaterialTheme.typography.labelLarge,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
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
                                    action = SliderAction.LaunchDeepLink(deepLinkUri, deepLinkLabel),
                                )
                            }
                        },
                        label = { Text(category.label) },
                    )
                }
            }

            when (selectedCategory) {
                ActionCategory.VOICE_RECORDING -> {
                    val currentMode = (slot.action as? SliderAction.VoiceRecording)?.triggerMode
                        ?: RecordingTriggerMode.HOLD_IN_POSITION
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Recording Stop Behavior",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    "Slide into ${slot.position.displayName} to start recording; slide to any other position to stop & save."
                                } else {
                                    "Slide into ${slot.position.displayName} to start; re-enter or tap Stop in the notification to save."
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
                                label = { Text(toggle.displayName) },
                            )
                        }
                    }
                }

                ActionCategory.LAUNCH_APP -> {
                    OutlinedButton(
                        onClick = { onOpenAppPicker(false, slot) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Choose Installed App")
                    }
                }

                ActionCategory.LAUNCH_SHORTCUT -> {
                    OutlinedButton(
                        onClick = { onOpenAppPicker(true, slot) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Choose App & Specific Shortcut (via Shizuku)")
                    }
                }

                ActionCategory.DEEP_LINK -> {
                    OutlinedTextField(
                        value = deepLinkLabel,
                        onValueChange = { deepLinkLabel = it },
                        label = { Text("Shortcut Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = deepLinkUri,
                        onValueChange = { deepLinkUri = it },
                        label = { Text("Deep Link / Intent URI (e.g. tg://, upi://, https://)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ActionCategory.NONE -> Unit
            }

            // Ringer Mode Behavior
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Macro Mode (Restore Ringer Mode)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Runs the action and immediately restores your previous Ring/Vibrate/Silent mode.",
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

            // Lock-screen behavior for Launch actions
            if (selectedCategory == ActionCategory.LAUNCH_APP ||
                selectedCategory == ActionCategory.LAUNCH_SHORTCUT ||
                selectedCategory == ActionCategory.DEEP_LINK
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wake Screen on Lock",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Wakes screen when triggered locked; launches immediately upon unlock.",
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

            Spacer(Modifier.height(16.dp))
        }
    }
}
