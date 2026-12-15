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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.sp
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.StudioTheme
import com.alertslider.macro.ui.design.components.StudioChoiceChip
import com.alertslider.macro.ui.design.components.StudioSwitch
import com.alertslider.macro.ui.design.components.shortSummary
import com.alertslider.macro.ui.design.components.toggleIcon

private enum class ActionCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    VOICE_RECORDING("Voice Rec", "Hold or Toggle", Icons.Rounded.Mic),
    SYSTEM_TOGGLE("System Toggle", "Hardware Flip", Icons.Rounded.Tune),
    LAUNCH_APP("Open App", "Instant Launch", Icons.Rounded.Apps),
    LAUNCH_SHORTCUT("App Shortcut", "Via Shizuku", Icons.Rounded.Bolt),
    DEEP_LINK("Deep Link", "Custom URI", Icons.Rounded.Link),
    NONE("Default Only", "Native Ringer", Icons.Rounded.VolumeUp),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SlotConfigBottomSheet(
    initialSlot: SlotConfig,
    onOpenAppPicker: (shortcutsOnly: Boolean, currentDraft: SlotConfig) -> Unit,
    onSave: (SlotConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = StudioTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedCategory by remember(initialSlot) {
        mutableStateOf(
            when (initialSlot.action) {
                SliderAction.None -> ActionCategory.NONE
                is SliderAction.VoiceRecording -> ActionCategory.VOICE_RECORDING
                is SliderAction.SystemToggle -> ActionCategory.SYSTEM_TOGGLE
                is SliderAction.LaunchApp -> ActionCategory.LAUNCH_APP
                is SliderAction.LaunchShortcut -> ActionCategory.LAUNCH_SHORTCUT
                is SliderAction.LaunchDeepLink -> ActionCategory.DEEP_LINK
            },
        )
    }

    var triggerMode by remember(initialSlot) {
        mutableStateOf(
            (initialSlot.action as? SliderAction.VoiceRecording)?.triggerMode
                ?: RecordingTriggerMode.HOLD_IN_POSITION,
        )
    }
    var systemToggle by remember(initialSlot) {
        mutableStateOf(
            (initialSlot.action as? SliderAction.SystemToggle)?.toggleType
                ?: SystemToggleType.FLASHLIGHT,
        )
    }
    var pickedAppAction by remember(initialSlot) {
        mutableStateOf(initialSlot.action as? SliderAction.LaunchApp)
    }
    var pickedShortcutAction by remember(initialSlot) {
        mutableStateOf(initialSlot.action as? SliderAction.LaunchShortcut)
    }
    var deepLinkUri by remember(initialSlot) {
        mutableStateOf((initialSlot.action as? SliderAction.LaunchDeepLink)?.uri ?: "https://")
    }
    var deepLinkLabel by remember(initialSlot) {
        mutableStateOf((initialSlot.action as? SliderAction.LaunchDeepLink)?.label ?: "")
    }
    var restoreRinger by remember(initialSlot) {
        mutableStateOf(initialSlot.restorePreviousRingerMode)
    }
    var wakeScreen by remember(initialSlot) {
        mutableStateOf(initialSlot.wakeScreenForLaunch)
    }

    fun buildDraftAction(): SliderAction = when (selectedCategory) {
        ActionCategory.NONE -> SliderAction.None
        ActionCategory.VOICE_RECORDING -> SliderAction.VoiceRecording(triggerMode)
        ActionCategory.SYSTEM_TOGGLE -> SliderAction.SystemToggle(systemToggle)
        ActionCategory.LAUNCH_APP -> pickedAppAction ?: SliderAction.None
        ActionCategory.LAUNCH_SHORTCUT -> pickedShortcutAction ?: SliderAction.None
        ActionCategory.DEEP_LINK -> {
            if (deepLinkUri.isBlank() || deepLinkUri == "https://") {
                SliderAction.None
            } else {
                SliderAction.LaunchDeepLink(
                    uri = deepLinkUri.trim(),
                    label = deepLinkLabel.trim().ifBlank { deepLinkUri.trim() },
                )
            }
        }
    }

    fun buildDraftSlot() = initialSlot.copy(
        action = buildDraftAction(),
        restorePreviousRingerMode = restoreRinger,
        wakeScreenForLaunch = wakeScreen,
    )

    fun categoryAccent(cat: ActionCategory): Color = when (cat) {
        ActionCategory.VOICE_RECORDING -> colors.onePlusRed
        ActionCategory.SYSTEM_TOGGLE -> colors.actionBlue
        ActionCategory.LAUNCH_APP -> colors.actionOrange
        ActionCategory.LAUNCH_SHORTCUT -> colors.actionViolet
        ActionCategory.DEEP_LINK -> colors.actionTeal
        ActionCategory.NONE -> colors.actionSlate
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.inkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colors.border),
            )
        },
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
                    Text(
                        text = "${initialSlot.position.displayName} Position",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = buildDraftAction().shortSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceSubtle,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text(
                        text = initialSlot.position.nativeRingerLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // 2-column Studio Icon Tile Grid (clean icon badges, zero fake charts)
            val rows = remember { ActionCategory.entries.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { category ->
                            val selected = selectedCategory == category
                            val accent = categoryAccent(category)
                            StudioActionTile(
                                category = category,
                                accentColor = accent,
                                selected = selected,
                                onClick = { selectedCategory = category },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Contextual sub-options for selected category
            when (selectedCategory) {
                ActionCategory.VOICE_RECORDING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Recording Trigger",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioChoiceChip(
                                text = "Hold in Slot",
                                selected = triggerMode == RecordingTriggerMode.HOLD_IN_POSITION,
                                onClick = { triggerMode = RecordingTriggerMode.HOLD_IN_POSITION },
                            )
                            StudioChoiceChip(
                                text = "Toggle",
                                selected = triggerMode == RecordingTriggerMode.TOGGLE,
                                onClick = { triggerMode = RecordingTriggerMode.TOGGLE },
                            )
                        }
                    }
                }

                ActionCategory.SYSTEM_TOGGLE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Select System Toggle",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SystemToggleType.entries.forEach { toggle ->
                                StudioChoiceChip(
                                    text = toggle.displayName,
                                    leadingIcon = toggle.toggleIcon(),
                                    accentColor = colors.actionBlue,
                                    selected = systemToggle == toggle,
                                    onClick = { systemToggle = toggle },
                                )
                            }
                        }
                    }
                }

                ActionCategory.LAUNCH_APP -> {
                    PickerTargetRow(
                        label = pickedAppAction?.let { "${it.appLabel} (${it.packageName})" }
                            ?: "Tap to choose installed app",
                        onClick = { onOpenAppPicker(false, buildDraftSlot()) },
                    )
                }

                ActionCategory.LAUNCH_SHORTCUT -> {
                    PickerTargetRow(
                        label = pickedShortcutAction?.let { "${it.shortcutLabel} (${it.packageName})" }
                            ?: "Tap to choose app shortcut",
                        onClick = { onOpenAppPicker(true, buildDraftSlot()) },
                    )
                }

                ActionCategory.DEEP_LINK -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = deepLinkUri,
                            onValueChange = { deepLinkUri = it },
                            label = { Text("URI / Intent Scheme") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.inkPrimary,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = deepLinkLabel,
                            onValueChange = { deepLinkLabel = it },
                            label = { Text("Display Label (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.inkPrimary,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                ActionCategory.NONE -> Unit
            }

            if (selectedCategory != ActionCategory.NONE) {
                HorizontalDivider(color = colors.divider, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Macro Mode (Restore Ringer)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "Runs action and restores Ring/Vibrate/Silent",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                    StudioSwitch(
                        checked = restoreRinger,
                        onCheckedChange = { restoreRinger = it },
                    )
                }
            }

            if (selectedCategory in listOf(
                    ActionCategory.LAUNCH_APP,
                    ActionCategory.LAUNCH_SHORTCUT,
                    ActionCategory.DEEP_LINK,
                )
            ) {
                HorizontalDivider(color = colors.divider, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Wake Screen on Launch",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                        )
                        Text(
                            text = "Turns on display & prompts unlock if locked",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                        )
                    }
                    StudioSwitch(
                        checked = wakeScreen,
                        onCheckedChange = { wakeScreen = it },
                    )
                }
            }

            Button(
                onClick = { onSave(buildDraftSlot()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.inkPrimary,
                    contentColor = if (colors.isDark) colors.canvas else Color.White,
                ),
            ) {
                Text(
                    text = "Save Slot",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun StudioActionTile(
    category: ActionCategory,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f) else colors.cardElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else colors.border,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            Column {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PickerTargetRow(
    label: String,
    onClick: () -> Unit,
) {
    val colors = StudioTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.inkSecondary,
            )
        }
    }
}
