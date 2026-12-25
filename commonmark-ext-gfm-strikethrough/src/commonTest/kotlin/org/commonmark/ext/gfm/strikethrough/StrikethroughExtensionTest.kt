package org.commonmark.ext.gfm.strikethrough

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class StrikethroughExtensionTest {
    private val extensions = listOf(StrikethroughExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val htmlRenderer = HtmlRenderer.builder().extensions(extensions).build()
    private val textRenderer = TextContentRenderer.builder().extensions(extensions).build()
    private val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()

    @Test
    fun oneTilde() {
        assertRendered(
            "~foo~",
            "<p><del>foo</del></p>\n",
            "/foo/",
            "~foo~\n"
        )
    }

    @Test
    fun twoTildes() {
        assertRendered(
            "~~*a* b~~",
            "<p><del><em>a</em> b</del></p>\n",
            "/a b/",
            "~~*a* b~~\n"
        )
    }

    @Test
    fun mismatchedTildesAreText() {
        assertRendered(
            "~a~~",
            "<p>~a~~</p>\n",
            "~a~~",
            "\\~a\\~\\~\n"
        )
    }

    @Test
    fun longerRunInsideIsText() {
        assertRendered(
            "~a b~~~~ c~",
            "<p><del>a b~~~~ c</del></p>\n",
            "/a b~~~~ c/",
            "~a b\\~\\~\\~\\~ c~\n"
        )
    }

    @Test
    fun manyDelimitersAreFast() {
        val source = "_a b*c~d ".repeat(50_000)
        val time = measureTime { parser.parse(source) }
        // Without the limit on the search for openers, it takes much longer than this
        assertTrue(time < 10.seconds, "Took $time")
    }

    private fun assertRendered(markdown: String, html: String, text: String, renderedMarkdown: String) {
        val document = parser.parse(markdown)
        assertEquals(html, htmlRenderer.render(document))
        assertEquals(text, textRenderer.render(document))
        assertEquals(renderedMarkdown, markdownRenderer.render(document))
    }
}
