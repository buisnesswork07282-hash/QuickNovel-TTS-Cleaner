package com.lagradost.quicknovel

import org.junit.Assert.assertEquals
import org.junit.Test

class TTSTextFilterTest {
    @Test
    fun removesLiteralPatternsEverywhereAndIgnoresCase() {
        val actual = TTSTextFilter.apply(
            "SPAM: remove Spam and spam!",
            "spam",
            ""
        )
        assertEquals(": remove  and !", actual)
    }

    @Test
    fun removesContentIncludingPairedMarkers() {
        val actual = TTSTextFilter.apply(
            "Before =do not read this= After [[skip this too]] End",
            "",
            "= => =\n[[ => ]]"
        )
        assertEquals("Before  After  End", actual)
    }

    @Test
    fun removesRepeatedPairedSections() {
        val actual = TTSTextFilter.apply(
            "A <noise>one</noise> B <noise>two</noise> C",
            "",
            "<noise> => </noise>"
        )
        assertEquals("A  B  C", actual)
    }

    @Test
    fun leavesTextUntouchedWhenPairHasNoClosingMarker() {
        val actual = TTSTextFilter.apply(
            "Keep this [[unfinished text",
            "",
            "[[ => ]]"
        )
        assertEquals("Keep this [[unfinished text", actual)
    }

    @Test
    fun supportsLiteralSymbolsInAnywhereMode() {
        val actual = TTSTextFilter.apply(
            "=Hello!= #world# (\$text\$)",
            "=\n!\n#",
            ""
        )
        assertEquals("Hello world (\$text\$)", actual)
    }
}
