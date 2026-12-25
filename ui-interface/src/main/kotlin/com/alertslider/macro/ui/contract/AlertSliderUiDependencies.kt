package com.alertslider.macro.ui.contract

import com.alertslider.macro.model.DiagnosticsProvider
import com.alertslider.macro.model.EngineController
import com.alertslider.macro.model.RecordingsRepository
import com.alertslider.macro.model.SliderConfigRepository

/**
 * Platform-level intents/permissions bridged from :app so :ui-interface never imports
 * Android service/Shizuku internals directly.
 */
interface PlatformUiActions {
    fun requestMicAndNotificationPermissions()
    fun openDndPolicySettings()
    fun openOverlaySettings()
    fun openWriteSettings()
    fun openBatteryOptimizationSettings()
    fun openAppDetailsSettings()
    fun openDeveloperOptions()

    /** Opens the installed Shizuku. Does nothing if there is none. */
    fun openShizukuApp()
    fun shareRecordingUri(contentUri: String, displayName: String)
}

data class AlertSliderUiDependencies(
    val configRepository: SliderConfigRepository,
    val recordingsRepository: RecordingsRepository,
    val engineController: EngineController,
    val diagnosticsProvider: DiagnosticsProvider,
    val platformActions: PlatformUiActions,
)
