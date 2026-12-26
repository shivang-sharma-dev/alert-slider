package com.alertslider.macro.model

import kotlinx.serialization.Serializable

/**
 * Physical positions of the OnePlus Alert Slider.
 */
@Serializable
enum class SliderPosition(
    val displayName: String,
    val nativeRingerLabel: String,
    /**
     * How long the slider has to stay here before the action runs. Only Middle waits, because it
     * is the one position the slider passes on the way to another.
     */
    val settleSeconds: Int = 0,
) {
    TOP(displayName = "Top", nativeRingerLabel = "Silent"),
    MIDDLE(displayName = "Middle", nativeRingerLabel = "Vibrate", settleSeconds = 1),
    BOTTOM(displayName = "Bottom", nativeRingerLabel = "Ring"),
}

@Serializable
enum class RecordingTriggerMode {
    /** Starts recording when entering the slot; stops and saves when sliding away. */
    HOLD_IN_POSITION,

    /** Starts recording on entering the slot; stops on re-entering or notification Stop. */
    TOGGLE,
}

@Serializable
enum class SystemToggleType(val displayName: String) {
    FLASHLIGHT("Flashlight"),
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    DND("Do Not Disturb"),
    AUTO_ROTATION("Auto-Rotation"),
}

@Serializable
sealed interface SliderAction {
    @Serializable
    data object None : SliderAction

    @Serializable
    data class VoiceRecording(
        val triggerMode: RecordingTriggerMode = RecordingTriggerMode.HOLD_IN_POSITION,
    ) : SliderAction

    @Serializable
    data class LaunchApp(
        val packageName: String,
        val appLabel: String,
    ) : SliderAction

    @Serializable
    data class LaunchShortcut(
        val packageName: String,
        val shortcutId: String,
        val shortcutLabel: String,
    ) : SliderAction

    @Serializable
    data class SystemToggle(
        val toggleType: SystemToggleType,
    ) : SliderAction
}

@Serializable
data class SlotConfig(
    val position: SliderPosition,
    val action: SliderAction = SliderAction.None,
)

@Serializable
data class SliderConfiguration(
    /**
     * True when the slider runs macros. False when it is a normal Alert Slider, which only
     * switches between Ring, Vibrate and Silent.
     */
    val serviceEnabled: Boolean = false,
    /** Turns the screen on when an app or shortcut has to wait for the phone to be unlocked. */
    val wakeScreenForLaunch: Boolean = false,
    val slots: Map<SliderPosition, SlotConfig> = defaultSlots(),
) {
    fun slotFor(position: SliderPosition): SlotConfig =
        slots[position] ?: SlotConfig(position = position)

    companion object {
        fun defaultSlots(): Map<SliderPosition, SlotConfig> =
            SliderPosition.entries.associateWith { SlotConfig(position = it) }
    }
}

data class AudioRecordingItem(
    val id: Long,
    val displayName: String,
    val contentUri: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedEpochSec: Long,
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

data class AppShortcutInfo(
    val packageName: String,
    val shortcutId: String,
    val shortLabel: String,
    val longLabel: String = "",
)

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
}

data class DiagnosticStatus(
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val isServiceRunning: Boolean = false,
    val hasMicPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasDndPolicyAccess: Boolean = false,
    val hasSystemAlertWindow: Boolean = false,
    val hasWriteSettings: Boolean = false,
    val isBatteryOptimizationDisabled: Boolean = false,
    val androidSdkInt: Int = 0,
)

sealed interface RecordingState {
    data object Idle : RecordingState
    data class Recording(
        val startedAtEpochMs: Long,
        val triggerPosition: SliderPosition,
        val triggerMode: RecordingTriggerMode,
        val fileName: String,
    ) : RecordingState
}

/** Whether MacroAlerts keeps the slider away from the system, so the ringer doesn't change. */
enum class SliderHoldState {
    RELEASED,
    HELD,

    /** This phone doesn't allow it. Macros run, but the ringer still changes too. */
    UNSUPPORTED,
}

data class EngineLiveState(
    val currentPosition: SliderPosition = SliderPosition.BOTTOM,
    val isServiceRunning: Boolean = false,
    val recordingState: RecordingState = RecordingState.Idle,
    val sliderHold: SliderHoldState = SliderHoldState.RELEASED,
    val lastTriggeredSummary: String? = null,
    val lastError: String? = null,
    val pendingUnlockLaunchLabel: String? = null,
)
