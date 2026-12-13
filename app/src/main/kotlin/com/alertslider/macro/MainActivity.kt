package com.alertslider.macro

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.alertslider.macro.ui.contract.AlertSliderUiDependencies
import com.alertslider.macro.ui.contract.PlatformUiActions
import com.alertslider.macro.ui.navigation.AlertSliderApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val container by lazy { (application as AlertSliderApplication).container }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        lifecycleScope.launch {
            container.diagnosticsProvider.refreshDiagnostics()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )

        // Ensure service is started if enabled in saved preferences
        lifecycleScope.launch {
            if (container.configRepository.configFlow.first().serviceEnabled) {
                container.engineController.startService()
            }
        }

        val platformActions = object : PlatformUiActions {
            override fun requestMicAndNotificationPermissions() {
                val perms = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permissionLauncher.launch(perms)
            }

            override fun openDndPolicySettings() {
                startSafeSettingsIntent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            }

            override fun openOverlaySettings() {
                startSafeSettingsIntent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                )
            }

            override fun openWriteSettings() {
                startSafeSettingsIntent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:$packageName"),
                )
            }

            override fun openBatteryOptimizationSettings() {
                startSafeSettingsIntent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName"),
                )
            }

            override fun openAppDetailsSettings() {
                startSafeSettingsIntent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName"),
                )
            }

            override fun openDeveloperOptions() {
                startSafeSettingsIntent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            }

            override fun openShizukuApp() {
                val intent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (intent != null) {
                    startActivity(intent)
                } else {
                    startSafeSettingsIntent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://shizuku.rikka.app/download/"),
                    )
                }
            }

            override fun shareRecordingUri(contentUri: String, displayName: String) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "audio/mp4"
                    putExtra(Intent.EXTRA_STREAM, Uri.parse(contentUri))
                    putExtra(Intent.EXTRA_SUBJECT, displayName)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Recording"))
            }
        }

        val deps = AlertSliderUiDependencies(
            configRepository = container.configRepository,
            recordingsRepository = container.recordingsRepository,
            engineController = container.engineController,
            diagnosticsProvider = container.diagnosticsProvider,
            platformActions = platformActions,
        )

        setContent {
            AlertSliderApp(deps = deps)
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            container.diagnosticsProvider.refreshDiagnostics()
        }
    }

    private fun startSafeSettingsIntent(action: String, data: Uri? = null) {
        val intent = Intent(action, data).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
