package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderHoldState
import com.alertslider.macro.shizuku.SliderCaptureException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Holds the slider for as long as the user wants macros and Shizuku is ready, and takes it again
 * if it gets lost. While it is held, the system doesn't see the slider move.
 *
 * @param slides one attempt at holding the slider: emits its position now, then every slide, and
 *   fails when the slider can't be held or is lost.
 */
class SliderHold(
    private val slides: () -> Flow<Int>,
    private val onState: (SliderHoldState) -> Unit,
    private val onSlide: (rawPosition: Int, isStartPosition: Boolean) -> Unit,
) {
    companion object {
        private const val FIRST_RETRY_MS = 1_000L
        private const val LAST_RETRY_MS = 60_000L
    }

    suspend fun run(wanted: Flow<Boolean>) {
        wanted.distinctUntilChanged().collectLatest { hold ->
            onState(SliderHoldState.RELEASED)
            if (hold) holdUntilCancelled()
        }
    }

    private suspend fun holdUntilCancelled() {
        var retryMs = FIRST_RETRY_MS
        while (true) {
            var isStart = true
            try {
                slides().collect { raw ->
                    if (isStart) onState(SliderHoldState.HELD)
                    onSlide(raw, isStart)
                    isStart = false
                    retryMs = FIRST_RETRY_MS
                }
            } catch (e: SliderCaptureException) {
                if (!e.isSupported) {
                    onState(SliderHoldState.UNSUPPORTED)
                    return
                }
            }
            onState(SliderHoldState.RELEASED)
            delay(retryMs)
            retryMs = (retryMs * 2).coerceAtMost(LAST_RETRY_MS)
        }
    }
}
