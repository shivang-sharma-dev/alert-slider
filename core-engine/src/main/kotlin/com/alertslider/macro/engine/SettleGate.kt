package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Runs a position's action once the slider has stayed there for [SliderPosition.settleSeconds].
 * Moving on during the wait drops the action. An action that has already started is never cut off.
 *
 * Call from a single thread. [keepAwake] wraps the wait, which would otherwise stall while the
 * screen is off and the phone sleeps.
 */
class SettleGate(
    private val scope: CoroutineScope,
    private val keepAwake: suspend (wait: suspend () -> Unit) -> Unit = { wait -> wait() },
) {
    private var waiting: Job? = null

    fun onArrived(position: SliderPosition, action: suspend () -> Unit) {
        cancel()
        if (position.settleSeconds == 0) {
            scope.launch { action() }
            return
        }
        waiting = scope.launch {
            keepAwake { delay(position.settleSeconds * 1_000L) }
            waiting = null
            action()
        }
    }

    fun cancel() {
        waiting?.cancel()
        waiting = null
    }
}
