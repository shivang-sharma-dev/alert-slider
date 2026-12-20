package com.alertslider.macro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alertslider.macro.model.SliderConfigCodec
import com.alertslider.macro.model.SliderConfigRepository
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SlotConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.sliderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alert_slider_config",
)

class DataStoreSliderConfigRepository(
    private val context: Context,
) : SliderConfigRepository {

    private val configKey = stringPreferencesKey("slider_configuration_json")

    override val configFlow: Flow<SliderConfiguration> =
        context.sliderDataStore.data
            .map { prefs ->
                val raw = prefs[configKey]
                if (raw.isNullOrBlank()) {
                    SliderConfiguration()
                } else {
                    SliderConfigCodec.decodeOrNull(raw) ?: SliderConfiguration()
                }
            }
            .catch { emit(SliderConfiguration()) }

    override suspend fun updateSlot(slot: SlotConfig) {
        updateConfig { current ->
            current.copy(
                slots = current.slots + (slot.position to slot),
            )
        }
    }

    override suspend fun setServiceEnabled(enabled: Boolean) {
        updateConfig { current ->
            current.copy(serviceEnabled = enabled)
        }
    }

    override suspend fun setStockSliderBehaviorEnabled(enabled: Boolean) {
        updateConfig { current ->
            current.copy(stockSliderBehaviorEnabled = enabled)
        }
    }

    private suspend fun updateConfig(transform: (SliderConfiguration) -> SliderConfiguration) {
        context.sliderDataStore.edit { prefs ->
            val current = prefs[configKey]?.let(SliderConfigCodec::decodeOrNull)
                ?: SliderConfiguration()
            val updated = transform(current)
            prefs[configKey] = SliderConfigCodec.encode(updated)
        }
    }
}
