package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderHoldState
import com.alertslider.macro.shizuku.SliderCaptureException
import com.alertslider.macro.shizuku.SliderHoldEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.FlowCollector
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
    private val moves = mutableListOf<Long>()
    private var state: SliderHoldState? = null
    private var attempts = 0

    private fun TestScope.holdWith(attempt: suspend FlowCollector<SliderHoldEvent>.() -> Unit) {
        val hold = SliderHold(
            attempt = {
                attempts++
                flow(attempt)
            },
            onState = { state = it },
            onMoved = { moves += it },
        )
        backgroundScope.launch { hold.run(wanted) }
        runCurrent()
    }

    @Test
    fun `passes on movements while the slider is held`() = runTest {
        holdWith {
            emit(SliderHoldEvent.Held)
            emit(SliderHoldEvent.Moved(7))
            awaitCancellation()
        }
        assertEquals(listOf(7L), moves)
        assertEquals(SliderHoldState.HELD, state)
    }

    @Test
    fun `turning macros off lets go of the slider`() = runTest {
        var released = false
        holdWith {
            emit(SliderHoldEvent.Held)
            try {
                awaitCancellation()
            } finally {
                released = true
            }
        }
        wanted.value = false
        runCurrent()
        assertEquals(true, released)
        assertEquals(SliderHoldState.RELEASED, state)
    }

    @Test
    fun `a lost slider is taken again`() = runTest {
        holdWith {
            emit(SliderHoldEvent.Held)
            if (attempts == 1) throw SliderCaptureException("lost")
            awaitCancellation()
        }
        assertEquals(SliderHoldState.RELEASED, state)
        advanceTimeBy(1_001)
        assertEquals(SliderHoldState.HELD, state)
        assertEquals(2, attempts)
    }

    @Test
    fun `a phone that refuses is only asked once`() = runTest {
        holdWith { throw SliderCaptureException("refused", isSupported = false) }
        advanceTimeBy(600_000)
        assertEquals(1, attempts)
        assertEquals(SliderHoldState.UNSUPPORTED, state)
    }
}
