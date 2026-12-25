package com.alertslider.macro.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.ActionIconRow
import com.alertslider.macro.ui.design.components.ActionItem
import com.alertslider.macro.ui.design.components.ActionRing
import com.alertslider.macro.ui.design.components.GlassButton
import com.alertslider.macro.ui.design.components.MacroDivider
import com.alertslider.macro.ui.design.components.NoticeBar
import com.alertslider.macro.ui.design.components.PositionSwitch
import com.alertslider.macro.ui.design.components.RingOptionPill
import com.alertslider.macro.ui.design.components.RoundIconButton
import com.alertslider.macro.ui.design.components.ScreenHeader
import com.alertslider.macro.ui.design.components.SwitchRow
import com.alertslider.macro.ui.design.components.rememberAppIcon
import kotlinx.coroutines.delay

private val RING_SWIPE_DISTANCE = 40.dp

@Composable
fun HomeScreen(
    config: SliderConfiguration,
    liveState: EngineLiveState,
    diagnostics: DiagnosticStatus,
    editor: SlotEditorState,
    onSaveSlot: (SlotConfig) -> Unit,
    onOpenPicker: (shortcutsOnly: Boolean) -> Unit,
    onOpenRecordings: () -> Unit,
    onOpenSetup: () -> Unit,
    onStopRecording: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val saved = config.slotFor(editor.position)
    val item = editor.item(saved)
    val draft = editor.draft(saved)
    val inUse = editor.isInUse(saved)
    val shizukuReady = diagnostics.shizukuStatus == ShizukuStatus.READY
    val haptics = LocalHapticFeedback.current
    var showOptions by remember { mutableStateOf(false) }

    val appIcon = rememberAppIcon(editor.app(saved)?.packageName)
    val shortcutIcon = rememberAppIcon(editor.shortcut(saved)?.packageName)
    val iconFor: (ActionItem) -> ImageBitmap? = {
        when (it) {
            ActionItem.OPEN_APP -> appIcon
            ActionItem.APP_SHORTCUT -> shortcutIcon
            else -> null
        }
    }
    val pick: (ActionItem) -> Unit = { picked ->
        if (picked != editor.item(saved)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            editor.pick(picked)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenHeader(title = "MacroAlerts") {
            RoundIconButton(
                icon = Icons.Rounded.Tune,
                contentDescription = "Options",
                enabled = item != ActionItem.NO_ACTION,
                onClick = { showOptions = true },
            )
            RoundIconButton(Icons.Rounded.GraphicEq, "Recordings", onOpenRecordings)
            RoundIconButton(Icons.Rounded.Settings, "Setup", onOpenSetup)
        }

        HomeNotice(
            config = config,
            liveState = liveState,
            shizukuReady = shizukuReady,
            onStopRecording = onStopRecording,
            onClearError = onClearError,
            onOpenSetup = onOpenSetup,
        )

        Spacer(Modifier.height(8.dp))

        PositionSwitch(
            selected = editor.position,
            hardwarePosition = liveState.currentPosition.takeIf { liveState.isServiceRunning },
            dotColor = MacroColors.red,
            onSelect = editor::show,
        )

        ActionRing(
            palette = item.palette,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .swipeBetweenActions(item, pick)
                .padding(horizontal = 28.dp, vertical = 26.dp),
        ) {
            AnimatedContent(
                targetState = item,
                transitionSpec = { fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120)) },
                contentAlignment = Alignment.TopCenter,
                label = "ringContent",
            ) { shown ->
                RingContent(
                    item = shown,
                    appIcon = iconFor(shown),
                    title = when (shown) {
                        ActionItem.OPEN_APP -> editor.app(saved)?.appLabel
                        ActionItem.APP_SHORTCUT -> editor.shortcut(saved)?.shortcutLabel
                        else -> null
                    } ?: shown.title,
                    description = describe(shown, saved, editor, shizukuReady),
                ) {
                    when (shown) {
                        ActionItem.VOICE_RECORDING -> RecordingModePill(
                            mode = editor.recordingMode(saved),
                            onSelect = editor::pickMode,
                        )
                        ActionItem.OPEN_APP -> RingOptionPill(
                            text = if (editor.app(saved) == null) "Choose app" else "Change app",
                            onClick = { onOpenPicker(false) },
                        )
                        ActionItem.APP_SHORTCUT -> RingOptionPill(
                            text = if (editor.shortcut(saved) == null) "Choose" else "Change",
                            onClick = { onOpenPicker(true) },
                        )
                        else -> Unit
                    }
                }
            }
        }

        ActionIconRow(
            selected = item,
            onSelect = pick,
            appIconFor = iconFor,
        )

        Spacer(Modifier.height(18.dp))

        GlassButton(
            text = if (inUse) "In use" else "Set",
            light = item.iconTint,
            enabled = !inUse && draft != null,
            onClick = {
                draft?.let {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSaveSlot(it)
                }
            },
        )

        Spacer(Modifier.height(22.dp))
    }

    if (showOptions && item != ActionItem.NO_ACTION) {
        OptionsSheet(
            title = "${editor.position.displayName} options",
            restoreRinger = editor.restoreRinger(saved),
            wakeScreen = editor.wakeScreen(saved).takeIf { SlotEditorState.opensSomething(item) },
            onRestoreRinger = { enabled ->
                editor.pickRestoreRinger(enabled)
                if (inUse) onSaveSlot(saved.copy(restorePreviousRingerMode = enabled))
            },
            onWakeScreen = { enabled ->
                editor.pickWakeScreen(enabled)
                if (inUse) onSaveSlot(saved.copy(wakeScreenForLaunch = enabled))
            },
            onDismiss = { showOptions = false },
        )
    }
}

@Composable
private fun Modifier.swipeBetweenActions(item: ActionItem, onPick: (ActionItem) -> Unit): Modifier {
    val currentItem by rememberUpdatedState(item)
    val currentOnPick by rememberUpdatedState(onPick)
    return pointerInput(Unit) {
        var travelled = 0f
        detectHorizontalDragGestures(
            onDragStart = { travelled = 0f },
            onDragEnd = {
                val step = when {
                    travelled <= -RING_SWIPE_DISTANCE.toPx() -> 1
                    travelled >= RING_SWIPE_DISTANCE.toPx() -> -1
                    else -> 0
                }
                ActionItem.entries.getOrNull(currentItem.ordinal + step)?.let(currentOnPick)
            },
        ) { change, amount ->
            change.consume()
            travelled += amount
        }
    }
}

@Composable
private fun RingContent(
    item: ActionItem,
    appIcon: ImageBitmap?,
    title: String,
    description: String,
    control: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(15.dp)),
            )
        } else {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = item.iconTint,
                modifier = Modifier.size(60.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MacroColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MacroColors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Box(modifier = Modifier.padding(top = 14.dp)) { control() }
    }
}

private fun describe(
    item: ActionItem,
    saved: SlotConfig,
    editor: SlotEditorState,
    shizukuReady: Boolean,
): String = when {
    item == ActionItem.OPEN_APP && editor.app(saved) == null -> "Choose the app to open."
    item.needsShizuku && !shizukuReady -> "Needs Shizuku, which isn't ready yet."
    item == ActionItem.APP_SHORTCUT && editor.shortcut(saved) == null -> "Choose the shortcut to open."
    else -> when (item) {
        ActionItem.VOICE_RECORDING -> when (editor.recordingMode(saved)) {
            RecordingTriggerMode.HOLD_IN_POSITION -> "Slide here to record. Slide away to save."
            RecordingTriggerMode.TOGGLE -> "Slide here to start. Slide here again to save."
        }
        ActionItem.TORCH -> "Slide here to turn the torch on or off."
        ActionItem.DO_NOT_DISTURB -> "Slide here to turn it on or off."
        ActionItem.WIFI -> "Slide here to turn Wi-Fi on or off."
        ActionItem.BLUETOOTH -> "Slide here to turn Bluetooth on or off."
        ActionItem.AUTO_ROTATE -> "Slide here to turn auto-rotate on or off."
        ActionItem.OPEN_APP -> "Slide here to open this app."
        ActionItem.APP_SHORTCUT -> "Slide here to open this shortcut."
        ActionItem.NO_ACTION -> "The slider only does its usual job here."
    }
}

@Composable
private fun RecordingModePill(
    mode: RecordingTriggerMode,
    onSelect: (RecordingTriggerMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        RingOptionPill(text = mode.label(), onClick = { expanded = true })
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MacroColors.control,
        ) {
            RecordingTriggerMode.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label(), color = MacroColors.textPrimary) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

private fun RecordingTriggerMode.label(): String = when (this) {
    RecordingTriggerMode.HOLD_IN_POSITION -> "Hold"
    RecordingTriggerMode.TOGGLE -> "Toggle"
}

@Composable
private fun HomeNotice(
    config: SliderConfiguration,
    liveState: EngineLiveState,
    shizukuReady: Boolean,
    onStopRecording: () -> Unit,
    onClearError: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val recording = liveState.recordingState as? RecordingState.Recording
    val error = liveState.lastError
    val shizukuMissing = !shizukuReady && config.slots.values.any { ActionItem.of(it.action).needsShizuku }
    val barModifier = Modifier.padding(horizontal = 16.dp)

    AnimatedVisibility(
        visible = recording != null || error != null || shizukuMissing || !config.serviceEnabled,
    ) {
        when {
            recording != null -> NoticeBar(
                text = "Recording ${formatElapsed(rememberElapsedSeconds(recording))}",
                accent = MacroColors.red,
                actionText = "Stop",
                onAction = onStopRecording,
                modifier = barModifier,
            )
            error != null -> NoticeBar(error, MacroColors.red, "Dismiss", onClearError, barModifier)
            !config.serviceEnabled ->
                NoticeBar("MacroAlerts is turned off", MacroColors.amber, "Setup", onOpenSetup, barModifier)
            shizukuMissing ->
                NoticeBar("Shizuku isn't ready", MacroColors.amber, "Setup", onOpenSetup, barModifier)
        }
    }
}

@Composable
private fun rememberElapsedSeconds(recording: RecordingState.Recording): Long {
    var elapsed by remember(recording) { mutableLongStateOf(0L) }
    LaunchedEffect(recording) {
        while (true) {
            elapsed = ((System.currentTimeMillis() - recording.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
    }
    return elapsed
}

private fun formatElapsed(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionsSheet(
    title: String,
    restoreRinger: Boolean,
    wakeScreen: Boolean?,
    onRestoreRinger: (Boolean) -> Unit,
    onWakeScreen: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MacroColors.card,
        contentColor = MacroColors.textPrimary,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier.padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 8.dp),
            )
            SwitchRow(
                title = "Macro Mode",
                subtitle = "Goes back to your previous Ring, Vibrate or Silent mode",
                checked = restoreRinger,
                onCheckedChange = onRestoreRinger,
            )
            if (wakeScreen != null) {
                MacroDivider()
                SwitchRow(
                    title = "Wake screen",
                    subtitle = "Turns the screen on if the phone is locked",
                    checked = wakeScreen,
                    onCheckedChange = onWakeScreen,
                )
            }
        }
    }
}
