package com.alertslider.macro.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SliderConfigCodecTest {

    @Test
    fun `round trip preserves every action`() {
        val original = SliderConfiguration(
            serviceEnabled = true,
            slots = mapOf(
                SliderPosition.TOP to SlotConfig(
                    position = SliderPosition.TOP,
                    action = SliderAction.VoiceRecording(RecordingTriggerMode.TOGGLE),
                    restorePreviousRingerMode = true,
                ),
                SliderPosition.MIDDLE to SlotConfig(
                    position = SliderPosition.MIDDLE,
                    action = SliderAction.LaunchShortcut("com.example.notes", "new_note", "New Note"),
                    wakeScreenForLaunch = true,
                ),
                SliderPosition.BOTTOM to SlotConfig(
                    position = SliderPosition.BOTTOM,
                    action = SliderAction.LaunchApp("com.example.music", "Music"),
                ),
            ),
        )

        assertEquals(original, SliderConfigCodec.decode(SliderConfigCodec.encode(original)))
    }

    /** Exact format written by 0.1.0-beta.1. */
    @Test
    fun `removed deep link becomes no action and other slots survive`() {
        val beta = """
            {"serviceEnabled":true,"slots":{
            "TOP":{"position":"TOP","action":{
              "type":"com.alertslider.macro.model.SliderAction.VoiceRecording","triggerMode":"TOGGLE"},
              "restorePreviousRingerMode":true,"wakeScreenForLaunch":false},
            "MIDDLE":{"position":"MIDDLE","action":{
              "type":"com.alertslider.macro.model.SliderAction.LaunchDeepLink",
              "uri":"https://example.com","label":"Example"},
              "restorePreviousRingerMode":true,"wakeScreenForLaunch":true},
            "BOTTOM":{"position":"BOTTOM","action":{
              "type":"com.alertslider.macro.model.SliderAction.SystemToggle","toggleType":"FLASHLIGHT"},
              "restorePreviousRingerMode":false,"wakeScreenForLaunch":false}}}
        """.trimIndent()

        val decoded = SliderConfigCodec.decode(beta)

        assertEquals(true, decoded.serviceEnabled)
        assertEquals(
            SlotConfig(SliderPosition.TOP, SliderAction.VoiceRecording(RecordingTriggerMode.TOGGLE), true),
            decoded.slotFor(SliderPosition.TOP),
        )
        assertEquals(SlotConfig(SliderPosition.MIDDLE), decoded.slotFor(SliderPosition.MIDDLE))
        assertEquals(
            SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
            decoded.slotFor(SliderPosition.BOTTOM).action,
        )
    }

    @Test
    fun `missing or unreadable data falls back to defaults`() {
        assertEquals(SliderConfiguration(), SliderConfigCodec.decode(null))
        assertEquals(SliderConfiguration(), SliderConfigCodec.decode("not json"))
    }
}
