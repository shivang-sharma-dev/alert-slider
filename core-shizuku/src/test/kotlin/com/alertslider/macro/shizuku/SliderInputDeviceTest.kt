package com.alertslider.macro.shizuku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SliderInputDeviceTest {

    private fun device(number: Int, name: String, events: String) =
        "add device $number: /dev/input/event$number\n  name:     \"$name\"\n  events:\n$events" +
            "  input props:\n    <none>\n"

    private val volumeKeys = device(1, "gpio-keys", "    KEY (0001): 0072  0073  0074 \n")
    private val touchscreen = device(
        2,
        "touchpanel",
        "    KEY (0001): 003d  014a \n    ABS (0003): 002f  : value 0, min 0, max 9, fuzz 0, flat 0, resolution 0\n",
    )
    private val slider = device(5, "oplus,hall_tri_state_key", "    KEY (0001): 003d \n")

    @Test
    fun findsTheSliderAmongOtherDevices() {
        assertEquals("/dev/input/event5", SliderInputDevice.findPath(volumeKeys + slider + touchscreen))
        assertEquals("/dev/input/event5", SliderInputDevice.findPath(volumeKeys + touchscreen + slider))
    }

    @Test
    fun skipsPhonesWithoutASlider() {
        assertNull(SliderInputDevice.findPath(volumeKeys + touchscreen))
        assertNull(SliderInputDevice.findPath(""))
    }

    @Test
    fun skipsASliderThatSharesItsDeviceWithOtherKeys() {
        val sameLine = device(5, "oplus,hall_tri_state_key", "    KEY (0001): 003d  0072 \n")
        val nextLine = device(5, "oplus,hall_tri_state_key", "    KEY (0001): 003d \n                0074 \n")
        val withSwitch = device(5, "oplus,hall_tri_state_key", "    KEY (0001): 003d \n    SW  (0005): 0000 \n")
        listOf(sameLine, nextLine, withSwitch).forEach { assertNull(SliderInputDevice.findPath(it)) }
    }

    @Test
    fun oneSlideIsAPressAndARelease() {
        for (eventSize in listOf(16, 24)) {
            val press = event(eventSize, type = 1, code = 61, value = 1)
            val release = event(eventSize, type = 1, code = 61, value = 0)
            val sync = event(eventSize, type = 0, code = 0, value = 0)
            assertTrue(containsSlide(press + sync + release + sync, eventSize))
            assertFalse(containsSlide(release + sync, eventSize))
            assertFalse(containsSlide(event(eventSize, type = 1, code = 114, value = 1), eventSize))
            assertFalse(containsSlide(ByteArray(0), eventSize))
        }
    }

    private fun containsSlide(bytes: ByteArray, eventSize: Int) =
        SliderInputDevice.containsSlide(bytes, bytes.size, eventSize)

    private fun event(size: Int, type: Int, code: Int, value: Int): ByteArray =
        ByteBuffer.allocate(size).order(ByteOrder.nativeOrder())
            .putShort(size - 8, type.toShort())
            .putShort(size - 6, code.toShort())
            .putInt(size - 4, value)
            .array()
}
