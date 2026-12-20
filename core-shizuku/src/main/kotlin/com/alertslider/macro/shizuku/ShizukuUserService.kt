package com.alertslider.macro.shizuku

import android.annotation.SuppressLint
import android.graphics.Rect
import android.os.Bundle
import android.os.IBinder
import androidx.annotation.Keep
import com.alertslider.macro.model.AppShortcutInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Privileged UserService hosted by Shizuku (ADB shell UID 2000).
 * Exempt from app Background Activity Launch (BAL) restrictions on Android 15/16/17.
 */
@Keep
class ShizukuUserService : IShizukuUserService.Stub() {

    private val json = Json { encodeDefaults = true }

    override fun runShellCommand(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText()
            }
            val exitCode = process.waitFor()
            "EXIT=$exitCode\n$output"
        } catch (t: Throwable) {
            "EXIT=-1\n${t.message.orEmpty()}"
        }
    }

    @SuppressLint("PrivateApi")
    override fun launchShortcut(packageName: String, shortcutId: String, userId: Int): Boolean {
        // Returns false when the binder call fails; the caller then tries the manifest intent.
        return runCatching {
            val smClass = Class.forName("android.os.ServiceManager")
            val getService = smClass.getMethod("getService", String::class.java)
            val binder = getService.invoke(null, "launcherapps") as? IBinder ?: return@runCatching false

            val stubClass = Class.forName("android.content.pm.ILauncherApps\$Stub")
            val asInterface = stubClass.getMethod("asInterface", IBinder::class.java)
            val launcherApps = asInterface.invoke(null, binder) ?: return@runCatching false

            val methods = launcherApps.javaClass.methods.filter { it.name == "startShortcut" }
            // Android 11+: startShortcut(callingPkg, pkg, featureId, id, sourceBounds, options, userId)
            methods.firstOrNull { it.parameterCount == 7 }?.let { method ->
                return@runCatching method.invoke(
                    launcherApps,
                    "com.android.shell",
                    packageName,
                    null as String?,
                    shortcutId,
                    null as Rect?,
                    null as Bundle?,
                    userId,
                ) as? Boolean ?: true
            }
            // Android 10 and older: startShortcut(callingPkg, pkg, id, sourceBounds, options, userId)
            val legacy = methods.firstOrNull { it.parameterCount == 6 } ?: return@runCatching false
            legacy.invoke(
                launcherApps,
                "com.android.shell",
                packageName,
                shortcutId,
                null as Rect?,
                null as Bundle?,
                userId,
            ) as? Boolean ?: true
        }.getOrDefault(false)
    }

    override fun launchComponent(componentOrPackage: String): Boolean {
        val safeArg = shellQuote(componentOrPackage)
        val cmd = if (componentOrPackage.contains("/")) {
            "am start --user 0 -n $safeArg"
        } else {
            "monkey -p $safeArg -c android.intent.category.LAUNCHER 1"
        }
        val result = runShellCommand(cmd)
        return result.startsWith("EXIT=0")
    }

    override fun launchDeepLink(uri: String): Boolean {
        val safeUri = shellQuote(uri)
        val result = runShellCommand("am start --user 0 -a android.intent.action.VIEW -d $safeUri")
        return result.startsWith("EXIT=0")
    }

    override fun queryShortcutsJson(targetPackage: String): String {
        val safePkg = shellQuote(targetPackage)
        // Manifest (1) + dynamic (2) + pinned (4) + cached (8) shortcuts of one package.
        val direct = ShortcutDumpParser.parse(
            dumpOutput = runShellCommand("cmd shortcut get-shortcuts --user 0 --flags 15 $safePkg"),
            filterPackage = targetPackage,
            defaultPackage = targetPackage,
        )
        val fromDump = ShortcutDumpParser.parse(runShellCommand("dumpsys shortcut"), targetPackage)
        val merged = (direct + fromDump).distinctBy { it.shortcutId }
        return json.encodeToString(merged.map { SerializableShortcut.from(it) })
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\"'\"'") + "'"
}

@Serializable
internal data class SerializableShortcut(
    val packageName: String,
    val shortcutId: String,
    val shortLabel: String,
    val longLabel: String = "",
) {
    fun toModel(): AppShortcutInfo = AppShortcutInfo(
        packageName = packageName,
        shortcutId = shortcutId,
        shortLabel = shortLabel,
        longLabel = longLabel,
    )

    companion object {
        fun from(info: AppShortcutInfo) = SerializableShortcut(
            packageName = info.packageName,
            shortcutId = info.shortcutId,
            shortLabel = info.shortLabel,
            longLabel = info.longLabel,
        )
    }
}
