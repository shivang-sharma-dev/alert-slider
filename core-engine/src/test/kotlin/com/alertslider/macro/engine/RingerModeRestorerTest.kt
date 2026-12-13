package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingerModeRestorerTest {

    private class FakeRingerGateway(var mode: Int) : RingerModeGateway {
        val setCalls = mutableListOf<Int>()
        override fun getCurrentRingerMode(): Int = mode
        override fun setRingerMode(mode: Int): Boolean {
            this.mode = mode
            setCalls += mode
            return true
        }
    }

    @Test
    fun `macro mode restores previous ringer mode and ignores bounce broadcast`() {
        var nowMs = 1_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(
            gateway = gateway,
            clockMs = { nowMs },
            debounceWindowMs = 700L,
        )

        val topMacroSlot = SlotConfig(
            position = SliderPosition.TOP,
            restorePreviousRingerMode = true,
        )

        // Slide to TOP (Silent)
        val first = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT) { topMacroSlot }
        assertTrue(first is SliderTransitionResult.Triggered)
        first as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, first.newPosition)
        assertEquals(SliderPosition.BOTTOM, first.previousPosition)
        assertTrue(first.restoredRingerMode)
        assertEquals(listOf(AudioManager.RINGER_MODE_NORMAL), gateway.setCalls)

        // System fires bounce RINGER_MODE_NORMAL within debounce window -> must be ignored
        nowMs = 1_250L
        val bounce = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_NORMAL) {
            SlotConfig(position = it)
        }
        assertEquals(SliderTransitionResult.Ignored, bounce)
    }

    @Test
    fun `normal mode updates stable ringer mode without restoring`() {
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway)

        val result = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_VIBRATE) {
            SlotConfig(position = it, restorePreviousRingerMode = false)
        }
        assertTrue(result is SliderTransitionResult.Triggered)
        result as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.MIDDLE, result.newPosition)
        assertFalse(result.restoredRingerMode)
        assertTrue(gateway.setCalls.isEmpty())
    }
}
