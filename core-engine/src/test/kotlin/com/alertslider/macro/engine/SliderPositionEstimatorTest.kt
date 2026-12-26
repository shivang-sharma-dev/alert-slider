package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SliderPosition.BOTTOM
import com.alertslider.macro.model.SliderPosition.MIDDLE
import com.alertslider.macro.model.SliderPosition.TOP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SliderPositionEstimatorTest {
    private fun SliderPositionEstimator.move(microTesla: Float, turn: Float = 0f): SliderPosition? =
        onMovement(MagnetShift(microTesla, turn))

    /** The smallest and largest shift of every move recorded on the Nord 4. */
    @Test
    fun `recorded shifts lead to the right position`() {
        val recorded = listOf(
            Triple(BOTTOM, MIDDLE, listOf(16f, 19f)),
            Triple(MIDDLE, TOP, listOf(16f, 17f)),
            Triple(BOTTOM, TOP, listOf(26f, 32f)),
            Triple(TOP, MIDDLE, listOf(-10f, -17f)),
            Triple(MIDDLE, BOTTOM, listOf(-14f, -19f)),
            Triple(TOP, BOTTOM, listOf(-30f, -35f)),
        )
        for ((from, to, shifts) in recorded) {
            shifts.forEach { assertEquals("$from by $it", to, SliderPositionEstimator(from).move(it)) }
        }
    }

    @Test
    fun `a slide that returns keeps its position`() {
        SliderPosition.entries.forEach {
            assertEquals(it, SliderPositionEstimator(it).move(2f))
            assertEquals(it, SliderPositionEstimator(it).move(-2f))
        }
    }

    @Test
    fun `a shift between two positions is unclear`() {
        assertNull(SliderPositionEstimator(BOTTOM).move(23.5f))
        assertNull(SliderPositionEstimator(TOP).move(-7f))
    }

    @Test
    fun `turning the phone makes the same shift unclear`() {
        assertEquals(MIDDLE, SliderPositionEstimator(BOTTOM).move(12f))
        assertNull(SliderPositionEstimator(BOTTOM).move(12f, turn = 0.5f))
    }

    @Test
    fun `an impossible move is unclear and a full slide corrects it`() {
        val estimator = SliderPositionEstimator(TOP)
        assertNull(estimator.move(16f))
        assertEquals(BOTTOM, estimator.move(-31f))
        assertEquals(MIDDLE, estimator.move(16f))
    }

    @Test
    fun `after a missed movement a full slide finds the position again`() {
        val estimator = SliderPositionEstimator(BOTTOM)
        estimator.onMissedMovement()
        assertNull(estimator.move(-16f))
        assertEquals(TOP, estimator.move(31f))
    }
}
