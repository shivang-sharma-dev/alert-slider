package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import kotlin.math.hypot

/**
 * How the slider's magnet changed the compass reading during one movement.
 *
 * @param microTesla change along the y axis, the one the slider moves along.
 * @param rotationRadians how far the phone itself turned meanwhile, which changes the reading too.
 */
data class MagnetShift(val microTesla: Float, val rotationRadians: Float)

/**
 * Works out where a held slider is from the [MagnetShift] of each movement.
 *
 * One reading only tells how far the slider moved, so every position keeps a cost that says how
 * badly it fits all movements so far. That way a wrong or unclear reading is corrected by later
 * movements, at the latest by a full slide from one end to the other.
 */
class SliderPositionEstimator(start: SliderPosition) {
    companion object {
        /** Compass level of each position relative to Bottom, measured on the OnePlus Nord 4. */
        private val LEVELS = mapOf(
            SliderPosition.BOTTOM to 0f,
            SliderPosition.MIDDLE to 16.5f,
            SliderPosition.TOP to 31f,
        )

        /** Usual spread of the readings, in microtesla. */
        private const val SPREAD = 4f

        /** How much turning the phone by one radian can change the reading, in microtesla. */
        private const val SPREAD_PER_RADIAN = 25f

        /** How much better the best position must fit than the next one. */
        private const val CLEAR_MARGIN = 3f

        /** Keeps old movements from outweighing new ones. */
        private const val MAX_COST = 12f
    }

    private var costs: Map<SliderPosition, Float> =
        LEVELS.mapValues { (position, _) -> if (position == start) 0f else MAX_COST }

    /** The position after a movement, or null if more than one still fits. */
    fun onMovement(shift: MagnetShift): SliderPosition? {
        val spread = hypot(SPREAD, SPREAD_PER_RADIAN * shift.rotationRadians)
        val updated = LEVELS.mapValues { (_, newLevel) ->
            costs.minOf { (old, cost) ->
                val error = (shift.microTesla - (newLevel - LEVELS.getValue(old))) / spread
                cost + error * error
            }
        }
        val best = updated.minBy { it.value }
        costs = updated.mapValues { (_, cost) -> (cost - best.value).coerceAtMost(MAX_COST) }
        return best.key.takeIf { costs.all { (position, cost) -> position == best.key || cost >= CLEAR_MARGIN } }
    }

    /** A movement that couldn't be measured: the slider may be anywhere now. */
    fun onMissedMovement() {
        costs = LEVELS.mapValues { 0f }
    }
}
