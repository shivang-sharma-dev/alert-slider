package com.alertslider.macro.engine

import android.media.AudioManager
import com.alertslider.macro.model.SliderPosition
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
    fun `fallback with stock behaviour off ignores both dual bounce broadcasts`() {
        var nowMs = 1_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(
            gateway = gateway,
            clockMs = { nowMs },
            debounceWindowMs = 700L,
            dedupeWindowMs = 150L,
        )

        // Slide to TOP (Silent): dual system broadcasts arrive 5ms apart
        val first = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT, true, false)
        assertTrue(first is SliderTransitionResult.Triggered)
        first as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, first.newPosition)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, first.targetRestoredRingerMode)

        nowMs = 1_005L
        assertEquals(
            SliderTransitionResult.Ignored,
            restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT, true, false),
        )

        // Restoring NORMAL triggers two NORMAL bounce broadcasts within debounce window -> BOTH ignored
        nowMs = 1_020L
        assertEquals(
            SliderTransitionResult.Ignored,
            restorer.onRingerModeChanged(AudioManager.RINGER_MODE_NORMAL, true, false),
        )
        nowMs = 1_025L
        assertEquals(
            SliderTransitionResult.Ignored,
            restorer.onRingerModeChanged(AudioManager.RINGER_MODE_NORMAL, true, false),
        )
    }

    @Test
    fun `fallback with stock behaviour on lets the ringer change`() {
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { 1_000L })

        val toTop = restorer.onRingerModeChanged(AudioManager.RINGER_MODE_SILENT, true, true)
        toTop as SliderTransitionResult.Triggered
        assertNull(toTop.targetRestoredRingerMode)
        assertTrue(gateway.setCalls.isEmpty())
    }

    @Test
    fun `hardware slide with stock behaviour off restores ringer on every position`() {
        var nowMs = 10_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { nowMs })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        val toTop = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true, false)
        toTop as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, toTop.newPosition)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, toTop.targetRestoredRingerMode)

        nowMs += 5_000L
        val toMiddle = restorer.onHardwareSliderModeChanged(SliderPosition.MIDDLE, true, false)
        toMiddle as SliderTransitionResult.Triggered
        assertEquals(SliderPosition.TOP, toMiddle.previousPosition)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, toMiddle.targetRestoredRingerMode)

        // Back to Bottom: native mode already matches the kept mode, nothing to restore
        nowMs += 5_000L
        val toBottom = restorer.onHardwareSliderModeChanged(SliderPosition.BOTTOM, true, false)
        toBottom as SliderTransitionResult.Triggered
        assertNull(toBottom.targetRestoredRingerMode)
        assertEquals(listOf(AudioManager.RINGER_MODE_NORMAL, AudioManager.RINGER_MODE_NORMAL), gateway.setCalls)
    }

    @Test
    fun `hardware slide with stock behaviour on never touches the ringer`() {
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { 1_000L })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        val toTop = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true, true)
        toTop as SliderTransitionResult.Triggered
        assertNull(toTop.targetRestoredRingerMode)
        assertTrue(gateway.setCalls.isEmpty())
        assertEquals(AudioManager.RINGER_MODE_SILENT, restorer.stableRingerMode())
    }

    @Test
    fun `manual ringer change is kept on the next slide`() {
        var nowMs = 10_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { nowMs })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        // User picks Vibrate from Quick Settings, long after any slide
        nowMs += 10_000L
        restorer.onExternalRingerModeChanged(AudioManager.RINGER_MODE_VIBRATE)
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, restorer.stableRingerMode())

        nowMs += 10_000L
        val toTop = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true, false)
        toTop as SliderTransitionResult.Triggered
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, toTop.targetRestoredRingerMode)
    }

    @Test
    fun `ringer broadcast right before the hardware event is attributed to the slider`() {
        var nowMs = 10_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { nowMs })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        // OS writes Silent a few ms before alert_slider_mode changes
        nowMs += 10_000L
        restorer.onExternalRingerModeChanged(AudioManager.RINGER_MODE_SILENT)
        nowMs += 20L
        val toTop = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true, false)
        toTop as SliderTransitionResult.Triggered
        assertEquals(AudioManager.RINGER_MODE_NORMAL, toTop.targetRestoredRingerMode)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, restorer.stableRingerMode())
    }

    @Test
    fun `ringer broadcasts right after a slide are ignored`() {
        var nowMs = 10_000L
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { nowMs })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        restorer.onHardwareSliderModeChanged(SliderPosition.TOP, true, false)
        nowMs += 40L
        restorer.onExternalRingerModeChanged(AudioManager.RINGER_MODE_SILENT)
        assertEquals(AudioManager.RINGER_MODE_NORMAL, restorer.stableRingerMode())
    }

    @Test
    fun `service off only syncs the position`() {
        val gateway = FakeRingerGateway(AudioManager.RINGER_MODE_NORMAL)
        val restorer = RingerModeRestorer(gateway = gateway, clockMs = { 1_000L })
        restorer.syncInitialPosition(SliderPosition.BOTTOM)

        val result = restorer.onHardwareSliderModeChanged(SliderPosition.TOP, false, false)
        assertEquals(SliderTransitionResult.PositionSyncOnly(SliderPosition.TOP), result)
        assertTrue(gateway.setCalls.isEmpty())
    }
}
