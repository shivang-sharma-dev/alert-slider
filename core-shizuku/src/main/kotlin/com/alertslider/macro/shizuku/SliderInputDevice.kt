package com.alertslider.macro.shizuku

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Finds the Alert Slider in `getevent -p` output and reads its events. */
internal object SliderInputDevice {
    /** Every slide is one press of F3. The driver keeps the position itself in a separate file. */
    const val SLIDER_KEY = 61
    private const val EV_KEY = 1
    private const val TYPE_CODE_VALUE_BYTES = 8

    private val deviceLine = Regex("""^add device \d+: (/dev/input/\S+)""")
    private val nameLine = Regex("""^\s*name:\s+"(.*)"""")
    private val eventTypeLine = Regex("""^\s+([A-Z]+)\s*\(([0-9a-f]{4})\):(.*)$""")
    private val sliderName = Regex("""tri[-_]state[-_]key""")

    /**
     * The device node of the slider, or null. A device that also carries other keys is skipped,
     * because holding it would block those keys too.
     */
    fun findPath(geteventOutput: String): String? {
        var path: String? = null
        var name = ""
        var inKeys = false
        val keys = mutableSetOf<Int>()
        var otherEvents = false

        fun match(): String? =
            path?.takeIf { sliderName.containsMatchIn(name) && keys == setOf(SLIDER_KEY) && !otherEvents }

        for (line in geteventOutput.lineSequence()) {
            val device = deviceLine.find(line)
            if (device != null) {
                match()?.let { return it }
                path = device.groupValues[1]
                name = ""
                inKeys = false
                keys.clear()
                otherEvents = false
                continue
            }
            nameLine.find(line)?.let { name = it.groupValues[1] }
            val eventType = eventTypeLine.find(line)
            when {
                eventType != null -> {
                    inKeys = eventType.groupValues[2].toInt(16) == EV_KEY
                    if (inKeys) keys += parseCodes(eventType.groupValues[3]) else otherEvents = true
                }
                line.contains("input props") -> inKeys = false
                inKeys -> keys += parseCodes(line)
            }
        }
        return match()
    }

    /** True if [buffer] holds a slide. Each event ends in a type, a code and a value. */
    fun containsSlide(buffer: ByteArray, length: Int, eventSize: Int): Boolean {
        val events = ByteBuffer.wrap(buffer, 0, length).order(ByteOrder.nativeOrder())
        return (0..length - eventSize step eventSize).any { start ->
            val fields = start + eventSize - TYPE_CODE_VALUE_BYTES
            events.getShort(fields).toInt() == EV_KEY &&
                events.getShort(fields + 2).toInt() == SLIDER_KEY &&
                events.getInt(fields + 4) != 0
        }
    }

    // A trailing * marks a key that is held down right now.
    private fun parseCodes(text: String): List<Int> =
        text.trim().split(Regex("""\s+""")).mapNotNull { it.trimEnd('*').toIntOrNull(16) }
}
