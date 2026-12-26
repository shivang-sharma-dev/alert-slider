package com.alertslider.macro.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.delay
import kotlin.math.hypot

/**
 * Measures the slider's magnet with the phone's compass sensor. The readings are kept for a few
 * seconds, so the level from before a movement is still there once the slider reports it.
 */
class SliderMagnetSensor(context: Context) : SensorEventListener {
    companion object {
        private const val TAG = "SliderMagnetSensor"

        /** The levels in [SliderPositionEstimator] only fit phones that have been measured. */
        private val MEASURED_MODELS = setOf("CPH2661", "CPH2663")

        private const val SAMPLE_PERIOD_US = 10_000

        /** The sensor hub may collect readings this long, which lets the processor rest. */
        private const val BATCH_US = 1_000_000

        private const val POLL_MS = 30L
        private const val READ_TIMEOUT_MS = 1_000L
    }

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val compass = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val readings = MagnetReadings()
    private var thread: HandlerThread? = null

    val isSupported: Boolean = Build.MODEL in MEASURED_MODELS && compass != null && gyroscope != null

    fun start() {
        if (thread != null) return
        val started = HandlerThread("SliderMagnetSensor").apply { start() }
        thread = started
        val handler = Handler(started.looper)
        listOf(compass, gyroscope).forEach {
            sensorManager?.registerListener(this, it, SAMPLE_PERIOD_US, BATCH_US, handler)
        }
    }

    fun stop() {
        val stopping = thread ?: return
        sensorManager?.unregisterListener(this)
        stopping.quitSafely()
        thread = null
        readings.clear()
    }

    /** Null if the sensors didn't deliver in time. */
    suspend fun measureShift(firstSignalNanos: Long, lastSignalNanos: Long): MagnetShift? {
        val deadline = SystemClock.elapsedRealtime() + READ_TIMEOUT_MS
        while (!readings.coverMovementEndingAt(lastSignalNanos)) {
            if (SystemClock.elapsedRealtime() > deadline) {
                Log.w(TAG, "The sensors didn't deliver in time")
                return null
            }
            sensorManager?.flush(this)
            delay(POLL_MS)
        }
        return readings.shift(firstSignalNanos, lastSignalNanos).also { Log.i(TAG, "Measured $it") }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> readings.addCompass(event.timestamp, event.values[1])
            // Turning around the y axis doesn't change the reading along it.
            Sensor.TYPE_GYROSCOPE -> readings.addTurn(event.timestamp, event.values[0], event.values[2])
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/** The last few seconds of sensor readings. Times are in nanoseconds. */
class MagnetReadings {
    companion object {
        private const val MS = 1_000_000L

        // The reading starts to change about 40 ms before the signal and settles 40 ms after it.
        private const val WINDOW_NEAR = 80 * MS
        private const val WINDOW_FAR = 280 * MS
        private const val WINDOW_CENTRE = (WINDOW_NEAR + WINDOW_FAR) / 2
        private const val MIN_READINGS = 5
        private const val KEEP = 10_000 * MS
    }

    private class Compass(val time: Long, val microTesla: Float)
    private class Turn(val time: Long, val x: Float, val z: Float)

    private val compass = ArrayDeque<Compass>()
    private val turns = ArrayDeque<Turn>()

    @Synchronized
    fun addCompass(time: Long, microTesla: Float) {
        compass.addLast(Compass(time, microTesla))
        while (compass.first().time < time - KEEP) compass.removeFirst()
    }

    @Synchronized
    fun addTurn(time: Long, x: Float, z: Float) {
        turns.addLast(Turn(time, x, z))
        while (turns.first().time < time - KEEP) turns.removeFirst()
    }

    @Synchronized
    fun clear() {
        compass.clear()
        turns.clear()
    }

    @Synchronized
    fun coverMovementEndingAt(lastSignal: Long): Boolean {
        val needed = lastSignal + WINDOW_FAR
        return (compass.lastOrNull()?.time ?: 0) >= needed && (turns.lastOrNull()?.time ?: 0) >= needed
    }

    @Synchronized
    fun shift(firstSignal: Long, lastSignal: Long): MagnetShift? {
        val before = level(firstSignal - WINDOW_FAR, firstSignal - WINDOW_NEAR) ?: return null
        val after = level(lastSignal + WINDOW_NEAR, lastSignal + WINDOW_FAR) ?: return null
        return MagnetShift(after - before, turn(firstSignal - WINDOW_CENTRE, lastSignal + WINDOW_CENTRE))
    }

    /** The median, so a single odd reading doesn't matter. */
    private fun level(from: Long, to: Long): Float? =
        compass.filter { it.time in from..to }
            .map { it.microTesla }
            .takeIf { it.size >= MIN_READINGS }
            ?.sorted()
            ?.let { it[it.size / 2] }

    private fun turn(from: Long, to: Long): Float {
        var x = 0f
        var z = 0f
        turns.filter { it.time in from..to }.zipWithNext { a, b ->
            val seconds = (b.time - a.time) / 1e9f
            x += b.x * seconds
            z += b.z * seconds
        }
        return hypot(x, z)
    }
}
