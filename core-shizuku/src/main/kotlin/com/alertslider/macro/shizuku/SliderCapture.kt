package com.alertslider.macro.shizuku

import android.annotation.SuppressLint
import android.os.IBinder
import android.os.Process
import android.os.RemoteException
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import java.io.File
import java.io.FileDescriptor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Takes sole use of the Alert Slider's input device, so the system never sees it move. Runs in the
 * Shizuku process, because apps can't open input devices.
 *
 * Linux gives the slider back as soon as the device is closed, including when this process dies.
 */
internal class SliderCapture {

    companion object {
        const val HELD = 0
        const val NO_SLIDER = 1
        const val POSITION_UNREADABLE = 2
        const val REFUSED = 3

        fun describe(result: Int): String = when (result) {
            NO_SLIDER -> "Couldn't find the Alert Slider"
            POSITION_UNREADABLE -> "Couldn't read the slider position"
            else -> "The system refused access to the slider"
        }

        private const val TAG = "SliderCapture"
        private const val POSITION_FILE = "/proc/tristatekey/tri_state"

        /** `EVIOCGRAB` from linux/input.h. */
        private const val EVIOCGRAB = 0x40044590
        private const val GETEVENT_TIMEOUT_SECONDS = 5L
        private const val STOP_TIMEOUT_MS = 1_000L
    }

    private class Session(
        val callback: ISliderCaptureCallback,
        val device: FileDescriptor,
        val stopReader: FileDescriptor,
        val stopWriter: FileDescriptor,
    ) {
        lateinit var deathRecipient: IBinder.DeathRecipient
        lateinit var reader: Thread
    }

    private var session: Session? = null

    @Synchronized
    fun start(callback: ISliderCaptureCallback): Int {
        session?.let(::end)

        val path = SliderInputDevice.findPath(listInputDevices()) ?: return NO_SLIDER
        // Without the position, holding the slider would stop the macros too.
        val position = readPosition() ?: return POSITION_UNREADABLE
        val device = hold(path) ?: return REFUSED

        val (stopReader, stopWriter) = Os.pipe()
        val started = Session(callback, device, stopReader, stopWriter)
        started.deathRecipient = IBinder.DeathRecipient { stop(callback) }
        try {
            callback.asBinder().linkToDeath(started.deathRecipient, 0)
            callback.onPosition(position)
        } catch (e: RemoteException) {
            Log.w(TAG, "MacroAlerts closed before the slider was held", e)
            listOf(device, stopReader, stopWriter).forEach(::closeQuietly)
            return REFUSED
        }
        session = started
        started.reader = thread(name = "SliderCapture") { readSlides(started) }
        Log.i(TAG, "Holding $path at position $position")
        return HELD
    }

    @Synchronized
    fun stop(callback: ISliderCaptureCallback) {
        session?.takeIf { it.callback.asBinder() == callback.asBinder() }?.let(::end)
    }

    /** The reader closes the device itself: closing it here would not free it during a read. */
    private fun end(ending: Session) {
        session = null
        runCatching { ending.callback.asBinder().unlinkToDeath(ending.deathRecipient, 0) }
        closeQuietly(ending.stopWriter)
        ending.reader.join(STOP_TIMEOUT_MS)
    }

    private fun readSlides(session: Session) {
        val eventSize = if (Process.is64Bit()) 24 else 16
        val buffer = ByteArray(eventSize * 64)
        val device = StructPollfd().apply {
            fd = session.device
            events = OsConstants.POLLIN.toShort()
        }
        val stop = StructPollfd().apply {
            fd = session.stopReader
            events = OsConstants.POLLIN.toShort()
        }
        try {
            while (true) {
                try {
                    Os.poll(arrayOf(device, stop), -1)
                } catch (e: ErrnoException) {
                    if (e.errno == OsConstants.EINTR) continue
                    throw e
                }
                if (stop.revents.toInt() != 0) return
                val length = Os.read(session.device, buffer, 0, buffer.size)
                if (SliderInputDevice.containsSlide(buffer, length, eventSize)) {
                    readPosition()?.let(session.callback::onPosition)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Lost the slider", e)
            runCatching { session.callback.onLost() }
        } finally {
            closeQuietly(session.device)
            closeQuietly(session.stopReader)
            Log.i(TAG, "Released the slider")
        }
    }

    private fun listInputDevices(): String = runCatching {
        val process = ProcessBuilder("getevent", "-p").redirectErrorStream(true).start()
        val watchdog = thread {
            if (!process.waitFor(GETEVENT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) process.destroyForcibly()
        }
        process.inputStream.bufferedReader().use { it.readText() }.also { watchdog.join() }
    }.onFailure { Log.w(TAG, "Couldn't list input devices", it) }.getOrDefault("")

    private fun readPosition(): Int? = runCatching {
        File(POSITION_FILE).readText().trim().toInt()
    }.onFailure { Log.w(TAG, "Couldn't read $POSITION_FILE", it) }.getOrNull()?.takeIf { it in 1..3 }

    private fun hold(path: String): FileDescriptor? {
        var device: FileDescriptor? = null
        return try {
            device = Os.open(path, OsConstants.O_RDONLY or OsConstants.O_CLOEXEC, 0)
            grab(device)
            device
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't hold $path", e)
            device?.let(::closeQuietly)
            null
        }
    }

    /**
     * `Os.ioctlInt` passes a pointer to an int. EVIOCGRAB only checks that its argument isn't zero,
     * so this always holds the device, and closing the device is the way to let go.
     */
    @SuppressLint("DiscouragedPrivateApi", "BlockedPrivateApi", "SoonBlockedPrivateApi")
    private fun grab(device: FileDescriptor) {
        Os::class.java
            .getMethod("ioctlInt", FileDescriptor::class.java, Int::class.javaPrimitiveType)
            .invoke(null, device, EVIOCGRAB)
    }

    private fun closeQuietly(fd: FileDescriptor) {
        runCatching { Os.close(fd) }
    }
}
