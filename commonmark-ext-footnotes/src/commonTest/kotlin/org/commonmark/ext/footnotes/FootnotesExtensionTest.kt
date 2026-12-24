package org.commonmark.ext.footnotes

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class FootnotesExtensionTest {
    private val extensions = listOf(FootnotesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun linkAroundAFootnoteIsText() {
        val html = renderer.render(parser.parse("[a [^1]](/b)\n\n[^1]: c")!!)

        assertEquals(
            "<p>[a <sup class=\"footnote-ref\"><a href=\"#fn-1\" id=\"fnref-1\" data-footnote-ref>1</a></sup>](/b)</p>",
            html.lines().first()
        )
    }
}
