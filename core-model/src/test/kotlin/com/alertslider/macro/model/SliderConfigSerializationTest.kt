package com.alertslider.macro.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SliderConfigSerializationTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `round trip serialization preserves all SliderAction variants`() {
        val original = SliderConfiguration(
            serviceEnabled = true,
            stockSliderBehaviorEnabled = false,
            slots = mapOf(
                SliderPosition.TOP to SlotConfig(
                    position = SliderPosition.TOP,
                    action = SliderAction.VoiceRecording(RecordingTriggerMode.HOLD_IN_POSITION),
                    wakeScreenForLaunch = false,
                ),
                SliderPosition.MIDDLE to SlotConfig(
                    position = SliderPosition.MIDDLE,
                    action = SliderAction.LaunchShortcut(
                        packageName = "com.example.notes",
                        shortcutId = "new_note",
                        shortcutLabel = "New Note",
                    ),
                    wakeScreenForLaunch = true,
                ),
                SliderPosition.BOTTOM to SlotConfig(
                    position = SliderPosition.BOTTOM,
                    action = SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
                    wakeScreenForLaunch = false,
                ),
            ),
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SliderConfiguration>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `codec round trip keeps the global stock toggle`() {
        val original = SliderConfiguration(serviceEnabled = true, stockSliderBehaviorEnabled = false)
        assertEquals(original, SliderConfigCodec.decodeOrNull(SliderConfigCodec.encode(original)))
    }

    @Test
    fun `legacy config with macro mode on any slot migrates to stock behaviour off`() {
        val legacy = """
            {"serviceEnabled":true,"slots":{
              "TOP":{"position":"TOP","action":{"type":"com.alertslider.macro.model.SliderAction.None"},"restorePreviousRingerMode":true,"wakeScreenForLaunch":false},
              "BOTTOM":{"position":"BOTTOM","restorePreviousRingerMode":false}
            }}
        """.trimIndent()
        val decoded = SliderConfigCodec.decodeOrNull(legacy)!!
        assertEquals(false, decoded.stockSliderBehaviorEnabled)
        assertEquals(true, decoded.serviceEnabled)
    }

    @Test
    fun `legacy config without macro mode keeps stock behaviour on`() {
        val legacy = """{"serviceEnabled":false,"slots":{"TOP":{"position":"TOP","restorePreviousRingerMode":false}}}"""
        assertEquals(true, SliderConfigCodec.decodeOrNull(legacy)!!.stockSliderBehaviorEnabled)
    }

    @Test
    fun `explicit stock flag wins over legacy slot flags`() {
        val mixed = """{"stockSliderBehaviorEnabled":true,"slots":{"TOP":{"position":"TOP","restorePreviousRingerMode":true}}}"""
        assertEquals(true, SliderConfigCodec.decodeOrNull(mixed)!!.stockSliderBehaviorEnabled)
    }

    @Test
    fun `garbage input decodes to null`() {
        assertEquals(null, SliderConfigCodec.decodeOrNull("not json"))
    }
}
