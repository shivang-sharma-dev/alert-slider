package com.alertslider.macro.ui.screens.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.ui.design.components.ActionItem

/**
 * The position on screen plus any changes not yet saved with Set. Every edit is null until the
 * user makes it, so an untouched editor simply mirrors the saved slot.
 */
@Stable
class SlotEditorState(initialPosition: SliderPosition) {
    var position by mutableStateOf(initialPosition)
        private set

    private var pickedItem by mutableStateOf<ActionItem?>(null)
    private var pickedMode by mutableStateOf<RecordingTriggerMode?>(null)
    private var pickedApp by mutableStateOf<SliderAction.LaunchApp?>(null)
    private var pickedShortcut by mutableStateOf<SliderAction.LaunchShortcut?>(null)
    private var pickedRestoreRinger by mutableStateOf<Boolean?>(null)
    private var pickedWakeScreen by mutableStateOf<Boolean?>(null)

    /** Moves to [newPosition], dropping unsaved changes. Does nothing if it is already shown. */
    fun show(newPosition: SliderPosition) {
        if (newPosition == position) return
        position = newPosition
        discardChanges()
    }

    fun discardChanges() {
        pickedItem = null
        pickedMode = null
        pickedApp = null
        pickedShortcut = null
        pickedRestoreRinger = null
        pickedWakeScreen = null
    }

    fun pick(item: ActionItem) {
        pickedItem = item
    }

    fun pickMode(mode: RecordingTriggerMode) {
        pickedMode = mode
    }

    /** Takes the result of the app or shortcut picker. */
    fun pickTarget(action: SliderAction) {
        when (action) {
            is SliderAction.LaunchApp -> pickedApp = action
            is SliderAction.LaunchShortcut -> pickedShortcut = action
            else -> return
        }
        pickedItem = ActionItem.of(action)
    }

    fun pickRestoreRinger(enabled: Boolean) {
        pickedRestoreRinger = enabled
    }

    fun pickWakeScreen(enabled: Boolean) {
        pickedWakeScreen = enabled
    }

    fun item(saved: SlotConfig): ActionItem = pickedItem ?: ActionItem.of(saved.action)

    fun app(saved: SlotConfig): SliderAction.LaunchApp? =
        pickedApp ?: saved.action as? SliderAction.LaunchApp

    fun shortcut(saved: SlotConfig): SliderAction.LaunchShortcut? =
        pickedShortcut ?: saved.action as? SliderAction.LaunchShortcut

    fun recordingMode(saved: SlotConfig): RecordingTriggerMode =
        pickedMode
            ?: (saved.action as? SliderAction.VoiceRecording)?.triggerMode
            ?: RecordingTriggerMode.HOLD_IN_POSITION

    /** The slot as Set would save it, or null while an app or shortcut still has to be chosen. */
    fun draft(saved: SlotConfig): SlotConfig? {
        val item = item(saved)
        val action = when (item) {
            ActionItem.NO_ACTION -> return SlotConfig(saved.position)
            ActionItem.VOICE_RECORDING -> SliderAction.VoiceRecording(recordingMode(saved))
            ActionItem.TORCH -> SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT)
            ActionItem.DO_NOT_DISTURB -> SliderAction.SystemToggle(SystemToggleType.DND)
            ActionItem.WIFI -> SliderAction.SystemToggle(SystemToggleType.WIFI)
            ActionItem.BLUETOOTH -> SliderAction.SystemToggle(SystemToggleType.BLUETOOTH)
            ActionItem.AUTO_ROTATE -> SliderAction.SystemToggle(SystemToggleType.AUTO_ROTATION)
            ActionItem.OPEN_APP -> app(saved) ?: return null
            ActionItem.APP_SHORTCUT -> shortcut(saved) ?: return null
        }
        return SlotConfig(
            position = saved.position,
            action = action,
            restorePreviousRingerMode = restoreRinger(saved),
            wakeScreenForLaunch = opensSomething(item) && wakeScreen(saved),
        )
    }

    fun restoreRinger(saved: SlotConfig): Boolean = pickedRestoreRinger ?: saved.restorePreviousRingerMode

    fun wakeScreen(saved: SlotConfig): Boolean = pickedWakeScreen ?: saved.wakeScreenForLaunch

    /** True when the action shown is the one already saved for this position. */
    fun isInUse(saved: SlotConfig): Boolean = draft(saved)?.action == saved.action

    companion object {
        fun opensSomething(item: ActionItem): Boolean =
            item == ActionItem.OPEN_APP || item == ActionItem.APP_SHORTCUT
    }
}
