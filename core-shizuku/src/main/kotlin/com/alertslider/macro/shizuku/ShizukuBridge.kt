package com.alertslider.macro.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.ShizukuStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import rikka.shizuku.Shizuku

sealed interface SliderHoldEvent {
    data object Held : SliderHoldEvent
    data class Moved(val elapsedRealtimeNanos: Long) : SliderHoldEvent
}

/** [isSupported] is false when trying again would give the same answer. */
class SliderCaptureException(
    message: String,
    val isSupported: Boolean = true,
    cause: Throwable? = null,
) : Exception(message, cause)

class ShizukuBridge(
    private val context: Context,
) {
    companion object {
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 10042
        private const val BIND_TIMEOUT_MS = 3500L
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val bindMutex = Mutex()

    private val _status = MutableStateFlow(computeStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var userService: IShizukuUserService? = null

    @Volatile
    private var pendingBindDeferred: CompletableDeferred<IShizukuUserService?>? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuUserService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("shizuku_service")
            .debuggable(false)
            .version(3)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val stub = service?.let { IShizukuUserService.Stub.asInterface(it) }
            userService = stub
            pendingBindDeferred?.complete(stub)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        refreshStatus()
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
        if (requestCode == REQUEST_CODE_SHIZUKU) {
            refreshStatus()
        }
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun refreshStatus(): ShizukuStatus {
        val next = computeStatus()
        _status.value = next
        return next
    }

    fun requestPermission() {
        if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
        }
        refreshStatus()
    }

    suspend fun toggleWifi(enable: Boolean): Boolean {
        val cmd = if (enable) {
            "cmd wifi set-wifi-enabled enabled || svc wifi enable"
        } else {
            "cmd wifi set-wifi-enabled disabled || svc wifi disable"
        }
        return runShell(cmd)?.startsWith("EXIT=0") == true
    }

    suspend fun toggleBluetooth(enable: Boolean): Boolean {
        val cmd = if (enable) {
            "cmd bluetooth_manager enable || svc bluetooth enable"
        } else {
            "cmd bluetooth_manager disable || svc bluetooth disable"
        }
        return runShell(cmd)?.startsWith("EXIT=0") == true
    }

    suspend fun setAutoRotation(enable: Boolean): Boolean {
        val mode = if (enable) "free" else "lock"
        val value = if (enable) 1 else 0
        val cmd = "cmd window user-rotation $mode || settings put system accelerometer_rotation $value"
        return runShell(cmd)?.startsWith("EXIT=0") == true
    }

    /**
     * Keeps the slider away from the system for as long as this is collected, so sliding no longer
     * changes the ringer or shows its Live Alert. Emits [SliderHoldEvent.Held] once, then every
     * movement.
     *
     * Fails with [SliderCaptureException] if the slider can't be held or is let go.
     */
    fun holdSlider(): Flow<SliderHoldEvent> = callbackFlow {
        val service = getOrBindService() ?: throw SliderCaptureException("Shizuku didn't connect")
        val lost = { close(SliderCaptureException("The slider was released")) }
        val callback = object : ISliderCaptureCallback.Stub() {
            override fun onMoved(elapsedRealtimeNanos: Long) {
                trySend(SliderHoldEvent.Moved(elapsedRealtimeNanos))
            }

            override fun onLost() {
                lost()
            }
        }
        val deathRecipient = IBinder.DeathRecipient { lost() }
        try {
            service.asBinder().linkToDeath(deathRecipient, 0)
            val result = service.startSliderCapture(callback)
            if (result != SliderCapture.HELD) {
                throw SliderCaptureException(SliderCapture.describe(result), isSupported = false)
            }
            trySend(SliderHoldEvent.Held)
            awaitClose()
        } catch (e: RemoteException) {
            throw SliderCaptureException("Shizuku stopped", cause = e)
        } finally {
            runCatching { service.stopSliderCapture(callback) }
            runCatching { service.asBinder().unlinkToDeath(deathRecipient, 0) }
        }
    }.buffer(Channel.UNLIMITED).flowOn(Dispatchers.IO)

    /** [mode] is NORMAL, VIBRATE or SILENT. The shell command only exists on Android 16 and newer. */
    suspend fun setRingerMode(mode: String): Boolean =
        runShell("cmd audio set-ringer-mode $mode")?.startsWith("EXIT=0") == true

    suspend fun launchApp(packageName: String): Boolean = withService { service ->
        service.launchComponent(packageName)
    } ?: false

    suspend fun launchShortcut(packageName: String, shortcutId: String): Boolean = withService { service ->
        service.launchShortcut(packageName, shortcutId, 0)
    } ?: false

    suspend fun queryShortcuts(packageName: String): List<AppShortcutInfo> {
        val rawJson = withService { service ->
            service.queryShortcutsJson(packageName)
        } ?: return emptyList()

        return runCatching {
            json.decodeFromString<List<SerializableShortcut>>(rawJson).map { it.toModel() }
        }.getOrDefault(emptyList())
    }

    /**
     * Auto-grants runtime/appops permissions & Doze whitelist for OxygenOS 16 / ColorOS 17 stability.
     */
    suspend fun autoGrantPrivilegedPermissions(): Result<String> {
        if (refreshStatus() != ShizukuStatus.READY) {
            return Result.failure(IllegalStateException("Shizuku is not ready."))
        }
        val pkg = context.packageName
        val commands = listOf(
            "pm grant $pkg android.permission.RECORD_AUDIO",
            "pm grant $pkg android.permission.POST_NOTIFICATIONS",
            "pm grant $pkg android.permission.BLUETOOTH_CONNECT",
            "appops set $pkg SYSTEM_ALERT_WINDOW allow",
            "appops set $pkg WRITE_SETTINGS allow",
            "cmd notification allow_dnd $pkg",
            "dumpsys deviceidle whitelist +$pkg",
        )
        val combined = commands.joinToString("; ")
        val out = runShell(combined)
            ?: return Result.failure(IllegalStateException("Failed to bind Shizuku UserService."))
        return Result.success("Privileged permissions & Doze whitelist applied.\n$out")
    }

    suspend fun runShell(command: String): String? = withService { service ->
        service.runShellCommand(command)
    }

    private suspend fun <T> withService(block: (IShizukuUserService) -> T): T? =
        withContext(Dispatchers.IO) {
            val svc = getOrBindService() ?: return@withContext null
            runCatching { block(svc) }.getOrElse {
                // Retry once if OOS 16 / ColorOS 17 terminated the idle UserService
                userService = null
                val rebound = getOrBindService() ?: return@getOrElse null
                runCatching { block(rebound) }.getOrNull()
            }
        }

    private suspend fun getOrBindService(): IShizukuUserService? = bindMutex.withLock {
        val current = userService
        if (current != null && current.asBinder().pingBinder()) {
            return@withLock current
        }
        if (refreshStatus() != ShizukuStatus.READY) {
            return@withLock null
        }
        val deferred = CompletableDeferred<IShizukuUserService?>()
        pendingBindDeferred = deferred
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure {
            pendingBindDeferred = null
            return@withLock null
        }
        val bound = withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }
        pendingBindDeferred = null
        bound
    }

    private fun computeStatus(): ShizukuStatus {
        // A running service counts even if a Shizuku fork uses another package name.
        if (!Shizuku.pingBinder()) {
            return if (isShizukuInstalled()) ShizukuStatus.NOT_RUNNING else ShizukuStatus.NOT_INSTALLED
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        return if (granted) ShizukuStatus.READY else ShizukuStatus.PERMISSION_REQUIRED
    }

    private fun isShizukuInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    }.getOrDefault(false)
}
