package com.alertslider.macro.engine

import android.content.Context
import android.content.Intent
import com.alertslider.macro.model.EngineController
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.flow.StateFlow

class AndroidEngineController(
    private val context: Context,
) : EngineController {

    override val liveState: StateFlow<EngineLiveState> = EngineRuntime.liveState

    override fun startService() {
        val intent = Intent(context, AlertSliderService::class.java).apply {
            action = AlertSliderService.ACTION_START
        }
        context.startForegroundService(intent)
    }

    override fun stopService() {
        val intent = Intent(context, AlertSliderService::class.java).apply {
            action = AlertSliderService.ACTION_STOP
        }
        context.startService(intent)
    }

    override fun stopActiveRecording() {
        val intent = Intent(context, AlertSliderService::class.java).apply {
            action = AlertSliderService.ACTION_STOP_RECORDING
        }
        context.startService(intent)
    }

    override fun testSlot(position: SliderPosition) {
        val intent = Intent(context, AlertSliderService::class.java).apply {
            action = AlertSliderService.ACTION_TEST_SLOT
            putExtra(AlertSliderService.EXTRA_POSITION, position.name)
        }
        context.startForegroundService(intent)
    }

    override fun clearError() {
        EngineRuntime.updateState { it.copy(lastError = null) }
    }
}
