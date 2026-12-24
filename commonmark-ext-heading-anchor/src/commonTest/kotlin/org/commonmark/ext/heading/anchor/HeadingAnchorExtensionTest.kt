package org.commonmark.ext.heading.anchor

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class HeadingAnchorExtensionTest {
    private val extensions = listOf(HeadingAnchorExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun idsComeFromTheText() {
        assertRendered("# A b", "<h1 id=\"a-b\">A b</h1>\n")
    }

    @Test
    fun nonBreakingSpacesAreNotTurnedIntoDashes() {
        assertRendered("# A\u00A0b", "<h1 id=\"ab\">A\u00A0b</h1>\n")
    }

    @Test
    fun lettersAndMarksOfAnyLanguageAreKept() {
        assertRendered("# Größe_1 é日\u0301!", "<h1 id=\"größe_1-é日\u0301\">Größe_1 é日\u0301!</h1>\n")
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)!!))
    }
}
