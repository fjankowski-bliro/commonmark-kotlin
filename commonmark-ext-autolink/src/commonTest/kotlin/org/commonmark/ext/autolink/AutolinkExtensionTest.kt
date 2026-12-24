package org.commonmark.ext.autolink

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class AutolinkExtensionTest {
    private val extensions = listOf(AutolinkExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun addressesWithoutASchemeAreText() {
        assertRendered("www.example.com", "<p>www.example.com</p>\n")
        assertRendered("See www.example.com/a?b=c.", "<p>See www.example.com/a?b=c.</p>\n")
    }

    @Test
    fun addressesWithASchemeStayAsWritten() {
        assertRendered("https://www.example.com", "<p><a href=\"https://www.example.com\">https://www.example.com</a></p>\n")
    }

    @Test
    fun mailAddressesLinkToMailto() {
        assertRendered("a@example.com", "<p><a href=\"mailto:a@example.com\">a@example.com</a></p>\n")
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)!!))
    }
}
