package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettleGateTest {
    private val ran = mutableListOf<SliderPosition>()

    private fun SettleGate.slideTo(position: SliderPosition) = onArrived(position) { ran += position }

    @Test
    fun `sliding past middle only runs the final position`() = runTest {
        val gate = SettleGate(this)
        gate.slideTo(SliderPosition.MIDDLE)
        advanceTimeBy(1_900)
        gate.slideTo(SliderPosition.BOTTOM)
        advanceUntilIdle()
        assertEquals(listOf(SliderPosition.BOTTOM), ran)
    }

    @Test
    fun `middle runs once after two seconds`() = runTest {
        val gate = SettleGate(this)
        gate.slideTo(SliderPosition.MIDDLE)
        advanceTimeBy(1_999)
        runCurrent()
        assertEquals(emptyList<SliderPosition>(), ran)
        advanceTimeBy(2)
        assertEquals(listOf(SliderPosition.MIDDLE), ran)
    }

    @Test
    fun `top and bottom run straight away`() = runTest {
        val gate = SettleGate(this)
        gate.slideTo(SliderPosition.TOP)
        runCurrent()
        gate.slideTo(SliderPosition.BOTTOM)
        runCurrent()
        assertEquals(listOf(SliderPosition.TOP, SliderPosition.BOTTOM), ran)
    }

    @Test
    fun `moving on does not cut off an action that already started`() = runTest {
        val gate = SettleGate(this)
        gate.onArrived(SliderPosition.MIDDLE) {
            delay(500)
            ran += SliderPosition.MIDDLE
        }
        advanceTimeBy(2_100)
        gate.slideTo(SliderPosition.TOP)
        advanceUntilIdle()
        assertEquals(listOf(SliderPosition.TOP, SliderPosition.MIDDLE), ran)
    }

    @Test
    fun `cancel drops a waiting action`() = runTest {
        val gate = SettleGate(this)
        gate.slideTo(SliderPosition.MIDDLE)
        gate.cancel()
        advanceUntilIdle()
        assertEquals(emptyList<SliderPosition>(), ran)
    }
}
