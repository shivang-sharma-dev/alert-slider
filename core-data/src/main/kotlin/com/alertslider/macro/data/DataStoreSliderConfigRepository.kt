package com.alertslider.macro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    private val onboardingKey = booleanPreferencesKey("onboarding_completed")

    override val configFlow: Flow<SliderConfiguration> =
        context.sliderDataStore.data
            .map { prefs -> SliderConfigCodec.decode(prefs[configKey]) }
            .catch { emit(SliderConfiguration()) }

    override val onboardingCompletedFlow: Flow<Boolean> =
        context.sliderDataStore.data
            .map { prefs -> prefs[onboardingKey] ?: false }
            .catch { emit(false) }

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

    override suspend fun setWakeScreenForLaunch(enabled: Boolean) {
        updateConfig { current ->
            current.copy(wakeScreenForLaunch = enabled)
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sliderDataStore.edit { prefs -> prefs[onboardingKey] = completed }
    }

    private suspend fun updateConfig(transform: (SliderConfiguration) -> SliderConfiguration) {
        context.sliderDataStore.edit { prefs ->
            val updated = transform(SliderConfigCodec.decode(prefs[configKey]))
            prefs[configKey] = SliderConfigCodec.encode(updated)
        }
    }
}
