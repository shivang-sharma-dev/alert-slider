package com.alertslider.macro.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Shared runtime state bus & component registry accessed by [AlertSliderService] and [AndroidEngineController].
 */
object EngineRuntime {
    private val _liveState = MutableStateFlow(EngineLiveState())
    val liveState: StateFlow<EngineLiveState> = _liveState.asStateFlow()

    @Volatile
    var dependenciesProvider: (() -> EngineServiceDependencies)? = null

    internal fun updateState(transform: (EngineLiveState) -> EngineLiveState) {
        _liveState.update(transform)
    }
}

interface EngineServiceDependencies {
    val configFlow: kotlinx.coroutines.flow.Flow<SliderConfiguration>
    val recordingController: AudioRecordingController
    val actionDispatcher: ActionDispatcher
    val launchActivityIntent: Intent
}

/**
 * Persistent ForegroundService listening to Alert Slider changes and unlock events.
 * Prefers OxygenOS / ColorOS `Settings.Global.alert_slider_mode` ContentObserver (immune to
 * ringer restore loops) and falls back to deduplicated `RINGER_MODE_CHANGED` broadcasts.
 */
class AlertSliderService : Service() {

    companion object {
        const val ACTION_START = "com.alertslider.macro.action.START_SERVICE"
        const val ACTION_STOP = "com.alertslider.macro.action.STOP_SERVICE"
        const val ACTION_STOP_RECORDING = "com.alertslider.macro.action.STOP_RECORDING"
        const val ACTION_TEST_SLOT = "com.alertslider.macro.action.TEST_SLOT"
        const val EXTRA_POSITION = "extra_position"

        private const val GLOBAL_ALERT_SLIDER_MODE = "alert_slider_mode"
        private const val CHANNEL_STATUS_ID = "alert_slider_listener"
        private const val CHANNEL_RECORDING_ID = "alert_slider_recording"
        private const val NOTIFICATION_ID = 4001
    }

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        EngineRuntime.updateState {
            it.copy(lastError = "Action error: ${throwable.message ?: throwable.javaClass.simpleName}")
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var ringerRestorer: RingerModeRestorer
    private var latestConfig: SliderConfiguration = SliderConfiguration()
    private var receiverRegistered = false
    private var hardwareObserverRegistered = false
    private var usingHardwareSliderSetting = false
    private var recordingTimerJob: Job? = null
    private var ringerRestoreEnsureJob: Job? = null

    private val hardwareSliderObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            val pos = readHardwareSliderPosition() ?: return
            val transition = ringerRestorer.onHardwareSliderModeChanged(
                hardwarePosition = pos,
                serviceEnabled = latestConfig.serviceEnabled,
                stockBehaviorEnabled = latestConfig.stockSliderBehaviorEnabled,
            )
            processTransition(transition)
        }
    }

    private val sliderAndUnlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AudioManager.RINGER_MODE_CHANGED_ACTION,
                "android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION" -> {
                    if (isInitialStickyBroadcast) return
                    val mode = intent.getIntExtra(
                        AudioManager.EXTRA_RINGER_MODE,
                        audioManager.ringerMode,
                    )
                    if (usingHardwareSliderSetting) {
                        // Slider position comes from alert_slider_mode; ringer broadcasts only
                        // tell us which mode the user wants kept while stock behaviour is off.
                        ringerRestorer.onExternalRingerModeChanged(mode)
                        return
                    }
                    val transition = ringerRestorer.onRingerModeChanged(
                        newRingerMode = mode,
                        serviceEnabled = latestConfig.serviceEnabled,
                        stockBehaviorEnabled = latestConfig.stockSliderBehaviorEnabled,
                    )
                    processTransition(transition)
                }

                Intent.ACTION_USER_PRESENT -> {
                    serviceScope.launch {
                        val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return@launch
                        val outcome = deps.actionDispatcher.flushPendingLaunchOnUnlock()
                        if (outcome != null) {
                            applyOutcome(outcome)
                        }
                    }
                }

                ACTION_STOP_RECORDING -> {
                    stopActiveRecording()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AudioManager::class.java)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannels()

        ringerRestorer = RingerModeRestorer(
            gateway = object : RingerModeGateway {
                override fun getCurrentRingerMode(): Int = audioManager.ringerMode
                override fun setRingerMode(mode: Int): Boolean = applyRingerMode(mode)
            },
        )

        val initialHwPos = readHardwareSliderPosition()
        usingHardwareSliderSetting = initialHwPos != null
        ringerRestorer.syncInitialPosition(initialHwPos)

        EngineRuntime.updateState {
            it.copy(
                currentPosition = ringerRestorer.currentPosition(),
                isServiceRunning = true,
            )
        }

        registerReceivers()
        observeConfigurationAndRecording()
        startForegroundWithType(includeMic = false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopActiveRecording()
                EngineRuntime.updateState { it.copy(isServiceRunning = false) }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_STOP_RECORDING -> {
                stopActiveRecording()
            }

            ACTION_TEST_SLOT -> {
                val posName = intent.getStringExtra(EXTRA_POSITION)
                val pos = posName?.let { runCatching { SliderPosition.valueOf(it) }.getOrNull() }
                if (pos != null) {
                    serviceScope.launch {
                        val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return@launch
                        val outcome = deps.actionDispatcher.executeSlotAction(latestConfig.slotFor(pos))
                        applyOutcome(outcome)
                    }
                }
            }

            else -> {
                startForegroundWithType(
                    includeMic = isCurrentlyRecording(),
                )
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        recordingTimerJob?.cancel()
        ringerRestoreEnsureJob?.cancel()
        if (hardwareObserverRegistered) {
            runCatching { contentResolver.unregisterContentObserver(hardwareSliderObserver) }
            hardwareObserverRegistered = false
        }
        if (receiverRegistered) {
            runCatching { unregisterReceiver(sliderAndUnlockReceiver) }
            receiverRegistered = false
        }
        EngineRuntime.dependenciesProvider?.invoke()?.recordingController?.stopRecording()
        EngineRuntime.updateState {
            it.copy(
                isServiceRunning = false,
                recordingState = RecordingState.Idle,
            )
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    fun promoteForMicrophone() {
        startForegroundWithType(includeMic = true)
    }

    fun demoteFromMicrophone() {
        startForegroundWithType(includeMic = false)
    }

    private fun processTransition(transition: SliderTransitionResult) {
        when (transition) {
            SliderTransitionResult.Ignored -> return

            is SliderTransitionResult.PositionSyncOnly -> {
                EngineRuntime.updateState { it.copy(currentPosition = transition.position) }
                updateNotification()
            }

            is SliderTransitionResult.Triggered -> {
                EngineRuntime.updateState {
                    it.copy(currentPosition = transition.newPosition)
                }
                updateNotification()

                // OxygenOS 16 may apply its own ringer update slightly after writing alert_slider_mode;
                // verify shortly afterwards so the ringer restore reliably sticks.
                transition.targetRestoredRingerMode?.let { targetMode ->
                    ringerRestoreEnsureJob?.cancel()
                    ringerRestoreEnsureJob = serviceScope.launch {
                        delay(90L)
                        if (audioManager.ringerMode != targetMode) {
                            applyRingerMode(targetMode)
                        }
                    }
                }

                serviceScope.launch {
                    val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return@launch
                    val outcome = deps.actionDispatcher.handlePositionTransition(
                        newPosition = transition.newPosition,
                        previousPosition = transition.previousPosition,
                        configuration = latestConfig,
                    )
                    applyOutcome(outcome)
                }
            }
        }
    }

    private fun applyRingerMode(mode: Int): Boolean {
        if (!notificationManager.isNotificationPolicyAccessGranted &&
            mode == AudioManager.RINGER_MODE_SILENT
        ) {
            return false
        }
        return runCatching {
            audioManager.ringerMode = mode
            true
        }.getOrDefault(false)
    }

    private fun readHardwareSliderPosition(): SliderPosition? {
        val raw = runCatching {
            Settings.Global.getInt(contentResolver, GLOBAL_ALERT_SLIDER_MODE, -1)
        }.getOrDefault(-1)
        return RingerModeRestorer.mapHardwareSettingToPosition(raw)
    }

    private fun stopActiveRecording() {
        val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return
        if (deps.recordingController.stopRecording()) {
            demoteFromMicrophone()
            EngineRuntime.updateState {
                it.copy(lastTriggeredSummary = "Voice recording saved")
            }
        }
    }

    private fun applyOutcome(outcome: DispatchOutcome) {
        EngineRuntime.updateState { current ->
            current.copy(
                lastTriggeredSummary = outcome.summary ?: current.lastTriggeredSummary,
                lastError = outcome.error,
                pendingUnlockLaunchLabel = outcome.pendingUnlockLabel,
            )
        }
        if (!isCurrentlyRecording()) {
            demoteFromMicrophone()
        }
    }

    private fun observeConfigurationAndRecording() {
        val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return
        serviceScope.launch {
            deps.configFlow.collectLatest { cfg ->
                latestConfig = cfg
                updateNotification()
            }
        }
        serviceScope.launch {
            deps.recordingController.recordingState.collectLatest { recState ->
                EngineRuntime.updateState { it.copy(recordingState = recState) }
                if (recState is RecordingState.Recording) {
                    promoteForMicrophone()
                    startRecordingTicker()
                } else {
                    recordingTimerJob?.cancel()
                    demoteFromMicrophone()
                }
            }
        }
    }

    private fun startRecordingTicker() {
        recordingTimerJob?.cancel()
        recordingTimerJob = serviceScope.launch {
            while (isActive) {
                updateNotification()
                delay(1_000L)
            }
        }
    }

    private fun isCurrentlyRecording(): Boolean =
        EngineRuntime.liveState.value.recordingState is RecordingState.Recording

    private fun registerReceivers() {
        if (!hardwareObserverRegistered && usingHardwareSliderSetting) {
            Settings.Global.getUriFor(GLOBAL_ALERT_SLIDER_MODE)?.let { uri ->
                contentResolver.registerContentObserver(uri, false, hardwareSliderObserver)
                hardwareObserverRegistered = true
            }
        }

        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION")
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(ACTION_STOP_RECORDING)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(sliderAndUnlockReceiver, filter, RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(sliderAndUnlockReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun startForegroundWithType(includeMic: Boolean) {
        val notification = buildNotification()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (includeMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        }.onFailure { err ->
            EngineRuntime.updateState {
                it.copy(lastError = "Foreground service error: ${err.message}")
            }
        }
    }

    private fun updateNotification() {
        notificationManager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val deps = EngineRuntime.dependenciesProvider?.invoke()
        val openAppIntent = deps?.launchActivityIntent ?: packageManager.getLaunchIntentForPackage(packageName)
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val recState = EngineRuntime.liveState.value.recordingState
        if (recState is RecordingState.Recording) {
            val elapsedSec = ((System.currentTimeMillis() - recState.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
            val mins = elapsedSec / 60L
            val secs = elapsedSec % 60L
            val timerText = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

            val stopRecIntent = Intent(this, AlertSliderService::class.java).apply {
                action = ACTION_STOP_RECORDING
            }
            val stopPendingIntent = PendingIntent.getService(
                this,
                1,
                stopRecIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            return NotificationCompat.Builder(this, CHANNEL_RECORDING_ID)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Recording Voice Note ($timerText)")
                .setContentText("Saving to ${recState.fileName}")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(contentPendingIntent)
                .addAction(
                    android.R.drawable.ic_media_pause,
                    "Stop & Save",
                    stopPendingIntent,
                )
                .build()
        }

        val currentPos = EngineRuntime.liveState.value.currentPosition
        val activeLabel = if (latestConfig.serviceEnabled) {
            "Active • Slider at ${currentPos.displayName}"
        } else {
            "Paused • Enable in app"
        }

        return NotificationCompat.Builder(this, CHANNEL_STATUS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("MacroAlerts")
            .setContentText(activeLabel)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    private fun createNotificationChannels() {
        val statusChannel = NotificationChannel(
            CHANNEL_STATUS_ID,
            "Alert Slider Listener",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps the hardware Alert Slider listener active on OxygenOS / ColorOS"
            setShowBadge(false)
        }

        val recordingChannel = NotificationChannel(
            CHANNEL_RECORDING_ID,
            "Voice Recording",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Shows elapsed recording time and quick Stop button"
        }

        notificationManager.createNotificationChannel(statusChannel)
        notificationManager.createNotificationChannel(recordingChannel)
    }
}
