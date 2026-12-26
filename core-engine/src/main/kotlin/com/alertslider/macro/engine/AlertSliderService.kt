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
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.alertslider.macro.model.EngineLiveState
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.SliderAction
import com.alertslider.macro.model.ShizukuStatus
import com.alertslider.macro.model.SliderConfiguration
import com.alertslider.macro.model.SliderHoldState
import com.alertslider.macro.model.SliderPosition
import com.alertslider.macro.shizuku.ShizukuBridge
import com.alertslider.macro.shizuku.SliderCaptureException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    val shizukuBridge: ShizukuBridge
    val launchActivityIntent: Intent
}

/**
 * Persistent ForegroundService listening to Alert Slider changes and unlock events.
 *
 * With Shizuku, [SliderHold] takes the slider away from the system, so sliding only runs macros.
 * Until that works, the system still changes the ringer and this service follows along:
 * Prefers OxygenOS / ColorOS `Settings.Global.alert_slider_mode` ContentObserver, which only the
 * slider changes, and falls back to `RINGER_MODE_CHANGED` broadcasts.
 */
class AlertSliderService : Service() {

    companion object {
        const val ACTION_START = "com.alertslider.macro.action.START_SERVICE"
        const val ACTION_STOP = "com.alertslider.macro.action.STOP_SERVICE"
        const val ACTION_STOP_RECORDING = "com.alertslider.macro.action.STOP_RECORDING"

        private const val GLOBAL_ALERT_SLIDER_MODE = "alert_slider_mode"
        private const val CHANNEL_STATUS_ID = "alert_slider_listener"
        private const val CHANNEL_RECORDING_ID = "alert_slider_recording"
        private const val NOTIFICATION_ID = 4001

        /** Safety limit only: the lock is released as soon as the wait ends. */
        private const val SETTLE_WAKE_LOCK_TIMEOUT_MS = 5_000L

        private const val RINGER_SYNC_TIMEOUT_MS = 4_000L
    }

    private val exceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        EngineRuntime.updateState {
            it.copy(lastError = "Action error: ${throwable.message ?: throwable.javaClass.simpleName}")
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var positionTracker: SliderPositionTracker
    private val settleGate = SettleGate(serviceScope, ::keepAwakeWhile)
    private var latestConfig: SliderConfiguration = SliderConfiguration()
    private var receiverRegistered = false
    private var hardwareObserverRegistered = false
    private var usingHardwareSliderSetting = false
    private var recordingTimerJob: Job? = null
    private var sliderHoldJob: Job? = null

    private lateinit var magnetSensor: SliderMagnetSensor
    private lateinit var heldPositionStore: HeldPositionStore
    private var heldMovements: HeldSliderMovements? = null

    /** Where a held slider is. The system doesn't know, so it has to catch up afterwards. */
    private var positionUnknownToSystem: SliderPosition? = null

    private val hardwareSliderObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (isSliderHeld()) return
            heldPositionStore.clear()
            val pos = readHardwareSliderPosition() ?: return
            positionUnknownToSystem = null
            processTransition(positionTracker.onPosition(pos, latestConfig.serviceEnabled))
        }
    }

    private val sliderAndUnlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                AudioManager.RINGER_MODE_CHANGED_ACTION,
                "android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION" -> {
                    if (isInitialStickyBroadcast || usingHardwareSliderSetting || isSliderHeld()) return
                    val mode = intent.getIntExtra(
                        AudioManager.EXTRA_RINGER_MODE,
                        audioManager.ringerMode,
                    )
                    val pos = SliderPositionTracker.mapRingerModeToPosition(mode) ?: return
                    positionUnknownToSystem = null
                    processTransition(positionTracker.onPosition(pos, latestConfig.serviceEnabled))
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
        magnetSensor = SliderMagnetSensor(this)
        heldPositionStore = HeldPositionStore(this)
        createNotificationChannels()

        val initialHwPos = readHardwareSliderPosition()
        usingHardwareSliderSetting = initialHwPos != null
        positionTracker = SliderPositionTracker(
            initialHwPos ?: SliderPositionTracker.mapRingerModeToPosition(audioManager.ringerMode),
        )

        EngineRuntime.updateState {
            it.copy(
                currentPosition = positionTracker.currentPosition(),
                isServiceRunning = true,
            )
        }

        registerReceivers()
        observeConfigurationAndRecording()
        holdSliderWhileMacrosAreOn()
        startForegroundWithType(includeMic = false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopActiveRecording()
                serviceScope.launch {
                    returnSliderToSystem()
                    // False if the user has already turned macros back on.
                    if (stopSelfResult(startId)) stopForeground(STOP_FOREGROUND_REMOVE)
                }
                return START_NOT_STICKY
            }

            ACTION_STOP_RECORDING -> {
                stopActiveRecording()
            }

            else -> {
                startForegroundWithType(
                    includeMic = isCurrentlyRecording(),
                )
                if (sliderHoldJob?.isActive != true) holdSliderWhileMacrosAreOn()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopFollowingHeldSlider()
        recordingTimerJob?.cancel()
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
                sliderHold = SliderHoldState.RELEASED,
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
                settleGate.cancel()
                EngineRuntime.updateState { it.copy(currentPosition = transition.position) }
                updateNotification()
            }

            is SliderTransitionResult.Triggered -> {
                EngineRuntime.updateState {
                    it.copy(currentPosition = transition.newPosition)
                }
                updateNotification()

                val dispatcher = EngineRuntime.dependenciesProvider?.invoke()?.actionDispatcher ?: return
                applyOutcome(dispatcher.onLeftPosition(transition.newPosition))
                settleGate.onArrived(transition.newPosition) {
                    // Read again after the wait: the user may have edited the slot or turned it off.
                    val config = latestConfig
                    val slot = config.slotFor(transition.newPosition)
                    if (config.serviceEnabled && slot.action !is SliderAction.None) {
                        applyOutcome(dispatcher.executeSlotAction(slot, config.wakeScreenForLaunch))
                    }
                }
            }
        }
    }

    private suspend fun keepAwakeWhile(wait: suspend () -> Unit) {
        val wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MacroAlerts:SettleWait")
        wakeLock.acquire(SETTLE_WAKE_LOCK_TIMEOUT_MS)
        try {
            wait()
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
        }
    }

    private fun isSliderHeld(): Boolean =
        EngineRuntime.liveState.value.sliderHold == SliderHoldState.HELD

    private fun holdSliderWhileMacrosAreOn() {
        val deps = EngineRuntime.dependenciesProvider?.invoke() ?: return
        val hold = SliderHold(
            attempt = {
                // Without a way to follow the slider, holding it would stop the macros too.
                if (usingHardwareSliderSetting && magnetSensor.isSupported) {
                    deps.shizukuBridge.holdSlider()
                } else {
                    flow { throw SliderCaptureException("Can't follow the slider on this phone", isSupported = false) }
                }
            },
            onState = ::onHoldStateChanged,
            onMoved = { time -> heldMovements?.onSignal(time) },
        )
        sliderHoldJob = serviceScope.launch {
            hold.run(
                combine(deps.configFlow, deps.shizukuBridge.status) { config, shizuku ->
                    config.serviceEnabled && shizuku == ShizukuStatus.READY
                },
            )
        }
    }

    private fun onHoldStateChanged(state: SliderHoldState) {
        if (state == SliderHoldState.HELD) followHeldSlider() else stopFollowingHeldSlider()
        EngineRuntime.updateState { it.copy(sliderHold = state) }
    }

    private fun followHeldSlider() {
        stopFollowingHeldSlider()
        val systemPosition = readHardwareSliderPosition()
        val start = heldPositionStore.load(systemPosition) ?: systemPosition ?: positionTracker.currentPosition()
        if (start != systemPosition) positionUnknownToSystem = start
        // This isn't a slide, so it must not run a macro.
        processTransition(positionTracker.onPosition(start, serviceEnabled = false))

        magnetSensor.start()
        heldMovements = HeldSliderMovements(
            scope = serviceScope,
            estimator = SliderPositionEstimator(start),
            measure = magnetSensor::measureShift,
            keepAwake = ::keepAwakeWhile,
            onMoved = { position -> onHeldSliderMoved(position, systemPosition) },
        )
    }

    private fun stopFollowingHeldSlider() {
        heldMovements?.stop()
        heldMovements = null
        magnetSensor.stop()
    }

    /** [position] is null when the reading was unclear. Then nothing runs, not even a guess. */
    private fun onHeldSliderMoved(position: SliderPosition?, systemPosition: SliderPosition?) {
        if (position == null) {
            positionTracker.onPositionUnknown()
            settleGate.cancel()
            EngineRuntime.dependenciesProvider?.invoke()?.actionDispatcher?.let {
                applyOutcome(it.onLeftPosition(null))
            }
            return
        }
        positionUnknownToSystem = position
        heldPositionStore.save(position, systemPosition)
        processTransition(positionTracker.onPosition(position, latestConfig.serviceEnabled))
    }

    /** Lets go of the slider and sets the ringer to match where it was left. */
    private suspend fun returnSliderToSystem() {
        sliderHoldJob?.cancelAndJoin()
        val position = positionUnknownToSystem ?: return
        positionUnknownToSystem = null
        val bridge = EngineRuntime.dependenciesProvider?.invoke()?.shizukuBridge ?: return
        val (shellMode, ringerMode) = when (position) {
            SliderPosition.TOP -> "SILENT" to AudioManager.RINGER_MODE_SILENT
            SliderPosition.MIDDLE -> "VIBRATE" to AudioManager.RINGER_MODE_VIBRATE
            SliderPosition.BOTTOM -> "NORMAL" to AudioManager.RINGER_MODE_NORMAL
        }
        val wasSet = withTimeoutOrNull(RINGER_SYNC_TIMEOUT_MS) { bridge.setRingerMode(shellMode) } == true
        // Throws without Do Not Disturb access. The next slide sets the ringer anyway.
        if (!wasSet) runCatching { audioManager.ringerMode = ringerMode }
    }

    private fun readHardwareSliderPosition(): SliderPosition? {
        val raw = runCatching {
            Settings.Global.getInt(contentResolver, GLOBAL_ALERT_SLIDER_MODE, -1)
        }.getOrDefault(-1)
        return SliderPositionTracker.mapHardwareSettingToPosition(raw)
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
