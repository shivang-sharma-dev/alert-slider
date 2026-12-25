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
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.alertslider.macro.model.SliderHoldState
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.ActionIconRow
import com.alertslider.macro.ui.design.components.ActionItem
import com.alertslider.macro.ui.design.components.ActionRing
import com.alertslider.macro.ui.design.components.GlassButton
import com.alertslider.macro.ui.design.components.MacroCard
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
    onNormalSliderChange: (Boolean) -> Unit,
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
            if (SlotEditorState.opensSomething(item)) {
                RoundIconButton(Icons.Rounded.Tune, "Options", onClick = { showOptions = true })
            }
            RoundIconButton(Icons.Rounded.GraphicEq, "Recordings", onOpenRecordings)
            RoundIconButton(Icons.Rounded.Settings, "Setup", onOpenSetup)
        }

        MacroCard(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
            SwitchRow(
                title = "Normal Alert Slider",
                subtitle = if (config.serviceEnabled) {
                    "Off, the slider only runs your macros"
                } else {
                    "On, for Ring, Vibrate and Silent"
                },
                checked = !config.serviceEnabled,
                onCheckedChange = onNormalSliderChange,
            )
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

        if (!config.serviceEnabled) {
            NormalSliderRing(
                position = editor.position,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 26.dp),
            )
            return@Column
        }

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
                    icon = shown.icon,
                    iconTint = shown.iconTint,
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

    if (showOptions && SlotEditorState.opensSomething(item)) {
        OptionsSheet(
            title = "${editor.position.displayName} options",
            wakeScreen = editor.wakeScreen(saved),
            onWakeScreen = { enabled ->
                editor.pickWakeScreen(enabled)
                if (inUse) onSaveSlot(saved.copy(wakeScreenForLaunch = enabled))
            },
            onDismiss = { showOptions = false },
        )
    }
}

/** Shows what the slider does by itself. Macros can't be edited until it is turned off. */
@Composable
private fun NormalSliderRing(position: SliderPosition, modifier: Modifier = Modifier) {
    ActionRing(palette = ActionItem.NO_ACTION.palette, modifier = modifier) {
        RingContent(
            icon = when (position) {
                SliderPosition.TOP -> Icons.Rounded.NotificationsOff
                SliderPosition.MIDDLE -> Icons.Rounded.Vibration
                SliderPosition.BOTTOM -> Icons.Rounded.Notifications
            },
            iconTint = MacroColors.textPrimary,
            appIcon = null,
            title = position.nativeRingerLabel,
            description = "Turn off Normal Alert Slider to use your macros.",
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
    icon: ImageVector,
    iconTint: Color,
    appIcon: ImageBitmap?,
    title: String,
    description: String,
    control: @Composable () -> Unit = {},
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
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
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
    else -> actionDescription(item, editor.recordingMode(saved), saved.position)
}

private fun actionDescription(item: ActionItem, mode: RecordingTriggerMode, position: SliderPosition): String {
    val trigger = when (val seconds = position.settleSeconds) {
        0 -> "Slide here"
        1 -> "Stay here for 1 second"
        else -> "Stay here for $seconds seconds"
    }
    return when (item) {
        ActionItem.VOICE_RECORDING -> when (mode) {
            RecordingTriggerMode.HOLD_IN_POSITION -> "$trigger to record. Slide away to save."
            RecordingTriggerMode.TOGGLE -> "$trigger to start. Do it again to save."
        }
        ActionItem.TORCH -> "$trigger to turn the torch on or off."
        ActionItem.DO_NOT_DISTURB -> "$trigger to turn it on or off."
        ActionItem.WIFI -> "$trigger to turn Wi-Fi on or off."
        ActionItem.BLUETOOTH -> "$trigger to turn Bluetooth on or off."
        ActionItem.AUTO_ROTATE -> "$trigger to turn auto-rotate on or off."
        ActionItem.OPEN_APP -> "$trigger to open this app."
        ActionItem.APP_SHORTCUT -> "$trigger to open this shortcut."
        ActionItem.NO_ACTION -> "Nothing happens when you slide here."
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
    val shizukuMissing = config.serviceEnabled && !shizukuReady
    val holdUnsupported = config.serviceEnabled && liveState.sliderHold == SliderHoldState.UNSUPPORTED
    val barModifier = Modifier.padding(horizontal = 16.dp)

    AnimatedVisibility(
        visible = recording != null || error != null || shizukuMissing || holdUnsupported,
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
            shizukuMissing -> NoticeBar(
                text = "Start Shizuku so sliding no longer changes Ring, Vibrate or Silent",
                accent = MacroColors.amber,
                actionText = "Setup",
                onAction = onOpenSetup,
                modifier = barModifier,
            )
            holdUnsupported -> NoticeBar(
                text = "This phone still changes Ring, Vibrate and Silent when you slide",
                accent = MacroColors.amber,
                actionText = "Setup",
                onAction = onOpenSetup,
                modifier = barModifier,
            )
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
    wakeScreen: Boolean,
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
                title = "Wake screen",
                subtitle = "Turns the screen on if the phone is locked",
                checked = wakeScreen,
                onCheckedChange = onWakeScreen,
            )
        }
    }
}
