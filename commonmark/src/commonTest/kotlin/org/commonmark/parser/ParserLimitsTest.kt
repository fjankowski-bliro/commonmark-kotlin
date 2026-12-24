package org.commonmark.parser

import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ParserLimitsTest {
    @Test
    fun limitsMustNotBeNegative() {
        assertFailsWith<IllegalArgumentException> { Parser.builder().maxOpenBlockParsers(-1) }
        assertFailsWith<IllegalArgumentException> { Parser.builder().maxInlineNesting(-1) }
    }

    @Test
    fun blocksOverTheLimitAreText() {
        val parser = Parser.builder().maxOpenBlockParsers(3).build()
        assertRendered(
            parser,
            "> > > > a",
            "<blockquote>\n".repeat(3) + "<p>&gt; a</p>\n" + "</blockquote>\n".repeat(3)
        )
    }

    @Test
    fun inlinesOverTheLimitAreText() {
        val none = Parser.builder().maxInlineNesting(0).build()
        assertRendered(none, "*a* [a](u) ![a](u)", "<p>*a* [a](u) ![a](u)</p>\n")

        val one = Parser.builder().maxInlineNesting(1).build()
        assertRendered(one, "![![a](u)](v)", "<p>![<img src=\"u\" alt=\"a\" />](v)</p>\n")
        assertRendered(one, "*[a](u)*", "<p>*<a href=\"u\">a</a>*</p>\n")
        // Emphasis inside of brackets is only processed after them
        assertRendered(one, "[*a*](u)", "<p><a href=\"u\"><em>a</em></a></p>\n")

        val three = Parser.builder().maxInlineNesting(3).build()
        assertRendered(
            three,
            "*".repeat(20) + "x" + "*".repeat(20),
            "<p>" + "*".repeat(14) + "<strong>".repeat(3) + "x" + "</strong>".repeat(3) + "*".repeat(14) + "</p>\n"
        )
    }

    private fun assertRendered(parser: Parser, source: String, expected: String) {
        assertEquals(expected, HtmlRenderer.builder().build().render(parser.parse(source)))
    }
}
