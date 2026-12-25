package org.commonmark.node

import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TextTest {
    private val parser = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()

    @Test
    fun subTextKeepsTheSourceSpans() {
        // The literal is `a & * b`
        val text = parser.parse("a &amp; \\* b").firstChild!!.firstChild as Text
        assertSubText(text, 0, 7, "a & * b", 0, 12)
        assertSubText(text, 0, 2, "a ", 0, 2)
        assertSubText(text, 2, 3, "&", 2, 5)
        assertSubText(text, 3, 7, " * b", 7, 5)
        assertSubText(text, 6, 7, "b", 11, 1)
        assertSubText(text.subText(1, 7), 1, 4, "& *", 2, 8)
        assertEquals(emptyList(), text.subText(3, 3).sourceSpans)
        for ((begin, end) in listOf(3 to 8, -1 to 2, 3 to 2)) {
            assertFailsWith<IndexOutOfBoundsException> { text.subText(begin, end) }
        }
    }

    @Test
    fun subTextOfAPartOfAnEntityHasTheSourceSpanOfTheEntity() {
        // The literal is a surrogate pair
        val text = parser.parse("&#x1F600;").firstChild!!.firstChild as Text
        assertSubText(text, 0, 1, "\uD83D", 0, 9)
    }

    @Test
    fun subTextOfAChangedLiteralHasTheSourceSpansOfTheWholeText() {
        val text = parser.parse("a &amp; b").firstChild!!.firstChild as Text
        text.literal = "c & d"
        assertSubText(text, 4, 5, "d", 0, 9)
    }

    @Test
    fun subTextWithoutSourceSpans() {
        assertEquals(emptyList(), Text("ab").subText(0, 1).sourceSpans)
    }

    private fun assertSubText(text: Text, begin: Int, end: Int, literal: String, inputIndex: Int, length: Int) {
        val subText = text.subText(begin, end)
        assertEquals(literal, subText.literal)
        assertEquals(listOf(SourceSpan.of(0, inputIndex, inputIndex, length)), subText.sourceSpans)
    }
}
