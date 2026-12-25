package com.alertslider.macro.engine

import com.alertslider.macro.model.SliderPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class SliderPositionTrackerTest {

    @Test
    fun `each new position triggers once`() {
        val tracker = SliderPositionTracker(SliderPosition.BOTTOM)

        assertEquals(
            SliderTransitionResult.Triggered(SliderPosition.TOP, previousPosition = SliderPosition.BOTTOM),
            tracker.onPosition(SliderPosition.TOP, serviceEnabled = true),
        )
        // The second ringer broadcast for the same slide.
        assertEquals(SliderTransitionResult.Ignored, tracker.onPosition(SliderPosition.TOP, serviceEnabled = true))
        assertEquals(
            SliderTransitionResult.Triggered(SliderPosition.BOTTOM, previousPosition = SliderPosition.TOP),
            tracker.onPosition(SliderPosition.BOTTOM, serviceEnabled = true),
        )
    }

    @Test
    fun `position is still followed while the service is off`() {
        val tracker = SliderPositionTracker(SliderPosition.BOTTOM)

        assertEquals(
            SliderTransitionResult.PositionSyncOnly(SliderPosition.MIDDLE),
            tracker.onPosition(SliderPosition.MIDDLE, serviceEnabled = false),
        )
        assertEquals(SliderPosition.MIDDLE, tracker.currentPosition())
    }
}
