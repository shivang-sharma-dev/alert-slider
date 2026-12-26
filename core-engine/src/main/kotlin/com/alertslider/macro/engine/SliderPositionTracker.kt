package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition

sealed interface SliderTransitionResult {
    data object Ignored : SliderTransitionResult
    data class PositionSyncOnly(val position: SliderPosition) : SliderTransitionResult
    data class Triggered(val newPosition: SliderPosition) : SliderTransitionResult
}

/**
 * Turns slider readings into position changes. Repeated readings of the same position are ignored,
 * which also covers the two ringer broadcasts Android sends for a single slide. The ringer itself
 * is left to the system.
 */
class SliderPositionTracker(initialPosition: SliderPosition?) {
    private var lastPosition: SliderPosition? = initialPosition

    fun currentPosition(): SliderPosition = lastPosition ?: SliderPosition.BOTTOM

    fun onPosition(position: SliderPosition, serviceEnabled: Boolean): SliderTransitionResult {
        if (position == lastPosition) return SliderTransitionResult.Ignored
        lastPosition = position

        return if (serviceEnabled) {
            SliderTransitionResult.Triggered(position)
        } else {
            SliderTransitionResult.PositionSyncOnly(position)
        }
    }

    /** The slider moved, but it isn't clear where to. Any position counts as a change after this. */
    fun onPositionUnknown() {
        lastPosition = null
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
    }
}
