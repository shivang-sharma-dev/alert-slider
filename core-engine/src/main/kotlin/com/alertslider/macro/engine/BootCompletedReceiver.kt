package com.alertslider.macro.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restarts [AlertSliderService] in `specialUse` mode after reboot when enabled.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED &&
            intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val deps = EngineRuntime.dependenciesProvider?.invoke()
                val enabled = deps?.configFlow?.first()?.serviceEnabled ?: false
                if (enabled) {
                    val svcIntent = Intent(context, AlertSliderService::class.java).apply {
                        action = AlertSliderService.ACTION_START
                    }
                    context.startForegroundService(svcIntent)
                }
            }
            pendingResult.finish()
        }
    }
}
