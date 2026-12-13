package com.lagradost.quicknovel

/**
 * Cleans only the string submitted to Android TextToSpeech. It never changes chapter text
 * or the TTS line offsets used by the reader's highlighting/scrolling code.
 *
 * removeAnywhere: one literal string per line; every occurrence is removed.
 * pairedMarkers: one OPEN => CLOSE pair per line; the opening marker, enclosed text,
 * and closing marker are removed. Unclosed opening markers are left untouched.
 */
object TTSTextFilter {
    private const val PAIR_SEPARATOR = "=>"

    /** Immutable settings snapshot passed from the reader to the speech session. */
    data class Settings(
        val enabled: Boolean,
        val removeAnywhere: String,
        val pairedMarkers: String
    )

    /** Apply the reader's current settings to speech text only. */
    fun applyIfEnabled(input: String, settings: Settings): String {
        if (!settings.enabled) return input
        return apply(input, settings.removeAnywhere, settings.pairedMarkers)
    }

    fun apply(
        input: String,
        removeAnywhere: String,
        pairedMarkers: String
    ): String {
        var output = input

        parsePairs(pairedMarkers).forEach { (opening, closing) ->
            output = removeBetween(output, opening, closing)
        }

        parseLiteralRules(removeAnywhere).forEach { unwanted ->
            output = output.replace(unwanted, "", ignoreCase = true)
        }

        return output
    }

    private fun parseLiteralRules(raw: String): List<String> =
        raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()

    private fun parsePairs(raw: String): List<Pair<String, String>> =
        raw.lineSequence().mapNotNull { line ->
            val separatorIndex = line.indexOf(PAIR_SEPARATOR)
            if (separatorIndex < 0) return@mapNotNull null
            val opening = line.substring(0, separatorIndex).trim()
            val closing = line.substring(separatorIndex + PAIR_SEPARATOR.length).trim()
            if (opening.isEmpty() || closing.isEmpty()) null else opening to closing
        }.distinct().toList()

    private fun removeBetween(input: String, opening: String, closing: String): String {
        if (input.isEmpty()) return input

        val result = StringBuilder(input.length)
        var cursor = 0
        while (cursor < input.length) {
            val openingIndex = input.indexOf(opening, cursor, ignoreCase = true)
            if (openingIndex < 0) {
                result.append(input, cursor, input.length)
                break
            }

            val closingIndex = input.indexOf(
                closing,
                openingIndex + opening.length,
                ignoreCase = true
            )
            if (closingIndex < 0) {
                // Do not discard text if a closing marker is missing.
                result.append(input, cursor, input.length)
                break
            }

            result.append(input, cursor, openingIndex)
            cursor = closingIndex + closing.length
        }
        return result.toString()
    }
}
