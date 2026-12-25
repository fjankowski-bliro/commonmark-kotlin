package org.commonmark.renderer

import org.commonmark.node.BulletList
import org.commonmark.node.Document
import org.commonmark.node.ListItem
import org.commonmark.node.Paragraph
import org.commonmark.node.Text
import org.commonmark.parser.Parser
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

/** Rendering of nested blocks to Markdown and text. The expected results are from commonmark-java 0.33.0. */
class NestedBlockRenderingTest {
    @Test
    fun bulletListWithoutAMarker() {
        val paragraph = Paragraph().apply { appendChild(Text("a")) }
        val item = ListItem().apply { appendChild(paragraph) }
        val document = Document().apply { appendChild(BulletList().apply { appendChild(item) }) }
        assertEquals("- a", TextContentRenderer.builder().build().render(document))
    }

    @Test
    fun nestedTightLists() {
        assertRendered(
            "- a\n" +
                "- b\n" +
                "  1. c\n" +
                "  2. d\n" +
                "- e\n" +
                "\n" +
                "f",
            markdown = "- a\n" +
                "- b\n" +
                "  1. c\n" +
                "  2. d\n" +
                "- e\n" +
                "\n" +
                "f\n",
            stripped = "a b 1. c 2. d e f",
            compact = "- a\n" +
                "- b\n" +
                "  1. c\n" +
                "  2. d\n" +
                "- e\n" +
                "f",
            separate = "- a\n" +
                "- b\n" +
                "  1. c\n" +
                "  2. d\n" +
                "- e\n" +
                "\n" +
                "f"
        )
    }

    @Test
    fun listInsideALooseList() {
        assertRendered(
            "1. a\n" +
                "\n" +
                "   - b\n" +
                "   - c\n" +
                "\n" +
                "2. d",
            markdown = "1. a\n" +
                "   \n" +
                "   - b\n" +
                "   - c\n" +
                "\n" +
                "2. d\n",
            stripped = "1. a b c 2. d",
            compact = "1. a\n" +
                "   - b\n" +
                "   - c\n" +
                "2. d",
            separate = "1. a\n" +
                "   \n" +
                "   - b\n" +
                "   - c\n" +
                "\n" +
                "2. d"
        )
    }

    @Test
    fun listsAndQuotesInsideABlockQuote() {
        assertRendered(
            "> - a\n" +
                "> - b\n" +
                ">\n" +
                "> > c\n" +
                "\n" +
                "d",
            markdown = "> - a\n" +
                "> - b\n" +
                "> \n" +
                "> > c\n" +
                "\n" +
                "d\n",
            stripped = "«a b «c»» d",
            compact = "«- a\n" +
                "- b\n" +
                "«c»»\n" +
                "d",
            separate = "«- a\n" +
                "- b\n" +
                "\n" +
                "«c»»\n" +
                "\n" +
                "d"
        )
    }

    @Test
    fun indentedCodeInListsAndQuotes() {
        assertRendered(
            "    code\n" +
                "\n" +
                "- item\n" +
                "\n" +
                "      nested code\n" +
                "\n" +
                "> \n" +
                ">     quoted code\n" +
                "\n" +
                "end",
            markdown = "    code\n" +
                "\n" +
                "- item\n" +
                "  \n" +
                "      nested code\n" +
                "\n" +
                ">     quoted code\n" +
                "\n" +
                "end\n",
            stripped = "code item nested code «quoted code» end",
            compact = "code\n" +
                "- item\n" +
                "  nested code\n" +
                "«quoted code»\n" +
                "end",
            separate = "code\n" +
                "\n" +
                "- item\n" +
                "  \n" +
                "  nested code\n" +
                "\n" +
                "«quoted code»\n" +
                "\n" +
                "end"
        )
    }

    private fun assertRendered(source: String, markdown: String, stripped: String, compact: String, separate: String) {
        val document = Parser.builder().build().parse(source)
        assertEquals(markdown, MarkdownRenderer.builder().build().render(document))
        val expected = listOf(
            LineBreakRendering.STRIP to stripped,
            LineBreakRendering.COMPACT to compact,
            LineBreakRendering.SEPARATE_BLOCKS to separate
        )
        for ((lineBreakRendering, text) in expected) {
            val renderer = TextContentRenderer.builder().lineBreakRendering(lineBreakRendering).build()
            assertEquals(text, renderer.render(document))
        }
    }
}
