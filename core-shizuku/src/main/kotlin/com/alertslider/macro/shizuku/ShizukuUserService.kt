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
    private val sliderCapture = SliderCapture()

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
        val binderSuccess = runCatching {
            val smClass = Class.forName("android.os.ServiceManager")
            val getService = smClass.getMethod("getService", String::class.java)
            val binder = getService.invoke(null, "launcherapps") as? IBinder ?: return@runCatching false

            val stubClass = Class.forName("android.content.pm.ILauncherApps\$Stub")
            val asInterface = stubClass.getMethod("asInterface", IBinder::class.java)
            val launcherApps = asInterface.invoke(null, binder) ?: return@runCatching false

            val startShortcutMethod = launcherApps.javaClass.methods.firstOrNull {
                it.name == "startShortcut" && it.parameterCount == 6
            } ?: return@runCatching false

            startShortcutMethod.invoke(
                launcherApps,
                "com.android.shell",
                packageName,
                shortcutId,
                null as Rect?,
                null as Bundle?,
                userId,
            ) as? Boolean ?: true
        }.getOrDefault(false)

        if (binderSuccess) return true

        // Fallback: start main launcher activity via am start if direct shortcut binder signature differs
        return launchComponent(packageName)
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

    override fun queryShortcutsJson(targetPackage: String): String {
        val rawDump = runShellCommand("dumpsys shortcut")
        val parsed = ShortcutDumpParser.parse(rawDump, targetPackage)
        return json.encodeToString(parsed.map { SerializableShortcut.from(it) })
    }

    override fun startSliderCapture(callback: ISliderCaptureCallback): Int = sliderCapture.start(callback)

    override fun stopSliderCapture(callback: ISliderCaptureCallback) = sliderCapture.stop(callback)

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
