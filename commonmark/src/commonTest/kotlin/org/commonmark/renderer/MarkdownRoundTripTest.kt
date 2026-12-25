package org.commonmark.renderer

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownRoundTripTest {
    private val parser = Parser.builder().build()
    private val html = HtmlRenderer.builder().build()
    private val markdown = MarkdownRenderer.builder().build()

    @Test
    fun itemsWithoutVisibleContentDoNotSwallowTheNextOne() {
        assertEquals("- \n- b\n", render("- [x]: /u\n- b"))
        assertEquals("1. a\n2. \n3. b\n", render("1. a\n2. [x]: /u\n3. b"))
    }

    @Test
    fun carriageReturnsStayInTheirText() {
        for (source in listOf(
            "hi&#13;# head\n",
            "[a](/u \"x&#13;&#13;# b\")\n",
            "![a](/u \"x&#13;&#13;# b\")\n",
            "[a](</u&#13;&#13;b>)\n",
        )) {
            assertEquals(source, render(source))
            assertEquals(html.render(parser.parse(source)), html.render(parser.parse(render(source))))
        }
    }

    private fun render(source: String) = markdown.render(parser.parse(source))
}
