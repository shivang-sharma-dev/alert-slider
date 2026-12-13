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
}
