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
    data class Triggered(
        val newPosition: SliderPosition,
        val previousPosition: SliderPosition?,
        val restoredRingerMode: Boolean,
    ) : SliderTransitionResult
}

/**
 * Maps ringer mode broadcasts to [SliderPosition] and handles debounced Macro Mode restoration
 * so restoring the ringer mode never causes an infinite broadcast loop.
 */
class RingerModeRestorer(
    private val gateway: RingerModeGateway,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val debounceWindowMs: Long = 700L,
) {
    private var lastStableRingerMode: Int = gateway.getCurrentRingerMode()
    private var lastPosition: SliderPosition? = mapRingerModeToPosition(lastStableRingerMode)

    private var ignoreUntilEpochMs: Long = 0L
    private var expectedRestoredMode: Int? = null

    fun currentPosition(): SliderPosition =
        mapRingerModeToPosition(gateway.getCurrentRingerMode()) ?: SliderPosition.BOTTOM

    fun onRingerModeChanged(
        newRingerMode: Int,
        slotConfigProvider: (SliderPosition) -> SlotConfig,
    ): SliderTransitionResult {
        val now = clockMs()
        if (now < ignoreUntilEpochMs && newRingerMode == expectedRestoredMode) {
            expectedRestoredMode = null
            return SliderTransitionResult.Ignored
        }

        val newPosition = mapRingerModeToPosition(newRingerMode)
            ?: return SliderTransitionResult.Ignored

        val previousPosition = lastPosition
        val slotConfig = slotConfigProvider(newPosition)

        var didRestore = false
        if (slotConfig.restorePreviousRingerMode && lastStableRingerMode != newRingerMode) {
            expectedRestoredMode = lastStableRingerMode
            ignoreUntilEpochMs = now + debounceWindowMs
            didRestore = gateway.setRingerMode(lastStableRingerMode)
            if (!didRestore) {
                expectedRestoredMode = null
                ignoreUntilEpochMs = 0L
            }
        } else {
            lastStableRingerMode = newRingerMode
        }

        lastPosition = newPosition
        return SliderTransitionResult.Triggered(
            newPosition = newPosition,
            previousPosition = previousPosition,
            restoredRingerMode = didRestore,
        )
    }

    companion object {
        fun mapRingerModeToPosition(ringerMode: Int): SliderPosition? = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> SliderPosition.TOP
            AudioManager.RINGER_MODE_VIBRATE -> SliderPosition.MIDDLE
            AudioManager.RINGER_MODE_NORMAL -> SliderPosition.BOTTOM
            else -> null
        }
    }
}
