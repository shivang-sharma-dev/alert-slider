package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition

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
 * Maps Alert Slider hardware events (or fallback ringer broadcasts) to [SliderPosition] and,
 * when the global stock slider behaviour is turned off, reverts the ringer change the OS makes
 * on every slide (with bounce/duplicate protection).
 */
class RingerModeRestorer(
    private val gateway: RingerModeGateway,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val debounceWindowMs: Long = 700L,
    private val dedupeWindowMs: Long = 150L,
    /**
     * Ringer broadcasts this close to a hardware slider event are attributed to the slider
     * (the OS's own ringer write, or our restore) instead of to the user.
     */
    private val sliderAttributionWindowMs: Long = 1_500L,
) {
    private var lastStableRingerMode: Int = gateway.getCurrentRingerMode()
    private var previousStableRingerMode: Int = lastStableRingerMode
    private var lastStableChangedAtMs: Long = Long.MIN_VALUE / 2
    private var lastSliderEventAtMs: Long = Long.MIN_VALUE / 2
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

    /** The ringer mode the user chose outside the slider, which is kept while stock behaviour is off. */
    fun stableRingerMode(): Int = lastStableRingerMode

    /**
     * Primary path for OxygenOS / ColorOS devices exposing `Settings.Global.alert_slider_mode`.
     * Restoring ringer mode never modifies `alert_slider_mode`, eliminating feedback loops.
     */
    fun onHardwareSliderModeChanged(
        hardwarePosition: SliderPosition,
        serviceEnabled: Boolean,
        stockBehaviorEnabled: Boolean,
    ): SliderTransitionResult {
        if (hardwarePosition == lastPosition) {
            return SliderTransitionResult.Ignored
        }

        val now = clockMs()
        val previousPosition = lastPosition
        lastPosition = hardwarePosition

        // The OS may broadcast its ringer change just before writing alert_slider_mode; that
        // change belongs to the slider, not to the user, so undo it from the stable record.
        if (now - lastStableChangedAtMs < sliderAttributionWindowMs) {
            lastStableRingerMode = previousStableRingerMode
            lastStableChangedAtMs = Long.MIN_VALUE / 2
        }
        lastSliderEventAtMs = now

        val nativeRingerMode = mapPositionToRingerMode(hardwarePosition)
        if (!serviceEnabled) {
            lastStableRingerMode = nativeRingerMode
            return SliderTransitionResult.PositionSyncOnly(hardwarePosition)
        }

        val restoredTarget = if (!stockBehaviorEnabled && lastStableRingerMode != nativeRingerMode) {
            if (gateway.setRingerMode(lastStableRingerMode)) lastStableRingerMode else null
        } else {
            if (stockBehaviorEnabled) lastStableRingerMode = nativeRingerMode
            null
        }

        return SliderTransitionResult.Triggered(
            newPosition = hardwarePosition,
            previousPosition = previousPosition,
            targetRestoredRingerMode = restoredTarget,
        )
    }

    /**
     * Ringer changes seen while the hardware `alert_slider_mode` path is active. Changes far from
     * any slider event come from the user (volume keys, Quick Settings) and become the mode that
     * is kept while stock behaviour is off.
     */
    fun onExternalRingerModeChanged(newRingerMode: Int) {
        val now = clockMs()
        if (now - lastSliderEventAtMs < sliderAttributionWindowMs) return
        if (mapRingerModeToPosition(newRingerMode) == null) return
        if (newRingerMode == lastStableRingerMode) return
        previousStableRingerMode = lastStableRingerMode
        lastStableRingerMode = newRingerMode
        lastStableChangedAtMs = now
    }

    /**
     * Fallback path when `alert_slider_mode` is unavailable: deduplicates dual system broadcasts
     * (`RINGER_MODE_CHANGED` + `INTERNAL_RINGER_MODE_CHANGED`) and ignores all bounce broadcasts
     * within [debounceWindowMs]. Without the hardware setting a manual ringer change cannot be
     * told apart from a slide, so while stock behaviour is off every change is reverted.
     */
    fun onRingerModeChanged(
        newRingerMode: Int,
        serviceEnabled: Boolean,
        stockBehaviorEnabled: Boolean,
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

        val restoredTarget = if (!stockBehaviorEnabled && lastStableRingerMode != newRingerMode) {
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
