package com.alertslider.macro.engine

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.alertslider.macro.model.AppShortcutInfo
import com.alertslider.macro.model.DiagnosticStatus
import com.alertslider.macro.model.DiagnosticsProvider
import com.alertslider.macro.model.InstalledAppInfo
import com.alertslider.macro.shizuku.ShizukuBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AndroidDiagnosticsProvider(
    private val context: Context,
    private val shizukuBridge: ShizukuBridge,
) : DiagnosticsProvider {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _diagnostics = MutableStateFlow(readStatus())
    override val diagnostics: StateFlow<DiagnosticStatus> = _diagnostics.asStateFlow()

    init {
        scope.launch {
            shizukuBridge.status.collectLatest {
                _diagnostics.value = readStatus()
            }
        }
        scope.launch {
            EngineRuntime.liveState.collectLatest {
                _diagnostics.value = readStatus()
            }
        }
    }

    override suspend fun refreshDiagnostics() {
        shizukuBridge.refreshStatus()
        _diagnostics.value = readStatus()
    }

    override suspend fun requestShizukuPermission() {
        shizukuBridge.requestPermission()
        refreshDiagnostics()
    }

    override suspend fun autoGrantPrivilegedPermissions(): Result<String> {
        val result = shizukuBridge.autoGrantPrivilegedPermissions()
        refreshDiagnostics()
        return result
    }

    override suspend fun fetchInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private val manifestShortcutReader = ManifestShortcutReader(context)

    /**
     * Manifest shortcuts (read directly, no Shizuku needed) plus the dynamic / pinned ones the
     * system shortcut service knows about (via Shizuku).
     */
    override suspend fun fetchAppShortcuts(packageName: String): List<AppShortcutInfo> {
        val fromManifest = withContext(Dispatchers.IO) {
            manifestShortcutReader.read(packageName).map { it.info }
        }
        val fromService = shizukuBridge.queryShortcuts(packageName)
        return mergeShortcuts(fromManifest, fromService)
    }

    private fun readStatus(): DiagnosticStatus {
        val nm = context.getSystemService(NotificationManager::class.java)
        val pm = context.getSystemService(PowerManager::class.java)

        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        return DiagnosticStatus(
            shizukuStatus = shizukuBridge.status.value,
            isServiceRunning = EngineRuntime.liveState.value.isServiceRunning,
            hasMicPermission = hasMic,
            hasNotificationPermission = hasNotif,
            hasDndPolicyAccess = nm?.isNotificationPolicyAccessGranted == true,
            hasSystemAlertWindow = Settings.canDrawOverlays(context),
            hasWriteSettings = Settings.System.canWrite(context),
            isBatteryOptimizationDisabled = pm?.isIgnoringBatteryOptimizations(context.packageName) == true,
            androidSdkInt = Build.VERSION.SDK_INT,
        )
    }
}
