package com.alertslider.macro.shizuku

import com.alertslider.macro.model.AppShortcutInfo

/**
 * Parses `dumpsys shortcut` (and `cmd shortcut get-shortcuts`) output across Android 12–17
 * formats into [AppShortcutInfo] items.
 *
 * Android 12+ prints each `ShortcutInfo {` block either on one line or one field per line,
 * hex `flags=0x… [Dyn Man Pin …]`, and labels that may be `null` (resource-only titles) or
 * `***` (redacted). Shortcuts with no usable label are kept and labelled from their id
 * rather than dropped.
 */
internal object ShortcutDumpParser {

    private val packageHeaderRegex = Regex("""^\s*Package:\s*([a-zA-Z0-9_.]+)""")
    private val shortcutStartRegex = Regex("""ShortcutInfo\s*\{""")
    private val idRegex = Regex("""(?:^|[\s{,])id=([^,\s}]+)""")
    private val packageFieldRegex = Regex("""packageName=([a-zA-Z0-9_.]+)""")
    private val shortLabelRegex = Regex("""shortLabel=(.*?)(?=,\s*[a-zA-Z]+=|\s*}|\n|$)""")
    private val longLabelRegex = Regex("""longLabel=(.*?)(?=,\s*[a-zA-Z]+=|\s*}|\n|$)""")
    private val flagsTagsRegex = Regex("""flags=0x[0-9a-fA-F]+\s*\[([^\]]*)]""")
    private val disabledReasonRegex = Regex("""disabledReason=(\d+|\[[^\]]*])""")

    /**
     * @param filterPackage only keep shortcuts of this package (blank keeps all).
     * @param defaultPackage package to assume when the output has no `Package:` headers.
     */
    fun parse(
        dumpOutput: String,
        filterPackage: String = "",
        defaultPackage: String = "",
    ): List<AppShortcutInfo> {
        val results = linkedMapOf<String, AppShortcutInfo>()
        var currentPackage = defaultPackage

        val lines = dumpOutput.lineSequence().iterator()
        while (lines.hasNext()) {
            val line = lines.next()

            val pkgMatch = packageHeaderRegex.find(line)
            if (pkgMatch != null) {
                currentPackage = pkgMatch.groupValues[1]
                continue
            }

            if (!shortcutStartRegex.containsMatchIn(line)) continue

            val block = StringBuilder(line)
            var openBraces = line.count { it == '{' } - line.count { it == '}' }
            while (openBraces > 0 && lines.hasNext()) {
                val nextLine = lines.next()
                block.append('\n').append(nextLine.trim())
                openBraces += nextLine.count { it == '{' } - nextLine.count { it == '}' }
            }
            val text = block.toString()

            val pkg = packageFieldRegex.find(text)?.groupValues?.get(1) ?: currentPackage
            if (pkg.isBlank()) continue
            if (filterPackage.isNotBlank() && pkg != filterPackage) continue
            if (isDisabled(text)) continue

            val id = idRegex.find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (id.isBlank()) continue

            val shortLabel = cleanLabel(shortLabelRegex.find(text)?.groupValues?.getOrNull(1))
            val longLabel = cleanLabel(longLabelRegex.find(text)?.groupValues?.getOrNull(1))
            val label = shortLabel.ifBlank { longLabel }.ifBlank { labelFromId(id) }

            results["$pkg/$id"] = AppShortcutInfo(
                packageName = pkg,
                shortcutId = id,
                shortLabel = label,
                longLabel = longLabel,
            )
        }
        return results.values.toList()
    }

    private fun isDisabled(text: String): Boolean {
        if (text.contains("isEnabled=false")) return true
        // Android 12+: `disabledReason=[Not disabled]` / `[By app]`; older: `disabledReason=0`.
        val reason = disabledReasonRegex.find(text)?.groupValues?.get(1)
        if (reason != null && reason != "0" && reason != "[Not disabled]") return true
        // Flag tags are concatenated, e.g. `[DynIc-rStr]`; a disabled shortcut carries `Dis`.
        val tags = flagsTagsRegex.find(text)?.groupValues?.get(1).orEmpty()
        return tags.contains("Dis")
    }

    private fun cleanLabel(raw: String?): String {
        val value = raw?.trim()?.trim('"')?.trim().orEmpty()
        return if (value == "null" || value == "***") "" else value
    }

    /** `scan_qr_code` / `ScanQrCode` -> `Scan qr code`. */
    internal fun labelFromId(id: String): String {
        val words = id.substringAfterLast('.')
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .lowercase()
        return words.replaceFirstChar { it.uppercase() }.ifBlank { id }
    }
}
