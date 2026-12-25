package org.commonmark.internal

import org.commonmark.node.BlockQuote
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.ListBlock
import org.commonmark.node.Paragraph
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentRenderer
import org.commonmark.text.Characters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Places where the Kotlin code behaved differently from commonmark-java, which gives the expected results here. */
class JavaPortTest {
    private val parser = Parser.builder().build()
    private val renderer = HtmlRenderer.builder().build()

    // Order of the block types

    @Test
    fun blockTypesAreTriedInAFixedOrder() {
        assertEquals(
            listOf(
                BlockQuote::class,
                Heading::class,
                FencedCodeBlock::class,
                HtmlBlock::class,
                ThematicBreak::class,
                ListBlock::class,
                IndentedCodeBlock::class
            ),
            DocumentParser.defaultBlockParserTypes.toList()
        )
    }

    @Test
    fun dashesUnderAParagraphMakeAHeading() {
        assertRendered("a\n---", "<h2>a</h2>\n")
    }

    @Test
    fun starsBetweenListItemsAreAThematicBreak() {
        assertRendered("* a\n* * *\n* b", "<ul>\n<li>a</li>\n</ul>\n<hr />\n<ul>\n<li>b</li>\n</ul>\n")
    }

    // Only `!` marks a link

    @Test
    fun escapedBracketIsText() {
        assertRendered("\\[a\\]", "<p>[a]</p>\n")
        assertRendered("\\[a](b)", "<p>[a](b)</p>\n")
        assertRendered("!\\[a](b)", "<p>![a](b)</p>\n")
    }

    @Test
    fun emphasisCanStartBeforeABracket() {
        assertRendered("*[a*]", "<p><em>[a</em>]</p>\n")
        assertRendered("*[a](b)*", "<p><em><a href=\"b\">a</a></em></p>\n")
    }

    @Test
    fun imageStillWorks() {
        assertRendered("![a](b)", "<p><img src=\"b\" alt=\"a\" /></p>\n")
    }

    // HTML blocks

    @Test
    fun htmlBlockStartsWithTextAfterTheTag() {
        assertRendered("<div>*a*\n*b*</div>\n\n*c*", "<div>*a*\n*b*</div>\n<p><em>c</em></p>\n")
    }

    @Test
    fun htmlBlockEndsWithTextAroundTheClosingTag() {
        assertRendered("<!-- a\n\n*b* --> c\n*d*", "<!-- a\n\n*b* --> c\n<p><em>d</em></p>\n")
        assertRendered("<pre>\n\n*a*</pre> b\n*c*", "<pre>\n\n*a*</pre> b\n<p><em>c</em></p>\n")
    }

    // Entities and escapes in addresses, titles and info strings

    @Test
    fun entitiesInAddressesAreDecoded() {
        assertRendered("[a](/?b=1&amp;c=2)", "<p><a href=\"/?b=1&amp;c=2\">a</a></p>\n")
    }

    @Test
    fun escapesInAddressesAndTitlesAreRemoved() {
        assertRendered("[a](/b_\\(c\\) \"d \\\"e\\\"\")", "<p><a href=\"/b_(c)\" title=\"d &quot;e&quot;\">a</a></p>\n")
    }

    @Test
    fun entitiesInInfoStringsAreDecoded() {
        assertRendered("```a&amp;b\nc\n```", "<pre><code class=\"language-a&amp;b\">c\n</code></pre>\n")
    }

    @Test
    fun nonBreakingSpacesAreNotTrimmed() {
        assertRendered("```\u00A0a\nb\n```", "<pre><code class=\"language-\u00A0a\">b\n</code></pre>\n")
        assertRendered("[a\u00A0]\n\n[a]: /b", "<p>[a\u00A0]</p>\n")
    }

    @Test
    fun onlyAsciiLettersAndSpacesCountInHtmlTags() {
        // Kelvin sign instead of "k", then a non-breaking space
        assertRendered("<LIN\u212A\n*a*", "<p>&lt;LIN\u212A\n<em>a</em></p>\n")
        assertRendered("<div\u00A0\n*a*", "<p>&lt;div\u00A0\n<em>a</em></p>\n")
        assertRendered("<LINK\n*a*", "<LINK\n*a*\n")
    }

    // Characters

    @Test
    fun newerPunctuationCountsAsPunctuation() {
        // The som sign and an Arabic ligature, both from Unicode 14
        for (char in listOf('\u20C0', '\uFD40')) {
            assertRendered("a*$char*", "<p>a*$char*</p>\n")
        }
    }

    @Test
    fun lettersAboveTheBasicMultilingualPlaneAreLetters() {
        assertTrue(Characters.isLetter("𝒜", 0))
        assertTrue(Characters.isLetter("𠮷", 0))
        assertFalse(Characters.isLetter("😀", 0))
        assertFalse(Characters.isLetter("1", 0))
    }

    // Nodes

    @Test
    fun blocksCannotBeInsideInlines() {
        assertFailsWith<IllegalArgumentException> { Emphasis("*").appendChild(Paragraph()) }
        assertFailsWith<IllegalArgumentException> { Emphasis("*").prependChild(Paragraph()) }
    }

    // Renderers

    @Test
    fun codeIsPartOfAnImagesAltText() {
        assertRendered("![`a` b](/c)", "<p><img src=\"/c\" alt=\"a b\" /></p>\n")
    }

    @Test
    fun codeAndHtmlBlocksAreRenderedToMarkdown() {
        val markdownRenderer = MarkdownRenderer.builder().build()
        for (markdown in listOf("    a\n    \n    b\n", "```\na\n\nb\n```\n", "<div>\na\n</div>\n")) {
            assertEquals(markdown, markdownRenderer.render(parser.parse(markdown)))
        }
    }

    @Test
    fun strippedTextHasSingleSpaces() {
        val textRenderer = TextContentRenderer.builder().lineBreakRendering(LineBreakRendering.STRIP).build()
        assertEquals("a b c\u00A0 d", textRenderer.render(parser.parse("a\tb   c\u00A0 d")))
    }

    @Test
    fun theFirstOfTwoLinkDefinitionsWins() {
        assertRendered("[a]: /1\n[A]: /2\n\n[a]", "<p><a href=\"/1\">a</a></p>\n")
    }

    @Test
    fun aSingleHardLineBreakIsNotRepeated() {
        assertRendered("Hello  \n**Bar**\nFoo", "<p>Hello<br />\n<strong>Bar</strong>\nFoo</p>\n")
    }

    @Test
    fun codeSpansAfterUnclosedBackticks() {
        assertRendered("`` `a` `c`", "<p>`` <code>a</code> <code>c</code></p>\n")
    }

    @Test
    fun inlineHtmlAfterAFailedAttempt() {
        assertRendered("a <!- <!-- a -->", "<p>a &lt;!- <!-- a --></p>\n")
        assertRendered("a <![x]]> <![CDATA[a]]>", "<p>a &lt;![x]]&gt; <![CDATA[a]]></p>\n")
        assertRendered("a <!1> <!bar baz>", "<p>a &lt;!1&gt; <!bar baz></p>\n")
        assertRendered("x <?a\n\nx <?b?>", "<p>x &lt;?a</p>\n<p>x <?b?></p>\n")
    }

    @Test
    fun listsInterruptLinkDefinitionsLikeParagraphs() {
        assertRendered("[foo]: /url\n2. a\n\n[foo]", "<p>2. a</p>\n<p><a href=\"/url\">foo</a></p>\n")
        assertRendered("[foo]: /url\n1. a", "<ol>\n<li>a</li>\n</ol>\n")
    }

    @Test
    fun partiallyConsumedTabBelongsToTheHtmlBlock() {
        assertRendered(">\t<div>", "<blockquote>\n  <div>\n</blockquote>\n")
    }

    @Test
    fun markdownWithOtherLineSeparators() {
        val renderer = MarkdownRenderer.builder().lineSeparator("\r\n").build()
        assertEquals("# a\r\n\r\nb\r\n", renderer.render(Parser.builder().build().parse("# a\n\nb")))
    }

    @Test
    fun ampersandsInAddressesAndTitlesAreKept() {
        val markdown = MarkdownRenderer.builder().build().render(parser.parse("[a](</?a&amp;lt;b> \"c&amp;lt;d\")"))
        assertEquals(
            "<p><a href=\"/?a&amp;lt;b\" title=\"c&amp;lt;d\">a</a></p>\n",
            HtmlRenderer.builder().build().render(parser.parse(markdown))
        )
    }

    @Test
    fun plusesAndTildesAtTheStartOfALineStayText() {
        val markdownRenderer = MarkdownRenderer.builder().build()
        val sources = listOf("5 apples\n\\+ 3 pears", "a\n    + b", "\\+", "\\~~~\n\nb *c*", "a\n    ~~~\nb\n\nc", "- \\+ a", "a + b ~~~")
        for (source in sources) {
            val document = parser.parse(source)
            assertRendered(markdownRenderer.render(document), renderer.render(document))
        }
        assertEquals("\\+ a ~~~\n~~ b\n", markdownRenderer.render(parser.parse("\\+ a ~~~\n~~ b")))
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
