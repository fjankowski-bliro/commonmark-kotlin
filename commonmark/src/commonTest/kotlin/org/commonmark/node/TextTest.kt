package org.commonmark.node

import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.InlineParserState
import org.commonmark.parser.beta.ParsedInline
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
        // The literal is a surrogate pair. Kotlin/JS can compile a constant with only half of it to "?".
        val text = parser.parse("&#x1F600;").firstChild!!.firstChild as Text
        assertSubText(text, 0, 1, "\uD83D\uDE00".substring(0, 1), 0, 9)
    }

    @Test
    fun subTextOfAChangedLiteralHasTheSourceSpansOfTheWholeText() {
        val text = parser.parse("a &amp; b").firstChild!!.firstChild as Text
        text.literal = "c & d"
        assertSubText(text, 4, 5, "d", 0, 9)
    }

    @Test
    fun subTextUsesChangedSourceSpans() {
        for (source in listOf("a &amp; b", "a b  ")) {
            val text = parser.parse(source).firstChild!!.firstChild as Text
            text.sourceSpans = listOf(SourceSpan.of(0, 100, 100, 9))
            assertSubText(text, 0, 1, "a", 100, 9)
        }
    }

    @Test
    fun subTextIsExactIfLongerAndShorterPartsCancelOut() {
        // `$` becomes 4 characters longer and `&amp;` 4 characters shorter
        val factory = object : InlineContentParserFactory {
            override val triggerCharacters = setOf('$')
            override fun create() = object : InlineContentParser {
                override fun tryParse(inlineParserState: InlineParserState): ParsedInline? {
                    val scanner = inlineParserState.scanner()
                    scanner.next()
                    return ParsedInline.of(Text("euros"), scanner.position)
                }
            }
        }
        val parser = Parser.builder().customInlineContentParserFactory(factory)
            .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
        val text = parser.parse("$ a &amp; b").firstChild!!.firstChild as Text
        assertSubText(text, 0, 11, "euros a & b", 0, 11)
        assertSubText(text, 6, 7, "a", 2, 1)
        assertSubText(text, 10, 11, "b", 10, 1)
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
