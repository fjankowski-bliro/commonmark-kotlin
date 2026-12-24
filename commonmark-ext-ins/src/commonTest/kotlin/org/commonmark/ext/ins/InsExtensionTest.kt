package org.commonmark.ext.ins

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class InsExtensionTest {
    private val extensions = listOf(InsExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val htmlRenderer = HtmlRenderer.builder().extensions(extensions).build()
    private val textRenderer = TextContentRenderer.builder().extensions(extensions).build()
    private val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()

    @Test
    fun twoPlusSignsAreIns() {
        assertRendered(
            "++foo++",
            "<p><ins>foo</ins></p>\n",
            "foo",
            "++foo++\n"
        )
        assertRendered(
            "++*a* b++",
            "<p><ins><em>a</em> b</ins></p>\n",
            "a b",
            "++*a* b++\n"
        )
    }

    @Test
    fun onePlusSignIsText() {
        assertRendered(
            "+foo+",
            "<p>+foo+</p>\n",
            "+foo+",
            "\\+foo\\+\n"
        )
        assertRendered(
            "+++foo+++",
            "<p>+<ins>foo</ins>+</p>\n",
            "+foo+",
            "\\+++foo++\\+\n"
        )
    }

    private fun assertRendered(markdown: String, html: String, text: String, renderedMarkdown: String) {
        val document = parser.parse(markdown)
        assertEquals(html, htmlRenderer.render(document))
        assertEquals(text, textRenderer.render(document))
        assertEquals(renderedMarkdown, markdownRenderer.render(document))
    }
}
