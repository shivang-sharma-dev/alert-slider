package com.alertslider.macro.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Persists and streams Alert Slider slot configuration.
 */
interface SliderConfigRepository {
    val configFlow: Flow<SliderConfiguration>

    /** False until the first-launch guide has been finished once. */
    val onboardingCompletedFlow: Flow<Boolean>
    suspend fun updateSlot(slot: SlotConfig)
    suspend fun setServiceEnabled(enabled: Boolean)
    suspend fun setWakeScreenForLaunch(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}

/**
 * Reads and manages saved voice recordings from MediaStore.
 */
interface RecordingsRepository {
    val recordingsFlow: Flow<List<AudioRecordingItem>>
    suspend fun refresh()
    suspend fun deleteRecording(id: Long): Boolean
}

/**
 * Controls the background slider monitoring service and active actions.
 */
interface EngineController {
    val liveState: StateFlow<EngineLiveState>
    fun startService()
    fun stopService()
    fun stopActiveRecording()
    fun clearError()
}

/**
 * Provides runtime permissions, Shizuku status, and app/shortcut discovery.
 */
interface DiagnosticsProvider {
    val diagnostics: StateFlow<DiagnosticStatus>
    suspend fun refreshDiagnostics()
    suspend fun requestShizukuPermission()
    suspend fun autoGrantPrivilegedPermissions(): Result<String>
    suspend fun fetchInstalledApps(): List<InstalledAppInfo>
    suspend fun fetchAppShortcuts(packageName: String): List<AppShortcutInfo>
}
