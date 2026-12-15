package com.lagradost.quicknovel

/**
 * Ordered, literal text replacements used only for TTS output.
 *
 * Rules are entered one per line as FIND => REPLACEMENT. Rules are applied in their
 * configured order. Matching is case-insensitive by default; the setting can make it
 * case-sensitive. The source chapter text and TTS source offsets are never modified.
 */
object TTSTextReplacement {
    data class Settings(
        val enabled: Boolean,
        val caseSensitive: Boolean,
        val rules: String
    )

    private data class Rule(val find: String, val replacement: String)

    fun applyIfEnabled(input: String, settings: Settings): String {
        if (!settings.enabled) return input
        return apply(input, settings.rules, settings.caseSensitive)
    }

    fun apply(input: String, rules: String, caseSensitive: Boolean = false): String {
        var output = input
        parseRules(rules).forEach { rule ->
            output = output.replace(
                oldValue = rule.find,
                newValue = rule.replacement,
                ignoreCase = !caseSensitive
            )
        }
        return output
    }

    /** Replacements run before the unwanted-text filter. */
    fun applyForSpeech(
        input: String,
        replacementSettings: Settings,
        filterSettings: TTSTextFilter.Settings
    ): String {
        val replaced = applyIfEnabled(input, replacementSettings)
        return TTSTextFilter.applyIfEnabled(replaced, filterSettings)
    }

    private fun parseRules(raw: String): List<Rule> =
        raw.lineSequence().mapNotNull { line ->
            val separator = line.indexOf("=>")
            if (separator < 0) return@mapNotNull null

            val find = line.substring(0, separator).trim()
            val replacement = line.substring(separator + 2).trim()
            if (find.isEmpty()) null else Rule(find, replacement)
        }.toList()
}
