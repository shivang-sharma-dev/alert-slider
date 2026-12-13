package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `fallback macro mode ignores both dual bounce broadcasts`() {
        var nowMs = 1_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(
            gateway = gateway,
            clockMs = { nowMs },
            debounceWindowMs = 700L,
            dedupeWindowMs = 150L,
        )

        val topMacroSlot = SlotConfig(
            position = SliderPosition.TOP,
            restorePreviousRingerMode = true,
        )

        // Slide to TOP (Silent): dual system broadcasts arrive 5ms apart
        val first = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT, true) { topMacroSlot }
        assertTrue(first is SliderTransitionResult.Triggered)
        first as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, first.newPosition)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, first.targetRestoredRingerMode)

        nowMs = 1_005L
        val duplicateSilent = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT, true) { topMacroSlot }
        assertEquals(SliderTransitionResult.Ignored, duplicateSilent)

        // Restoring NORMAL triggers two NORMAL bounce broadcasts within debounce window -> BOTH ignored
        nowMs = 1_020L
        assertEquals(
            SliderTransitionResult.Ignored,
            restorer.onRingerModeChanged(AudioManager.RINGER_MODE_NORMAL, true) { SlotConfig(it) },
        )
        nowMs = 1_025L
        assertEquals(
            SliderTransitionResult.Ignored,
            restorer.onRingerModeChanged(AudioManager.RINGER_MODE_NORMAL, true) { SlotConfig(it) },
        )
    }

    @Test
    fun `hardware alert_slider_mode restores ringer and tracks direct return to Bottom`() {
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway)
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        val topMacro = SlotConfig(position = SliderPosition.TOP, restorePreviousRingerMode = true)
        val bottomNormal = SlotConfig(position = SliderPosition.BOTTOM, restorePreviousRingerMode = false)

        // Slide Bottom -> Top with Macro Mode
        val toTop = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true) {
            if (it == SliderPosition.TOP) topMacro else bottomNormal
        }
        assertTrue(toTop is SliderTransitionResult.Triggered)
        toTop as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, toTop.newPosition)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, toTop.targetRestoredRingerMode)
        assertEquals(listOf(AudioManager.RINGER_MODE_NORMAL), gateway.setCalls)

        // Slide directly Top -> Bottom: hardware position change is STILL detected cleanly
        val toBottom = restorer.onHardwareSliderModeChanged(SliderPosition.BOTTOM, true) { bottomNormal }
        assertTrue(toBottom is SliderTransitionResult.Triggered)
        toBottom as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.BOTTOM, toBottom.newPosition)
        assertEquals(SliderPosition.TOP, toBottom.previousPosition)
        assertNull(toBottom.targetRestoredRingerMode)
    }
}
