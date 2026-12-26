package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Turns the signals of a held slider into positions. One movement can send several signals, for
 * example when the slider passes Middle, so signals that follow closely are measured together.
 */
class HeldSliderMovements(
    scope: CoroutineScope,
    private val estimator: SliderPositionEstimator,
    private val measure: suspend (firstSignalNanos: Long, lastSignalNanos: Long) -> MagnetShift?,
    private val keepAwake: suspend (block: suspend () -> Unit) -> Unit = { block -> block() },
    private val onMoved: (SliderPosition?) -> Unit,
) {
    companion object {
        /** Longer than the time after a signal that [SliderMagnetSensor] measures. */
        const val SAME_MOVEMENT_MS = 300L
        private const val SAME_MOVEMENT_NANOS = SAME_MOVEMENT_MS * 1_000_000L
    }

    private val signals = Channel<Long>(Channel.UNLIMITED)

    private val job = scope.launch {
        var next: Long? = null
        while (true) {
            val first = next ?: signals.receive()
            next = null
            keepAwake {
                var last = first
                while (next == null) {
                    val signal = withTimeoutOrNull(SAME_MOVEMENT_MS) { signals.receive() } ?: break
                    if (signal - last < SAME_MOVEMENT_NANOS) last = signal else next = signal
                }
                val shift = measure(first, last)
                if (shift == null) estimator.onMissedMovement()
                onMoved(shift?.let(estimator::onMovement))
            }
        }
    }

    fun onSignal(elapsedRealtimeNanos: Long) {
        signals.trySend(elapsedRealtimeNanos)
    }

    fun stop() = job.cancel()
}
