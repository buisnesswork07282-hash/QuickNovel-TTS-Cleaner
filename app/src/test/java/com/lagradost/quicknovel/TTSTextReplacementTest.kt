package com.lagradost.quicknovel

import org.junit.Assert.assertEquals
import org.junit.Test

class TTSTextReplacementTest {
    @Test
    fun appliesLiteralReplacementsInConfiguredOrder() {
        val actual = TTSTextReplacement.apply(
            input = "I can't say “hello”.",
            rules = "can't => cannot\n“ => \"\n” => \""
        )
        assertEquals("I cannot say \"hello\".", actual)
    }

    @Test
    fun caseInsensitiveMatchingIsTheDefault() {
        val actual = TTSTextReplacement.apply(
            input = "HELLO Hello hello",
            rules = "hello => hi"
        )
        assertEquals("hi hi hi", actual)
    }

    @Test
    fun caseSensitiveMatchingCanBeEnabled() {
        val actual = TTSTextReplacement.apply(
            input = "HELLO Hello hello",
            rules = "hello => hi",
            caseSensitive = true
        )
        assertEquals("HELLO Hello hi", actual)
    }

    @Test
    fun laterRulesCanProcessEarlierReplacementOutput() {
        val actual = TTSTextReplacement.apply(
            input = "A",
            rules = "A => B\nB => C"
        )
        assertEquals("C", actual)
    }

    @Test
    fun disabledReplacementLeavesInputUntouched() {
        val source = "I can't say that."
        val actual = TTSTextReplacement.applyIfEnabled(
            source,
            TTSTextReplacement.Settings(
                enabled = false,
                caseSensitive = false,
                rules = "can't => cannot"
            )
        )
        assertEquals(source, actual)
    }

    @Test
    fun replacementRunsBeforeUnwantedTextFilterAndKeepsOriginalStringIntact() {
        val source = "=I can't read this= and then continue."
        val actual = TTSTextReplacement.applyForSpeech(
            source,
            TTSTextReplacement.Settings(
                enabled = true,
                caseSensitive = false,
                rules = "can't => cannot"
            ),
            TTSTextFilter.Settings(
                enabled = true,
                removeAnywhere = "=",
                pairedMarkers = ""
            )
        )
        assertEquals("I cannot read this and then continue.", actual)
        assertEquals("=I can't read this= and then continue.", source)
    }
}
