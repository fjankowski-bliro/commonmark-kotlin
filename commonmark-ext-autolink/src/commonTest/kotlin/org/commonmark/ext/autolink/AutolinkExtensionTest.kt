package org.commonmark.ext.autolink

import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.Text
import org.commonmark.parser.IncludeSourceSpans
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

    @Test
    fun sourceSpansAreExactAfterEntitiesAndEscapes() {
        assertEquals(listOf("a &amp; ", "https://e.f"), sources("a &amp; https://e.f"))
        assertEquals(listOf("a \\* ", "https://e.f", " b"), sources("a \\* https://e.f b"))
        assertEquals(listOf("https://e.f?a=1&amp;b=2", " &lt; ", "c@d.e"), sources("https://e.f?a=1&amp;b=2 &lt; c@d.e"))
        assertEquals(listOf("a", "&amp; ", "www.e.f", " &amp; b"), sources("a\n&amp; www.e.f &amp; b"))
        assertEquals(listOf("a &amp; ", "https://e.f"), sources("*a &amp; https://e.f*"))
        assertEquals(listOf("a ", "https://e.f", " b"), sources("a https://e.f b"))
        // Spaces at the end of a line are dropped
        assertEquals(listOf("&lt; ", "https://e.f", "www.e.f"), sources("&lt; https://e.f  \nwww.e.f "))
    }

    /** The source of each link and of the texts around them, by their source spans. */
    private fun sources(markdown: String): List<String> {
        val parser = Parser.builder().extensions(extensions).includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
        val sources = mutableListOf<String>()
        parser.parse(markdown).accept(object : AbstractVisitor() {
            override fun visit(link: Link) = add(link)
            override fun visit(text: Text) = add(text)
            private fun add(node: Node) {
                node.sourceSpans.forEach { sources.add(markdown.substring(it.inputIndex, it.inputIndex + it.length)) }
            }
        })
        return sources
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
