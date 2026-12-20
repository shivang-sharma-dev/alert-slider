package com.alertslider.macro.engine

import com.alertslider.macro.model.AppShortcutInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.KeyguardManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.PowerManager
import android.provider.Settings
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.model.SlotConfig
import com.alertslider.macro.model.SystemToggleType
import com.alertslider.macro.shizuku.ShizukuBridge

interface LaunchEnvironment {
    fun isDeviceLockedOrScreenOff(): Boolean
    fun wakeScreenBriefly()
}

class AndroidLaunchEnvironment(
    private val context: Context,
) : LaunchEnvironment {
    override fun isDeviceLockedOrScreenOff(): Boolean {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        val isInteractive = powerManager?.isInteractive ?: true
        val isLocked = keyguardManager?.isKeyguardLocked ?: false
        return !isInteractive || isLocked
    }

    override fun wakeScreenBriefly() {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        @Suppress("DEPRECATION")
        val wakeLock = powerManager.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "AlertSliderMacro:LaunchWakeLock",
        )
        runCatching {
            wakeLock.acquire(3_000L)
        }
    }
}

data class DispatchOutcome(
    val summary: String? = null,
    val error: String? = null,
    val pendingUnlockLabel: String? = null,
    val recordingStartedOrStopped: Boolean = false,
)

/**
 * Executes SliderAction for a slot, respecting Hold-in-position recording stops,
 * OxygenOS 16 / ColorOS 17 BAL rules, and deferred lock-screen launches.
 */
class ActionDispatcher(
    private val context: Context,
    private val shizukuBridge: ShizukuBridge,
    private val recordingController: AudioRecordingController,
    private val launchEnvironment: LaunchEnvironment = AndroidLaunchEnvironment(context),
    private val onBeforeStartRecording: () -> Unit = {},
    private val onAfterStopRecording: () -> Unit = {},
) {
    private var torchEnabled = false
    private var pendingLaunchAction: SliderAction? = null
    private val manifestShortcutReader = ManifestShortcutReader(context)

    private val cameraManager: CameraManager? by lazy {
        context.getSystemService(CameraManager::class.java)?.also { cm ->
            cm.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        torchEnabled = enabled
                    }
                },
                null,
            )
        }
    }

    suspend fun handlePositionTransition(
        newPosition: SliderPosition,
        previousPosition: SliderPosition?,
        configuration: SliderConfiguration,
    ): DispatchOutcome {
        // 1. Check if we were recording in HOLD_IN_POSITION mode and left that slot
        val currentRec = recordingController.recordingState.value
        if (currentRec is RecordingState.Recording &&
            currentRec.triggerMode == RecordingTriggerMode.HOLD_IN_POSITION &&
            currentRec.triggerPosition != newPosition
        ) {
            recordingController.stopRecording()
            onAfterStopRecording()
            val newSlot = configuration.slotFor(newPosition)
            if (newSlot.action is SliderAction.None) {
                return DispatchOutcome(
                    summary = "Saved ${currentRec.fileName}",
                    recordingStartedOrStopped = true,
                )
            }
        }

        val slot = configuration.slotFor(newPosition)
        return executeSlotAction(slot)
    }

    suspend fun executeSlotAction(slot: SlotConfig): DispatchOutcome {
        return when (val action = slot.action) {
            is SliderAction.None -> DispatchOutcome()

            is SliderAction.VoiceRecording -> handleRecordingAction(slot.position, action)

            is SliderAction.SystemToggle -> handleSystemToggle(action.toggleType)

            is SliderAction.LaunchApp,
            is SliderAction.LaunchShortcut,
            is SliderAction.LaunchDeepLink -> handleLaunchAction(action, slot.wakeScreenForLaunch)
        }
    }

    suspend fun flushPendingLaunchOnUnlock(): DispatchOutcome? {
        val pending = pendingLaunchAction ?: return null
        pendingLaunchAction = null
        return executeLaunchNow(pending)
    }

    fun clearPendingLaunch() {
        pendingLaunchAction = null
    }

    private fun handleRecordingAction(
        position: SliderPosition,
        action: SliderAction.VoiceRecording,
    ): DispatchOutcome {
        val active = recordingController.recordingState.value
        if (active is RecordingState.Recording) {
            return if (action.triggerMode == RecordingTriggerMode.TOGGLE) {
                recordingController.stopRecording()
                onAfterStopRecording()
                DispatchOutcome(
                    summary = "Saved ${active.fileName}",
                    recordingStartedOrStopped = true,
                )
            } else {
                DispatchOutcome(summary = "Recording active: ${active.fileName}")
            }
        }

        onBeforeStartRecording()
        return recordingController.startRecording(position, action.triggerMode).fold(
            onSuccess = { name ->
                DispatchOutcome(
                    summary = "Recording started: $name",
                    recordingStartedOrStopped = true,
                )
            },
            onFailure = { err ->
                onAfterStopRecording()
                DispatchOutcome(error = "Recording failed: ${err.message ?: "Check Mic permission"}")
            },
        )
    }

    private suspend fun handleSystemToggle(type: SystemToggleType): DispatchOutcome {
        return when (type) {
            SystemToggleType.FLASHLIGHT -> toggleFlashlight()
            SystemToggleType.DND -> toggleDnd()
            SystemToggleType.AUTO_ROTATION -> toggleAutoRotation()
            SystemToggleType.WIFI -> toggleWifi()
            SystemToggleType.BLUETOOTH -> toggleBluetooth()
        }
    }

    private fun toggleFlashlight(): DispatchOutcome {
        val cm = cameraManager ?: return DispatchOutcome(error = "CameraManager unavailable")
        val backFlashCameraId = cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return DispatchOutcome(error = "No flashlight hardware found")

        val next = !torchEnabled
        return runCatching {
            cm.setTorchMode(backFlashCameraId, next)
            torchEnabled = next
            DispatchOutcome(summary = "Flashlight ${if (next) "ON" else "OFF"}")
        }.getOrElse {
            DispatchOutcome(error = "Flashlight toggle failed: ${it.message}")
        }
    }

    private fun toggleDnd(): DispatchOutcome {
        val nm = context.getSystemService(NotificationManager::class.java)
            ?: return DispatchOutcome(error = "NotificationManager unavailable")
        if (!nm.isNotificationPolicyAccessGranted) {
            return DispatchOutcome(error = "Grant Do Not Disturb access in Setup")
        }
        val nextFilter = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(nextFilter)
        val enabled = nextFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        return DispatchOutcome(summary = "Do Not Disturb ${if (enabled) "ON" else "OFF"}")
    }

    private suspend fun toggleAutoRotation(): DispatchOutcome {
        val current = Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            0,
        )
        val next = if (current == 1) 0 else 1
        val enable = next == 1

        if (shizukuBridge.setAutoRotation(enable)) {
            return DispatchOutcome(summary = "Auto-Rotation ${if (enable) "ON" else "OFF"}")
        }

        val wroteNatively = if (Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    next,
                )
                Settings.System.getInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    -1,
                ) == next
            }.getOrDefault(false)
        } else {
            false
        }

        return if (wroteNatively) {
            DispatchOutcome(summary = "Auto-Rotation ${if (enable) "ON" else "OFF"}")
        } else {
            DispatchOutcome(error = "Auto-Rotation requires Shizuku or Modify System Settings")
        }
    }

    private suspend fun toggleWifi(): DispatchOutcome {
        val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
        val currentlyEnabled = wifiManager?.isWifiEnabled ?: false
        val ok = shizukuBridge.toggleWifi(!currentlyEnabled)
        return if (ok) {
            DispatchOutcome(summary = "Wi-Fi ${if (!currentlyEnabled) "ON" else "OFF"}")
        } else {
            DispatchOutcome(error = "Wi-Fi toggle requires Shizuku running")
        }
    }

    private suspend fun toggleBluetooth(): DispatchOutcome {
        val currentlyEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) != 0
        }.getOrElse {
            runCatching {
                val btManager = context.getSystemService(BluetoothManager::class.java)
                btManager?.adapter?.isEnabled == true
            }.getOrDefault(false)
        }
        val ok = shizukuBridge.toggleBluetooth(!currentlyEnabled)
        return if (ok) {
            DispatchOutcome(summary = "Bluetooth ${if (!currentlyEnabled) "ON" else "OFF"}")
        } else {
            DispatchOutcome(error = "Bluetooth toggle requires Shizuku running")
        }
    }

    private suspend fun handleLaunchAction(
        action: SliderAction,
        wakeScreenForLaunch: Boolean,
    ): DispatchOutcome {
        if (launchEnvironment.isDeviceLockedOrScreenOff()) {
            if (wakeScreenForLaunch) {
                launchEnvironment.wakeScreenBriefly()
            }
            pendingLaunchAction = action
            val label = actionLabel(action)
            return DispatchOutcome(
                summary = "Queued on lock screen: $label",
                pendingUnlockLabel = label,
            )
        }
        return executeLaunchNow(action)
    }

    private suspend fun executeLaunchNow(action: SliderAction): DispatchOutcome {
        return when (action) {
            is SliderAction.LaunchApp -> {
                val ok = shizukuBridge.launchApp(action.packageName) ||
                    launchAppFallback(action.packageName)
                if (ok) {
                    DispatchOutcome(summary = "Launched ${action.appLabel}")
                } else {
                    DispatchOutcome(error = "Failed to launch ${action.appLabel}")
                }
            }

            is SliderAction.LaunchShortcut -> launchShortcut(action)

            is SliderAction.LaunchDeepLink -> {
                val ok = shizukuBridge.launchDeepLink(action.uri) ||
                    launchDeepLinkFallback(action.uri)
                if (ok) {
                    DispatchOutcome(summary = "Opened ${action.label}")
                } else {
                    DispatchOutcome(error = "Failed to open ${action.uri}")
                }
            }

            else -> DispatchOutcome()
        }
    }

    /**
     * 1. Ask the system shortcut service (ILauncherApps via Shizuku), which handles dynamic and
     *    pinned shortcuts. 2. Replay the manifest shortcut's intent through the Shizuku shell,
     *    then from this app. 3. Open the app so the slide still does something.
     */
    private suspend fun launchShortcut(action: SliderAction.LaunchShortcut): DispatchOutcome {
        if (shizukuBridge.launchShortcut(action.packageName, action.shortcutId)) {
            return DispatchOutcome(summary = "Opened shortcut: ${action.shortcutLabel}")
        }

        val manifestIntent = withContext(Dispatchers.IO) {
            manifestShortcutReader.find(action.packageName, action.shortcutId)?.intents?.lastOrNull()
        }
        if (manifestIntent != null) {
            val shellOutput = shizukuBridge.runShell(manifestIntent.toAmStartCommand())
            if (isAmStartSuccess(shellOutput)) {
                return DispatchOutcome(summary = "Opened shortcut: ${action.shortcutLabel}")
            }
            val direct = runCatching {
                context.startActivity(manifestIntent.toIntent())
                true
            }.getOrDefault(false)
            if (direct) {
                return DispatchOutcome(summary = "Opened shortcut: ${action.shortcutLabel}")
            }
        }

        return if (shizukuBridge.launchApp(action.packageName) || launchAppFallback(action.packageName)) {
            DispatchOutcome(
                summary = "Opened app",
                error = "Couldn't open the \"${action.shortcutLabel}\" shortcut directly, so the app was opened instead",
            )
        } else {
            DispatchOutcome(error = "Shortcut launch requires Shizuku running")
        }
    }

    private fun launchAppFallback(packageName: String): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return false
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun launchDeepLinkFallback(uri: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun actionLabel(action: SliderAction): String = when (action) {
        is SliderAction.LaunchApp -> action.appLabel
        is SliderAction.LaunchShortcut -> action.shortcutLabel
        is SliderAction.LaunchDeepLink -> action.label
        else -> "Action"
    }
}

/** `am start` exits 0 even for some failures, so also check what it printed. */
internal fun isAmStartSuccess(shellOutput: String?): Boolean {
    if (shellOutput == null || !shellOutput.startsWith("EXIT=0")) return false
    val failureMarkers = listOf("Error:", "Error type", "Exception", "Permission Denial", "unable to resolve")
    return failureMarkers.none { shellOutput.contains(it, ignoreCase = true) }
}

/** Manifest shortcuts first, then service-only ones; service labels fill blanks. */
internal fun mergeShortcuts(
    fromManifest: List<AppShortcutInfo>,
    fromService: List<AppShortcutInfo>,
): List<AppShortcutInfo> {
    val serviceById = fromService.associateBy { it.shortcutId }
    val manifestIds = fromManifest.map { it.shortcutId }.toSet()
    val enrichedManifest = fromManifest.map { manifest ->
        val service = serviceById[manifest.shortcutId]
        if (service != null && manifest.shortLabel == manifest.shortcutId && service.shortLabel.isNotBlank()) {
            manifest.copy(shortLabel = service.shortLabel)
        } else {
            manifest
        }
    }
    return enrichedManifest + fromService.filter { it.shortcutId !in manifestIds }
}

