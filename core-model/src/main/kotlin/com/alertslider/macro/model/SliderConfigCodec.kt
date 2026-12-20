package com.alertslider.macro.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Encodes and decodes the persisted [SliderConfiguration] JSON, migrating older formats.
 *
 * Before the global stock-behaviour toggle existed, each slot carried its own
 * `restorePreviousRingerMode` ("Macro Mode") flag. When an old config is loaded and any slot
 * had that flag on, the user had opted out of the stock ringer change, so the new global
 * toggle starts off.
 */
object SliderConfigCodec {
    private const val STOCK_KEY = "stockSliderBehaviorEnabled"
    private const val LEGACY_RESTORE_KEY = "restorePreviousRingerMode"

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: SliderConfiguration): String =
        json.encodeToString(SliderConfiguration.serializer(), config)

    /** Returns null when [raw] cannot be parsed. */
    fun decodeOrNull(raw: String): SliderConfiguration? = runCatching {
        val element = json.parseToJsonElement(raw).jsonObject
        val decoded = json.decodeFromJsonElement(SliderConfiguration.serializer(), element)
        if (STOCK_KEY in element) {
            decoded
        } else {
            decoded.copy(stockSliderBehaviorEnabled = !anyLegacyRestoreEnabled(element))
        }
    }.getOrNull()

    private fun anyLegacyRestoreEnabled(root: JsonObject): Boolean {
        val slots = root["slots"] as? JsonObject ?: return false
        return slots.values.any { slot ->
            val restore = (slot as? JsonObject)?.get(LEGACY_RESTORE_KEY) ?: return@any false
            runCatching { restore.jsonPrimitive.booleanOrNull }.getOrNull() == true
        }
    }
}
