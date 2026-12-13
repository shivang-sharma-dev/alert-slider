package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig

interface RingerModeGateway {
    fun getCurrentRingerMode(): Int
    fun setRingerMode(mode: Int): Boolean
}

sealed interface SliderTransitionResult {
    data object Ignored : SliderTransitionResult
    data class PositionSyncOnly(val position: SliderPosition) : SliderTransitionResult
    data class Triggered(
        val newPosition: SliderPosition,
        val previousPosition: SliderPosition?,
        val targetRestoredRingerMode: Int?,
    ) : SliderTransitionResult
}

/**
 * Maps Alert Slider hardware events (or fallback ringer broadcasts) to [SliderPosition]
 * and manages Macro Mode ringer restoration with bounce/duplicate protection.
 */
class RingerModeRestorer(
    private val gateway: RingerModeGateway,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val debounceWindowMs: Long = 700L,
    private val dedupeWindowMs: Long = 150L,
) {
    private var lastStableRingerMode: Int = gateway.getCurrentRingerMode()
    private var lastPosition: SliderPosition? = mapRingerModeToPosition(lastStableRingerMode)

    private var ignoreUntilEpochMs: Long = 0L
    private var expectedRestoredMode: Int? = null
    private var lastEventMode: Int? = null
    private var lastEventEpochMs: Long = 0L

    fun syncInitialPosition(hardwarePosition: SliderPosition?) {
        if (hardwarePosition != null) {
            lastPosition = hardwarePosition
        }
    }

    fun currentPosition(): SliderPosition =
        lastPosition ?: mapRingerModeToPosition(gateway.getCurrentRingerMode()) ?: SliderPosition.BOTTOM

    /**
     * Primary path for OxygenOS / ColorOS devices exposing `Settings.Global.alert_slider_mode`.
     * Restoring ringer mode never modifies `alert_slider_mode`, eliminating feedback loops.
     */
    fun onHardwareSliderModeChanged(
        hardwarePosition: SliderPosition,
        serviceEnabled: Boolean,
        slotConfigProvider: (SliderPosition) -> SlotConfig,
    ): SliderTransitionResult {
        if (hardwarePosition == lastPosition) {
            return SliderTransitionResult.Ignored
        }

        val previousPosition = lastPosition
        lastPosition = hardwarePosition

        val nativeRingerMode = mapPositionToRingerMode(hardwarePosition)
        if (!serviceEnabled) {
            lastStableRingerMode = nativeRingerMode
            return SliderTransitionResult.PositionSyncOnly(hardwarePosition)
        }

        val slotConfig = slotConfigProvider(hardwarePosition)
        val restoredTarget = if (slotConfig.restorePreviousRingerMode && lastStableRingerMode != nativeRingerMode) {
            if (gateway.setRingerMode(lastStableRingerMode)) lastStableRingerMode else null
        } else {
            lastStableRingerMode = nativeRingerMode
            null
        }

        return SliderTransitionResult.Triggered(
            newPosition = hardwarePosition,
            previousPosition = previousPosition,
            targetRestoredRingerMode = restoredTarget,
        )
    }

    /**
     * Fallback path when `alert_slider_mode` is unavailable: deduplicates dual system broadcasts
     * (`RINGER_MODE_CHANGED` + `INTERNAL_RINGER_MODE_CHANGED`) and ignores all bounce broadcasts
     * within [debounceWindowMs].
     */
    fun onRingerModeChanged(
        newRingerMode: Int,
        serviceEnabled: Boolean,
        slotConfigProvider: (SliderPosition) -> SlotConfig,
    ): SliderTransitionResult {
        val now = clockMs()
        if (now < ignoreUntilEpochMs && newRingerMode == expectedRestoredMode) {
            return SliderTransitionResult.Ignored
        }

        if (newRingerMode == lastEventMode && (now - lastEventEpochMs) < dedupeWindowMs) {
            return SliderTransitionResult.Ignored
        }
        lastEventMode = newRingerMode
        lastEventEpochMs = now

        val newPosition = mapRingerModeToPosition(newRingerMode)
            ?: return SliderTransitionResult.Ignored

        val previousPosition = lastPosition
        lastPosition = newPosition

        if (!serviceEnabled) {
            lastStableRingerMode = newRingerMode
            return SliderTransitionResult.PositionSyncOnly(newPosition)
        }

        val slotConfig = slotConfigProvider(newPosition)
        val restoredTarget = if (slotConfig.restorePreviousRingerMode && lastStableRingerMode != newRingerMode) {
            expectedRestoredMode = lastStableRingerMode
            ignoreUntilEpochMs = now + debounceWindowMs
            if (gateway.setRingerMode(lastStableRingerMode)) {
                lastStableRingerMode
            } else {
                expectedRestoredMode = null
                ignoreUntilEpochMs = 0L
                null
            }
        } else {
            lastStableRingerMode = newRingerMode
            null
        }

        return SliderTransitionResult.Triggered(
            newPosition = newPosition,
            previousPosition = previousPosition,
            targetRestoredRingerMode = restoredTarget,
        )
    }

    companion object {
        fun mapHardwareSettingToPosition(settingValue: Int): SliderPosition? = when (settingValue) {
            1 -> SliderPosition.TOP
            2 -> SliderPosition.MIDDLE
            3 -> SliderPosition.BOTTOM
            else -> null
        }

        fun mapRingerModeToPosition(ringerMode: Int): SliderPosition? = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> SliderPosition.TOP
            AudioManager.RINGER_MODE_VIBRATE -> SliderPosition.MIDDLE
            AudioManager.RINGER_MODE_NORMAL -> SliderPosition.BOTTOM
            else -> null
        }

        fun mapPositionToRingerMode(position: SliderPosition): Int = when (position) {
            SliderPosition.TOP -> AudioManager.RINGER_MODE_SILENT
            SliderPosition.MIDDLE -> AudioManager.RINGER_MODE_VIBRATE
            SliderPosition.BOTTOM -> AudioManager.RINGER_MODE_NORMAL
        }
    }
}
