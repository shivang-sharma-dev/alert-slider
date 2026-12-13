package com.alertslider.macro.shizuku

import com.alertslider.macro.model.AppShortcutInfo

/**
 * Parses `dumpsys shortcut` output across Android 14/15/16/17 formats into [AppShortcutInfo] items.
 */
internal object ShortcutDumpParser {

    private val packageHeaderRegex = Regex("""^\s*Package:\s*([a-zA-Z0-9_.]+)""")
    private val shortcutStartRegex = Regex("""ShortcutInfo\s*\{""")
    private val idRegex = Regex("""id=([^,\s}]+)""")
    private val shortLabelRegex = Regex("""shortLabel=([^,}]+)""")
    private val longLabelRegex = Regex("""longLabel=([^,}]+)""")

    fun parse(dumpOutput: String, filterPackage: String = ""): List<AppShortcutInfo> {
        val results = linkedMapOf<String, AppShortcutInfo>()
        var currentPackage = ""

        val lines = dumpOutput.lineSequence().iterator()
        while (lines.hasNext()) {
            val line = lines.next()

            val pkgMatch = packageHeaderRegex.find(line)
            if (pkgMatch != null) {
                currentPackage = pkgMatch.groupValues[1]
                continue
            }

            if (currentPackage.isBlank()) continue
            if (filterPackage.isNotBlank() && currentPackage != filterPackage) continue

            if (shortcutStartRegex.containsMatchIn(line)) {
                val block = StringBuilder(line)
                var openBraces = line.count { it == '{' } - line.count { it == '}' }
                while (openBraces > 0 && lines.hasNext()) {
                    val nextLine = lines.next()
                    block.append(' ').append(nextLine)
                    openBraces += nextLine.count { it == '{' } - nextLine.count { it == '}' }
                }

                val text = block.toString()
                val isDisabled = text.contains("isEnabled=false") || text.contains("disabledReason=") && !text.contains("disabledReason=0")
                val id = idRegex.find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val shortLabel = shortLabelRegex.find(text)?.groupValues?.getOrNull(1)?.trim()?.trim('"').orEmpty()
                val longLabel = longLabelRegex.find(text)?.groupValues?.getOrNull(1)?.trim()?.trim('"').orEmpty()

                if (!isDisabled && id.isNotBlank() && (shortLabel.isNotBlank() || longLabel.isNotBlank())) {
                    val label = shortLabel.ifBlank { longLabel }
                    val key = "$currentPackage/$id"
                    results[key] = AppShortcutInfo(
                        packageName = currentPackage,
                        shortcutId = id,
                        shortLabel = label,
                        longLabel = longLabel,
                    )
                }
            }
        }
        return results.values.toList()
    }
}
