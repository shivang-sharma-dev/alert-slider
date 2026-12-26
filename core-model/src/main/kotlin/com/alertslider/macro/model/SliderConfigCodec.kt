package com.alertslider.macro.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reads and writes the saved slider configuration.
 *
 * Each slot is decoded on its own, so an action this version no longer knows (such as the Deep
 * Link action from 0.1.0-beta.1) only resets that slot to No action and leaves the others alone.
 * Wake screen used to be saved per slot, so it starts on if any slot that opens something had it on.
 * Removed options, such as Macro Mode's `restorePreviousRingerMode`, are skipped.
 */
object SliderConfigCodec {
    private const val WAKE_SCREEN_KEY = "wakeScreenForLaunch"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(configuration: SliderConfiguration): String = json.encodeToString(configuration)

    fun decode(raw: String?): SliderConfiguration {
        if (raw.isNullOrBlank()) return SliderConfiguration()
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            ?: return SliderConfiguration()
        val savedSlots = root["slots"] as? JsonObject
        val slots = SliderPosition.entries.associateWith { position ->
            decodeSlot(position, savedSlots?.get(position.name) as? JsonObject)
        }
        return SliderConfiguration(
            serviceEnabled = root.boolean("serviceEnabled") ?: false,
            wakeScreenForLaunch = root.boolean(WAKE_SCREEN_KEY) ?: slots.values.any { slot ->
                val opensSomething = slot.action is SliderAction.LaunchApp || slot.action is SliderAction.LaunchShortcut
                opensSomething && (savedSlots?.get(slot.position.name) as? JsonObject)?.boolean(WAKE_SCREEN_KEY) == true
            },
            slots = slots,
        )
    }

    private fun JsonObject.boolean(key: String): Boolean? =
        runCatching { get(key)?.jsonPrimitive?.booleanOrNull }.getOrNull()

    private fun decodeSlot(position: SliderPosition, saved: JsonObject?): SlotConfig {
        val slot = saved
            ?.let { runCatching { json.decodeFromJsonElement(SlotConfig.serializer(), it) }.getOrNull() }
            ?: return SlotConfig(position)
        return slot.copy(position = position)
    }
}
