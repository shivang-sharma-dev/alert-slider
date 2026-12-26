package com.alertslider.macro.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MagnetReadingsTest {
    private val ms = 1_000_000L

    private fun recording(untilMs: Long, turn: Float = 0f, level: (Long) -> Float) = MagnetReadings().apply {
        for (time in 0..untilMs step 10) {
            addCompass(time * ms, level(time))
            addTurn(time * ms, turn, 0f)
        }
    }

    @Test
    fun `measures the step across all signals of a movement`() {
        val readings = recording(untilMs = 2_000) { if (it < 1_000) -140f else if (it < 1_200) -124f else -110f }
        assertEquals(30f, readings.shift(1_000 * ms, 1_200 * ms)!!.microTesla, 0.01f)
    }

    @Test
    fun `ignores the moment of the movement and single odd readings`() {
        val readings = recording(untilMs = 2_000) {
            when (it) {
                in 960..1_040, 1_200L, 800L -> 500f
                else -> if (it < 1_000) -140f else -124f
            }
        }
        assertEquals(16f, readings.shift(1_000 * ms, 1_000 * ms)!!.microTesla, 0.01f)
    }

    @Test
    fun `reports how far the phone turned`() {
        val readings = recording(untilMs = 2_000, turn = 1f) { 0f }
        assertEquals(0.36f, readings.shift(1_000 * ms, 1_000 * ms)!!.rotationRadians, 0.02f)
    }

    @Test
    fun `waits for the readings after the last signal`() {
        assertFalse(recording(untilMs = 1_270) { 0f }.coverMovementEndingAt(1_000 * ms))
        assertTrue(recording(untilMs = 1_280) { 0f }.coverMovementEndingAt(1_000 * ms))
        assertNull(recording(untilMs = 2_000) { 0f }.shift(100 * ms, 100 * ms))
    }
}
