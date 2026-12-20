package com.alertslider.macro.engine

import com.alertslider.macro.model.AppShortcutInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutLaunchHelpersTest {

    @Test
    fun `am start command quotes every value and expands relative classes`() {
        val spec = ManifestIntentSpec(
            action = "android.intent.action.VIEW",
            targetPackage = "com.pay.app",
            targetClass = ".ScanActivity",
            data = "upi://scan?x=1&y='2'",
            extras = listOf("source" to "shortcut"),
        )
        assertEquals(
            "am start --user 0 --activity-clear-task -a 'android.intent.action.VIEW'" +
                " -d 'upi://scan?x=1&y='\"'\"'2'\"'\"''" +
                " -n 'com.pay.app/com.pay.app.ScanActivity' --es 'source' 'shortcut'",
            spec.toAmStartCommand(),
        )
    }

    @Test
    fun `am start output is checked for failures`() {
        assertTrue(isAmStartSuccess("EXIT=0\nStarting: Intent { act=android.intent.action.VIEW }"))
        assertFalse(isAmStartSuccess("EXIT=0\nError: Activity class {a/b} does not exist."))
        assertFalse(isAmStartSuccess("EXIT=255\nException occurred while executing 'start'"))
        assertFalse(isAmStartSuccess("EXIT=0\njava.lang.SecurityException: Permission Denial: starting Intent"))
        assertFalse(isAmStartSuccess(null))
    }

    @Test
    fun `merge keeps manifest order and adds service-only shortcuts`() {
        val manifest = listOf(
            AppShortcutInfo("p", "scan", "Scan QR"),
            AppShortcutInfo("p", "pay", "pay"),
        )
        val service = listOf(
            AppShortcutInfo("p", "pay", "Tap & Pay"),
            AppShortcutInfo("p", "dyn_contact", "Pay Mom"),
        )
        val merged = mergeShortcuts(manifest, service)
        assertEquals(listOf("scan", "pay", "dyn_contact"), merged.map { it.shortcutId })
        assertEquals("Tap & Pay", merged[1].shortLabel)
    }
}
