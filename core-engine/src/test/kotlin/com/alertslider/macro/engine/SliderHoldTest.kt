package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderHoldState
import com.alertslider.macro.shizuku.SliderCaptureException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SliderHoldTest {
    private val wanted = MutableStateFlow(true)
    private val slides = mutableListOf<Pair<Int, Boolean>>()
    private var state: SliderHoldState? = null
    private var attempts = 0

    private fun TestScope.holdWith(attempt: () -> Flow<Int>) {
        val hold = SliderHold(
            slides = {
                attempts++
                attempt()
            },
            onState = { state = it },
            onSlide = { position, isStart -> slides += position to isStart },
        )
        backgroundScope.launch { hold.run(wanted) }
        runCurrent()
    }

    @Test
    fun `only the first position is the start position`() = runTest {
        holdWith { flow { listOf(3, 1, 2).forEach { emit(it) }; awaitCancellation() } }
        assertEquals(listOf(3 to true, 1 to false, 2 to false), slides)
        assertEquals(SliderHoldState.HELD, state)
    }

    @Test
    fun `turning macros off lets go of the slider`() = runTest {
        var released = false
        holdWith { flow { emit(1); try { awaitCancellation() } finally { released = true } } }
        wanted.value = false
        runCurrent()
        assertEquals(true, released)
        assertEquals(SliderHoldState.RELEASED, state)
    }

    @Test
    fun `a lost slider is taken again without running a macro`() = runTest {
        holdWith {
            flow {
                emit(1)
                if (attempts == 1) throw SliderCaptureException("lost")
                awaitCancellation()
            }
        }
        assertEquals(SliderHoldState.RELEASED, state)
        advanceTimeBy(1_001)
        assertEquals(SliderHoldState.HELD, state)
        assertEquals(listOf(1 to true, 1 to true), slides)
    }

    @Test
    fun `a phone that refuses is only asked once`() = runTest {
        holdWith { flow { throw SliderCaptureException("refused", isSupported = false) } }
        advanceTimeBy(600_000)
        assertEquals(1, attempts)
        assertEquals(SliderHoldState.UNSUPPORTED, state)
    }
}
