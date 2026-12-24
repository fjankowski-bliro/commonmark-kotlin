package org.commonmark.ext.autolink

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AutolinkExtensionTest {
    private val extensions = listOf(AutolinkExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun addressesWithoutASchemeLinkToHttp() {
        assertRendered("www.example.com", "<p><a href=\"http://www.example.com\">www.example.com</a></p>\n")
        assertRendered(
            "See www.example.com/a?b=c.",
            "<p>See <a href=\"http://www.example.com/a?b=c\">www.example.com/a?b=c</a>.</p>\n"
        )
    }

    @Test
    fun onlyTheConfiguredTypesAreLinked() {
        val extension = AutolinkExtension.builder().linkTypes(AutolinkType.URL, AutolinkType.EMAIL).build()
        val document = Parser.builder().extensions(listOf(extension)).build().parse("www.example.com http://a.b")
        assertEquals("<p>www.example.com <a href=\"http://a.b\">http://a.b</a></p>\n", renderer.render(document))
        assertFailsWith<IllegalArgumentException> { AutolinkExtension.builder().linkTypes(emptySet()) }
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
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
