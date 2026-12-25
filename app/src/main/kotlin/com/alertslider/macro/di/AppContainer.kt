package com.alertslider.macro.di

import android.content.Context
import android.content.Intent
import com.alertslider.macro.MainActivity
import com.alertslider.macro.data.DataStoreSliderConfigRepository
import com.alertslider.macro.data.MediaStoreRecordingsRepository
import com.alertslider.macro.engine.ActionDispatcher
import com.alertslider.macro.engine.AndroidDiagnosticsProvider
import com.alertslider.macro.engine.AndroidEngineController
import com.alertslider.macro.engine.AudioRecordingController
import com.alertslider.macro.engine.EngineRuntime
import com.alertslider.macro.engine.EngineServiceDependencies
import com.alertslider.macro.model.DiagnosticsProvider
import com.alertslider.macro.model.EngineController
import com.alertslider.macro.model.RecordingsRepository
import com.alertslider.macro.model.SliderConfigRepository
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.shizuku.ShizukuBridge
import kotlinx.coroutines.flow.Flow

class AppContainer(context: Context) : EngineServiceDependencies {
    private val appContext = context.applicationContext

    override val shizukuBridge: ShizukuBridge by lazy { ShizukuBridge(appContext) }
    val configRepository: SliderConfigRepository by lazy {
        DataStoreSliderConfigRepository(appContext)
    }
    val recordingsRepository: RecordingsRepository by lazy {
        MediaStoreRecordingsRepository(appContext)
    }
    override val recordingController: AudioRecordingController by lazy {
        AudioRecordingController(appContext, recordingsRepository)
    }
    override val actionDispatcher: ActionDispatcher by lazy {
        ActionDispatcher(
            context = appContext,
            shizukuBridge = shizukuBridge,
            recordingController = recordingController,
        )
    }
    val engineController: EngineController by lazy { AndroidEngineController(appContext) }
    val diagnosticsProvider: DiagnosticsProvider by lazy {
        AndroidDiagnosticsProvider(appContext, shizukuBridge)
    }

    override val configFlow: Flow<SliderConfiguration>
        get() = configRepository.configFlow

    override val launchActivityIntent: Intent
        get() = Intent(appContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

    init {
        EngineRuntime.dependenciesProvider = { this }
    }
}
