package org.commonmark.ext.front.matter

import org.commonmark.ext.front.matter.parser.FrontMatterParser
import org.commonmark.ext.front.matter.parser.FrontMatterParser.SeparatorRole
import org.commonmark.ext.front.matter.parser.RawContentParser
import org.commonmark.parser.Parser
import org.commonmark.parser.SourceLine
import org.commonmark.renderer.markdown.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YamlFrontMatterExtensionTest {
    private val extensions = listOf(YamlFrontMatterExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = MarkdownRenderer.builder().extensions(extensions).build()

    @Test
    fun nonBreakingSpacesInLiteralsAreKept() {
        val visitor = YamlFrontMatterVisitor()
        parser.parse("---\na: |\n  b\u00A0\n---\n").accept(visitor)

        assertEquals(listOf("b\u00A0"), visitor.data["a"])
    }

    @Test
    fun markdownRoundTrip() {
        val frontMatters = listOf(
            "", "a: b\nc: d\n", "a:\n", "a: ''\n", "a:\n  - b\n  - c\n", "a: |\n  b\n  c\n", "a: 'it''s: b'\n",
            "a: |\n  b: c\n  d\n", "a: |\n  b\n  c:\n",
            "a: '- b'\n", "a: 'b # c'\n", "a: '[b'\n", "a: [b, c]\n", "a: {b: c}\n", "a: 12:30\n",
            "a: '# b'\n", "a: '|'\n", "a: '> b'\n", "a: '*b'\n", "a: '@b'\n", "a: 'b:'\n", "a: ' b'\n", "a: 'b '\n",
            "a:\n  - '# b'\n  - b#\n",
            // Without quotes, these are a comment, an anchor, an alias, a tag and trimmed
            "a: # b\n", "a: &b c\nd: *b\n", "a: !b c\n", "a: b \n", "a:\n  - '# b'\n  - # b\n  - *b\n",
        )
        for (frontMatter in frontMatters) {
            val markdown = "---\n$frontMatter---\n\ntext\n"
            assertEquals(markdown, renderer.render(parser.parse(markdown)))
        }
    }

    @Test
    fun changedValuesAreQuoted() {
        val document = parser.parse("---\na: '# b'\nc: # d\n---\n\ntext\n")
        val node = document.firstChild!!.firstChild!!.next as YamlFrontMatterNode
        node.values = listOf("# e")
        assertEquals("---\na: '# b'\nc: '# e'\n---\n\ntext\n", renderer.render(document))
    }

    @Test
    fun keysInLiteralsAreText() {
        // Only a line that isn't indented more than the key of the literal is a new key
        val sources = mapOf(
            "a: |\n  b: c\n  http://d\ne: f\n" to mapOf("a" to listOf("b: c\nhttp://d"), "e" to listOf("f")),
            "a: |\n b: c\n\n   d: e\nf:\n" to mapOf("a" to listOf("b: c\n\nd: e"), "f" to listOf()),
            "  a: |\n   b: c\n  d: e\n" to mapOf("a" to listOf("b: c"), "d" to listOf("e")),
            "a: |\nb: c\n  d: e\n" to mapOf("a" to listOf(), "b" to listOf("c"), "d" to listOf("e")),
        )
        for ((source, expected) in sources) {
            assertEquals<Map<String?, List<String>>>(
                expected.mapKeys { it.key }, YamlFrontMatterVisitor.readData(parser.parse("---\n$source---\n"))
            )
        }
    }

    @Test
    fun singleQuoteCharacterIsKept() {
        val data = YamlFrontMatterVisitor.readData(parser.parse("---\na: '\nb: \"\nc:\n  - '\nd: ''\n---\n"))
        val expected = mapOf<String?, List<String>>(
            "a" to listOf("'"), "b" to listOf("\""), "c" to listOf("'"), "d" to listOf("")
        )
        assertEquals(expected, data)
    }

    @Test
    fun rawContent() {
        val extensions = listOf(YamlFrontMatterExtension.create(RawContentParser.Factory()))
        val document = Parser.builder().extensions(extensions).build().parse("---\na: |\n    ---\nb: c\n...\n\ntext")

        assertEquals("a: |\n    ---\nb: c\n", YamlFrontMatterVisitor.readRawContent(document))
        assertTrue(YamlFrontMatterVisitor.readData(document).isEmpty())
        assertEquals("---\na: |\n    ---\nb: c\n---\n\ntext\n", renderer.render(document))

        val windows = MarkdownRenderer.builder().extensions(extensions).lineSeparator("\r\n").build()
        assertEquals("---\r\na: |\r\n    ---\r\nb: c\r\n---\r\n\r\ntext\r\n", windows.render(document))
    }

    @Test
    fun textWithoutAnEndingSeparatorIsKept() {
        val raw = listOf(YamlFrontMatterExtension.create(RawContentParser.Factory()))
        for (parser in listOf(parser, Parser.builder().extensions(raw).build())) {
            for (content in listOf("\n# Title\n\nAll *my* text\n", "a: b\nc: d\n\ntext\n", "a: |\n  b\n", "")) {
                val document = parser.parse("---\n$content")
                assertEquals(content, YamlFrontMatterVisitor.readRawContent(document))
                assertTrue(YamlFrontMatterVisitor.readData(document).isEmpty())
                assertEquals("---\n$content", renderer.render(document))
            }
        }
    }

    @Test
    fun customParserCanContinueAfterASeparator() {
        class CustomParser : FrontMatterParser {
            private var separators = 0

            override fun onNextLine(block: YamlFrontMatterBlock, line: SourceLine) {}

            override fun onEndingSeparator(block: YamlFrontMatterBlock, separator: SourceLine): SeparatorRole {
                return if (++separators == 1) SeparatorRole.CONTENT else SeparatorRole.BLOCK_END
            }
        }

        val extension = YamlFrontMatterExtension.create { CustomParser() }
        val document = Parser.builder().extensions(listOf(extension)).build().parse("---\na: '\n---\n'\n...\n\ntext")
        assertEquals("---\n---\n\ntext\n", renderer.render(document))
    }

    @Test
    fun documentWithoutFrontMatter() {
        val visitor = YamlFrontMatterVisitor()
        parser.parse("text").accept(visitor)
        assertFalse(visitor.isFrontMatterPresent)
    }
}
