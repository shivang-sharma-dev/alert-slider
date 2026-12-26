package com.alertslider.macro.engine

import android.content.Context
import android.provider.Settings
import com.alertslider.macro.model.SliderPosition

/**
 * Remembers where a held slider was left. The system's own value is out of date from then on, until
 * the next slide it sees or a restart of the phone.
 */
class HeldPositionStore(private val context: Context) {
    private companion object {
        const val POSITION = "position"
        const val SYSTEM_POSITION = "system_position"
        const val BOOT_COUNT = "boot_count"
    }

    private val prefs = context.getSharedPreferences("held_slider", Context.MODE_PRIVATE)

    fun save(position: SliderPosition, systemPosition: SliderPosition?) {
        prefs.edit()
            .putString(POSITION, position.name)
            .putString(SYSTEM_POSITION, systemPosition?.name)
            .putInt(BOOT_COUNT, bootCount())
            .apply()
    }

    /** Null if the system has seen the slider move since. */
    fun load(systemPosition: SliderPosition?): SliderPosition? {
        val isCurrent = prefs.getInt(BOOT_COUNT, -1) == bootCount() &&
            prefs.getString(SYSTEM_POSITION, null) == systemPosition?.name
        if (!isCurrent) return null
        val saved = prefs.getString(POSITION, null)
        return SliderPosition.entries.firstOrNull { it.name == saved }
    }

    fun clear() = prefs.edit().clear().apply()

    private fun bootCount(): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
}
