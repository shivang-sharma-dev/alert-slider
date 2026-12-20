package com.alertslider.macro.shizuku

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutDumpParserTest {

    @Test
    fun `parses enabled shortcuts for target package`() {
        val sampleDump = """
            Package: com.example.notes userId=0
              ShortcutInfo {id=new_note, flags=260, packageName=com.example.notes, activity=ComponentInfo{com.example.notes/.Main}, shortLabel=New Note, longLabel=Create a new note, isEnabled=true}
              ShortcutInfo {id=disabled_one, flags=260, packageName=com.example.notes, shortLabel=Old, isEnabled=false}
            Package: com.other.app userId=0
              ShortcutInfo {id=other_sc, packageName=com.other.app, shortLabel=Other, isEnabled=true}
        """.trimIndent()

        val parsed = ShortcutDumpParser.parse(sampleDump, filterPackage = "com.example.notes")
        assertEquals(1, parsed.size)
        assertEquals("new_note", parsed.first().shortcutId)
        assertEquals("New Note", parsed.first().shortLabel)
    }

    @Test
    fun `parses android 12+ multi line blocks with hex flags and resource labels`() {
        val sampleDump = """
            User: 0
              Package: com.google.android.apps.nbu.paisa.user  UID: 10234
                Shortcuts:
                  ShortcutInfo {id=scan_qr
                    flags=0x420 [Man Ena Ic]
                    packageName=com.google.android.apps.nbu.paisa.user
                    activity=ComponentInfo{com.google.android.apps.nbu.paisa.user/com.example.Main}
                    shortLabel=Scan any QR code, resId=2131952000[string/scan_qr]
                    longLabel=null, resId=0[null]
                    disabledMessage=null, resId=0[null]
                    disabledReason=0
                    intents=[Intent { act=android.intent.action.VIEW (has extras) }/]
                  }
                  ShortcutInfo {id=tap_to_pay
                    flags=0x420 [Man Ena Ic]
                    packageName=com.google.android.apps.nbu.paisa.user
                    shortLabel=null, resId=2131952001[string/tap]
                    disabledReason=0
                  }
                  ShortcutInfo {id=old_one
                    flags=0x4040 [Dis Man]
                    packageName=com.google.android.apps.nbu.paisa.user
                    shortLabel=Old, resId=0[null]
                    disabledReason=1
                  }
        """.trimIndent()

        val parsed = ShortcutDumpParser.parse(sampleDump, filterPackage = "com.google.android.apps.nbu.paisa.user")
        assertEquals(listOf("scan_qr", "tap_to_pay"), parsed.map { it.shortcutId })
        assertEquals("Scan any QR code", parsed[0].shortLabel)
        assertEquals("Tap to pay", parsed[1].shortLabel)
    }

    @Test
    fun `get-shortcuts output without package header uses default package`() {
        val output = """
            ShortcutInfo {id=voice_mode, flags=0x1 [Dyn], packageName=com.openai.chatgpt, shortLabel=Voice, longLabel=Start voice mode}
        """.trimIndent()
        val parsed = ShortcutDumpParser.parse(output, filterPackage = "com.openai.chatgpt", defaultPackage = "com.openai.chatgpt")
        assertEquals(1, parsed.size)
        assertEquals("Voice", parsed.first().shortLabel)
        assertEquals("Start voice mode", parsed.first().longLabel)
    }

    @Test
    fun `labels from ids are readable`() {
        assertEquals("Scan qr code", ShortcutDumpParser.labelFromId("scanQrCode"))
        assertEquals("New chat", ShortcutDumpParser.labelFromId("com.app.new_chat"))
    }

    @Test
    fun `parses real OxygenOS 16 get-shortcuts output for GPay`() {
        val pkg = "com.google.android.apps.nbu.paisa.user"
        val parsed = ShortcutDumpParser.parse(fixture("oxygenos16_gpay_get_shortcuts.txt"), pkg, pkg)
        assertEquals(listOf("PAY_TO_PHONE", "RECHARGE", "QR_SCANNER", "BANK_TRANSFER"), parsed.map { it.shortcutId })
        assertEquals("Scan any QR code", parsed[2].shortLabel)
    }

    @Test
    fun `parses real OxygenOS 16 get-shortcuts output for ChatGPT`() {
        val pkg = "com.openai.chatgpt"
        val parsed = ShortcutDumpParser.parse(fixture("oxygenos16_chatgpt_get_shortcuts.txt"), pkg, pkg)
        assertEquals(listOf("Camera", "codex", "Voice", "images"), parsed.map { it.shortcutId })
        assertEquals("Voice", parsed[2].shortLabel)
    }

    @Test
    fun `disabled shortcuts in android 12+ format are skipped`() {
        val output = """
            ShortcutInfo {id=gone, flags=0x1040 [DisMan]
              packageName=com.x
              shortLabel=Gone, resId=0[null]
              disabledReason=[Version lower]
            }
        """.trimIndent()
        assertEquals(0, ShortcutDumpParser.parse(output, "com.x", "com.x").size)
    }

    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResource("shortcut-dumps/$name")!!.readText()
}
