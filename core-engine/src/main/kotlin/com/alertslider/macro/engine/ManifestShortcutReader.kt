package com.alertslider.macro.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.net.Uri
import com.alertslider.macro.model.AppShortcutInfo
import org.xmlpull.v1.XmlPullParser

/** One `<intent>` of a manifest shortcut, kept as plain data so it can be turned into `am start`. */
data class ManifestIntentSpec(
    val action: String?,
    val targetPackage: String?,
    val targetClass: String?,
    val data: String?,
    val extras: List<Pair<String, String>> = emptyList(),
) {
    fun toIntent(): Intent = Intent(action ?: Intent.ACTION_VIEW).apply {
        if (!targetPackage.isNullOrBlank() && !targetClass.isNullOrBlank()) {
            setClassName(targetPackage, targetClass)
        } else if (!targetPackage.isNullOrBlank()) {
            setPackage(targetPackage)
        }
        this@ManifestIntentSpec.data?.let { setData(Uri.parse(it)) }
        this@ManifestIntentSpec.extras.forEach { (key, value) -> putExtra(key, value) }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    /** `am start` arguments that recreate this intent from the Shizuku shell. */
    fun toAmStartCommand(): String = buildString {
        append("am start --user 0 --activity-clear-task")
        append(" -a ").append(shellQuote(action ?: Intent.ACTION_VIEW))
        data?.let { append(" -d ").append(shellQuote(it)) }
        if (!targetPackage.isNullOrBlank() && !targetClass.isNullOrBlank()) {
            val cls = if (targetClass.startsWith(".")) targetPackage + targetClass else targetClass
            append(" -n ").append(shellQuote("$targetPackage/$cls"))
        } else if (!targetPackage.isNullOrBlank()) {
            append(" -p ").append(shellQuote(targetPackage))
        }
        extras.forEach { (key, value) ->
            append(" --es ").append(shellQuote(key)).append(' ').append(shellQuote(value))
        }
    }

    companion object {
        fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"
    }
}

data class ManifestShortcut(
    val info: AppShortcutInfo,
    val intents: List<ManifestIntentSpec>,
)

/**
 * Reads the static shortcuts an app declares in its manifest (`android.app.shortcuts` XML),
 * the same list a launcher shows on long-press. Needs no Shizuku and no shortcut-host access,
 * so it works even when `dumpsys shortcut` hides or has not loaded a package's shortcuts.
 */
class ManifestShortcutReader(private val context: Context) {

    fun read(packageName: String): List<ManifestShortcut> = runCatching {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(packageName)
        val activities = pm.queryIntentActivities(launcherIntent, PackageManager.GET_META_DATA)
        activities.flatMap { resolveInfo ->
            val activityInfo = resolveInfo.activityInfo ?: return@flatMap emptyList()
            val xmlRes = activityInfo.metaData?.getInt(SHORTCUTS_META_DATA, 0) ?: 0
            if (xmlRes == 0) return@flatMap emptyList()
            val res = pm.getResourcesForApplication(activityInfo.applicationInfo)
            res.getXml(xmlRes).use { parser -> parse(parser, res, packageName) }
        }.distinctBy { it.info.shortcutId }
    }.getOrDefault(emptyList())

    fun find(packageName: String, shortcutId: String): ManifestShortcut? =
        read(packageName).firstOrNull { it.info.shortcutId == shortcutId }

    private fun parse(parser: XmlResourceParser, res: Resources, packageName: String): List<ManifestShortcut> {
        val result = mutableListOf<ManifestShortcut>()
        var current: PendingShortcut? = null
        var currentIntent: PendingIntent? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "shortcut" -> current = PendingShortcut(
                        id = parser.resolve(res, "shortcutId"),
                        enabled = parser.getAttributeBooleanValue(ANDROID_NS, "enabled", true),
                        shortLabel = parser.resolve(res, "shortcutShortLabel"),
                        longLabel = parser.resolve(res, "shortcutLongLabel"),
                    )
                    "intent" -> if (current != null) {
                        currentIntent = PendingIntent(
                            action = parser.resolve(res, "action"),
                            targetPackage = parser.resolve(res, "targetPackage"),
                            targetClass = parser.resolve(res, "targetClass"),
                            data = parser.resolve(res, "data"),
                        )
                    }
                    "extra" -> {
                        val key = parser.resolve(res, "name")
                        val value = parser.resolve(res, "value")
                        if (key != null && value != null) currentIntent?.extras?.add(key to value)
                    }
                }

                XmlPullParser.END_TAG -> when (parser.name) {
                    "intent" -> {
                        currentIntent?.let { pending ->
                            current?.intents?.add(
                                ManifestIntentSpec(
                                    action = pending.action,
                                    targetPackage = pending.targetPackage,
                                    targetClass = pending.targetClass,
                                    data = pending.data,
                                    extras = pending.extras.toList(),
                                ),
                            )
                        }
                        currentIntent = null
                    }
                    "shortcut" -> {
                        current?.toShortcut(packageName)?.let(result::add)
                        current = null
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun XmlResourceParser.resolve(res: Resources, attr: String): String? {
        val resId = getAttributeResourceValue(ANDROID_NS, attr, 0)
        val value = if (resId != 0) {
            runCatching { res.getString(resId) }.getOrNull()
        } else {
            getAttributeValue(ANDROID_NS, attr)
        }
        return value?.takeIf { it.isNotBlank() }
    }

    private class PendingShortcut(
        val id: String?,
        val enabled: Boolean,
        val shortLabel: String?,
        val longLabel: String?,
        val intents: MutableList<ManifestIntentSpec> = mutableListOf(),
    ) {
        fun toShortcut(packageName: String): ManifestShortcut? {
            if (!enabled || id.isNullOrBlank() || intents.isEmpty()) return null
            return ManifestShortcut(
                info = AppShortcutInfo(
                    packageName = packageName,
                    shortcutId = id,
                    shortLabel = shortLabel ?: longLabel ?: id,
                    longLabel = longLabel.orEmpty(),
                ),
                intents = intents.toList(),
            )
        }
    }

    private class PendingIntent(
        val action: String?,
        val targetPackage: String?,
        val targetClass: String?,
        val data: String?,
        val extras: MutableList<Pair<String, String>> = mutableListOf(),
    )

    private companion object {
        const val SHORTCUTS_META_DATA = "android.app.shortcuts"
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
