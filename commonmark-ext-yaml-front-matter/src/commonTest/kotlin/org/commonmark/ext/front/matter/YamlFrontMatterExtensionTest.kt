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

    @Test
    fun quotedValuesStayStrings() {
        val source = "---\na: \"1.10\"\nb: 'true'\nc: 1.10\nd:\n  - \"1\"\n  - 2\ne: |\n  3\nf: \"[g]\"\n---\n\ntext\n"
        assertEquals(
            "---\na: '1.10'\nb: 'true'\nc: 1.10\nd:\n  - '1'\n  - 2\ne: '3'\nf: '[g]'\n---\n\ntext\n",
            renderer.render(parser.parse(source))
        )
    }

    @Test
    fun listsWithoutIndentation() {
        val document = parser.parse("---\ntags:\n- a\n-   'b'\nc:\n- d\n-e\ne: f\n---\n\ntext\n")
        assertEquals(
            mapOf<String?, List<String>>("tags" to listOf("a", "b"), "c" to listOf("d"), "e" to listOf("f")),
            YamlFrontMatterVisitor.readData(document)
        )
        // A list with one item stays a list
        assertEquals("---\ntags:\n  - a\n  - 'b'\nc:\n  - d\ne: f\n---\n\ntext\n", renderer.render(document))
    }

    @Test
    fun lineBreaksInValuesDoNotAddKeys() {
        for (lineBreak in listOf("\n", "\r", "\r\n")) {
            val document = parser.parse("---\na: b\nc: d\n---\n\ntext\n")
            val a = document.firstChild!!.firstChild as YamlFrontMatterNode
            a.values = listOf("x${lineBreak}admin: true")
            (a.next as YamlFrontMatterNode).values = listOf("y${lineBreak}admin: true", "z")
            val markdown = renderer.render(document)
            assertEquals("---\na: |\n  x\n  admin: true\nc:\n  - 'y admin: true'\n  - z\n---\n\ntext\n", markdown)
            assertEquals(setOf<String?>("a", "c"), YamlFrontMatterVisitor.readData(parser.parse(markdown)).keys)
        }
    }

    @Test
    fun listItemsDoNotBelongToMoreIndentedKeys() {
        val data = YamlFrontMatterVisitor.readData(
            parser.parse("---\nauthors:\n- name: A\n  title: Dr\n- name: B\ndate: x\n---\n")
        )
        assertEquals(
            mapOf<String?, List<String>>("authors" to listOf("name: A"), "title" to listOf("Dr"), "date" to listOf("x")),
            data
        )
    }

    @Test
    fun movedValuesKeepTheirQuotes() {
        fun change(source: String, change: (List<String>) -> List<String>): String {
            val document = parser.parse("---\n$source---\n\ntext\n")
            val node = document.firstChild!!.firstChild as YamlFrontMatterNode
            node.values = change(node.values)
            return renderer.render(document).removePrefix("---\n").removeSuffix("---\n\ntext\n")
        }
        assertEquals("a:\n  - 2\n", change("a:\n- \"b\"\n- 2\n") { it.drop(1) })
        assertEquals("a:\n  - '1.10'\n", change("a:\n- b\n- \"1.10\"\n") { it.drop(1) })
        assertEquals("a:\n  - c\n  - '1.10'\n  - 2\n", change("a:\n- \"1.10\"\n- 2\n") { listOf("c") + it })
        assertEquals("a: 2\n", change("a: \"b\"\n") { listOf("2") })
        assertEquals("a: |\n  x\n  y\n", change("a:\n  - b\n") { listOf("x\ny") })
    }
}
