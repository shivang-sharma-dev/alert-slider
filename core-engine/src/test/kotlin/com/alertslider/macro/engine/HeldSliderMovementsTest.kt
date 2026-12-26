package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HeldSliderMovementsTest {
    private val measured = mutableListOf<Pair<Long, Long>>()
    private val positions = mutableListOf<SliderPosition?>()

    private fun TestScope.follow(vararg shifts: Float?): HeldSliderMovements {
        val left = ArrayDeque(shifts.toList())
        return HeldSliderMovements(
            scope = backgroundScope,
            estimator = SliderPositionEstimator(SliderPosition.BOTTOM),
            measure = { first, last ->
                measured += first / 1_000_000 to last / 1_000_000
                left.removeFirst()?.let { MagnetShift(it, 0f) }
            },
            onMoved = { positions += it },
        )
    }

    private fun TestScope.signalAfter(ms: Long, movements: HeldSliderMovements) {
        advanceTimeBy(ms)
        runCurrent()
        movements.onSignal(currentTime * 1_000_000)
        runCurrent()
    }

    @Test
    fun `signals close together are one movement`() = runTest {
        val movements = follow(30f)
        signalAfter(1_000, movements)
        signalAfter(200, movements)
        advanceTimeBy(1_000)
        assertEquals(listOf(1_000L to 1_200L), measured)
        assertEquals(listOf<SliderPosition?>(SliderPosition.TOP), positions)
    }

    @Test
    fun `separate slides are measured one by one`() = runTest {
        val movements = follow(16f, 16f, -30f)
        repeat(3) { signalAfter(1_000, movements) }
        advanceTimeBy(1_000)
        assertEquals(listOf(1_000L to 1_000L, 2_000L to 2_000L, 3_000L to 3_000L), measured)
        assertEquals(
            listOf<SliderPosition?>(SliderPosition.MIDDLE, SliderPosition.TOP, SliderPosition.BOTTOM),
            positions,
        )
    }

    @Test
    fun `a movement without a reading has no position`() = runTest {
        val movements = follow(null)
        signalAfter(1_000, movements)
        advanceTimeBy(1_000)
        assertEquals(listOf<SliderPosition?>(null), positions)
    }
}
