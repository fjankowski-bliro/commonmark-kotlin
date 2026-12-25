package org.commonmark.ext.image.attributes

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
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

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
