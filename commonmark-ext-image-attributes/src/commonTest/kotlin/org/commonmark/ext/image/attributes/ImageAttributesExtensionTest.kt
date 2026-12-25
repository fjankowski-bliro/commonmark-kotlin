package org.commonmark.ext.image.attributes

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageAttributesExtensionTest {
    private val extensions = listOf(ImageAttributesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun severalAttributes() {
        assertRendered(
            "![a](/b){height=5 width=6}",
            "<p><img src=\"/b\" alt=\"a\" height=\"5\" width=\"6\" /></p>\n"
        )
    }

    @Test
    fun invalidAttributesAreText() {
        assertRendered("![a](/b){height=5 c}", "<p><img src=\"/b\" alt=\"a\" />{height=5 c}</p>\n")
        assertRendered("![a](/b){height=}", "<p><img src=\"/b\" alt=\"a\" />{height=}</p>\n")
        assertRendered("![a](/b){}", "<p><img src=\"/b\" alt=\"a\" />{}</p>\n")
    }

    @Test
    fun renderingDoesNotChangeTheDocument() {
        val document = parser.parse("![a](/b){width=6}")
        val expected = "<p><img src=\"/b\" alt=\"a\" width=\"6\" /></p>\n"
        assertEquals(expected, renderer.render(document))
        assertEquals(expected, renderer.render(document))
    }

    @Test
    fun attributesBelongToTheirOwnImage() {
        assertRendered("![![a](/b){width=5}](/c){height=6}", "<p><img src=\"/c\" alt=\"a\" height=\"6\" /></p>\n")
    }

    @Test
    fun markdownRoundTrip() {
        val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()
        for (markdown in listOf(
            "![a](/b){height=5 width=6}\n",
            "![a](/b){width=5}{height=6}\n",
            "![a](/b \"c\"){width=\\*5\\*} d\n",
            "![![a](/b){width=5}](/c){height=6}\n",
            "![a](/b)\n",
            // Text, not attributes
            "![a](/b)\\{width=5}\n",
        )) {
            val document = parser.parse(markdown)
            assertEquals(markdown, markdownRenderer.render(document))
        }
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
