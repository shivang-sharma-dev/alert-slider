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
 * Removed options, such as Macro Mode's `restorePreviousRingerMode`, are skipped.
 */
object SliderConfigCodec {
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
        return SliderConfiguration(
            serviceEnabled = runCatching { root["serviceEnabled"]?.jsonPrimitive?.booleanOrNull }
                .getOrNull() ?: false,
            slots = SliderPosition.entries.associateWith { position ->
                decodeSlot(position, savedSlots?.get(position.name) as? JsonObject)
            },
        )
    }

    private fun decodeSlot(position: SliderPosition, saved: JsonObject?): SlotConfig {
        val slot = saved
            ?.let { runCatching { json.decodeFromJsonElement(SlotConfig.serializer(), it) }.getOrNull() }
            ?: return SlotConfig(position)
        // Options belong to an action, so they are reset along with it.
        return if (slot.action is SliderAction.None) SlotConfig(position) else slot.copy(position = position)
    }
}
