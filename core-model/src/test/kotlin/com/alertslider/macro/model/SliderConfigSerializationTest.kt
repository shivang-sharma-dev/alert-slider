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
            slots = mapOf(
                SliderPosition.TOP to SlotConfig(
                    position = SliderPosition.TOP,
                    action = SliderAction.VoiceRecording(RecordingTriggerMode.HOLD_IN_POSITION),
                    restorePreviousRingerMode = true,
                    wakeScreenForLaunch = false,
                ),
                SliderPosition.MIDDLE to SlotConfig(
                    position = SliderPosition.MIDDLE,
                    action = SliderAction.LaunchShortcut(
                        packageName = "com.example.notes",
                        shortcutId = "new_note",
                        shortcutLabel = "New Note",
                    ),
                    restorePreviousRingerMode = true,
                    wakeScreenForLaunch = true,
                ),
                SliderPosition.BOTTOM to SlotConfig(
                    position = SliderPosition.BOTTOM,
                    action = SliderAction.SystemToggle(SystemToggleType.FLASHLIGHT),
                    restorePreviousRingerMode = false,
                    wakeScreenForLaunch = false,
                ),
            ),
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SliderConfiguration>(encoded)
        assertEquals(original, decoded)
    }
}
