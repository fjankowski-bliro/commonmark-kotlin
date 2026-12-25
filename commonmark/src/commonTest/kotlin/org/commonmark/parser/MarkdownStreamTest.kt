package org.commonmark.parser

import org.commonmark.Extension
import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.node.*
import org.commonmark.parser.beta.LinkInfo
import org.commonmark.parser.beta.LinkProcessor
import org.commonmark.parser.beta.LinkResult
import org.commonmark.parser.beta.Scanner
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockParserFactory
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MarkdownStreamTest {
    private val plain = parser()
    private val extended = parser(ALL_EXTENSIONS)
    private val limited = parser(ALL_EXTENSIONS) { maxOpenBlockParsers(3).maxInlineNesting(2) }

    @Test
    fun coreBlocks() = check(
        "# Heading\n#tag\n## Closed ##\n\nTitle\n===\ntwo\nlines\n---\n***\npara  \nhard\\\nbreak *a* **b** `c` <b>\n\n",
        "    code\n\n    more\n\n\ntext\n```kotlin\nval a = 1\n\n# no\n```\n~~~~\nx\n~~~\n~~~~\nend",
        "<div>\n*a*\n\n*b*\n<!-- a\n\nb --> c\nd\n<script>\n\n</script>\n<b>\nx\n\n<?php\n\n?>\n",
        "> quote\nlazy\n> # h\n>\n> - a\n>   > b\n\n> ```\nx\n> a\n---\n",
        "\n\n  \n a\n\n\n b \n\n",
        "",
    )

    @Test
    fun lists() = check(
        "- a\n- b\n\n  c\n   - d\n     1. e\n\n        f\n- g\n\n\ntext\n",
        "1. a\n2. b\n3) c\n4) d\n\n- e\n+ f\n* g\n* * *\n- - h\n",
        "-\n  a\n-\n\n  b\n- \n\n    code\n",
        "- a\n# h\n- b\n---\n- c\n\n      code\n\n  ```\n  x\n\n  ```\n- d\nlazy\n",
        "text\n2. no\n1. yes\ntext\n-\n",
    )

    @Test
    fun definitions() = check(
        "[a]: /u\n[a] [A][] [b][a]\n\n[a]: /later\n\n# [a]\n",
        "[a]:\n/u\n'title\nmore'\n[b]: /v \"t\"\n[c]: <w>\ntext [a] [b] [c]\n\n[a]\n",
        "[a]: /u\n'no title\n\n[a]\n",
        "[a]: /u\n===\n[a]\n\n[b]: /v\n---\n[b]\n\n[c]: /w\nx\n===\n[c]\n",
        "> [a]: /u\n\n- [b]: /v\n\n[a] ![b]\n",
        "[c]: /u 'x' y\n\n[a\nb]: /u\n\n[a b]\n",
    )

    @Test
    fun extensions() = check(
        "---\na: b\nc:\n  - d\n---\n# h\n\n---\nx: y\n---\n",
        "\n---\na: b\n...\ntext\n",
        "---\nnever: closed\n",
        "a\n\n---\nx: y\n---\n\n---\nz\n---\n",
        "text\na|b\n:-|-:\n1|2\\|3\nx\n|\nend\n\n|a|\n|---|\n\n| not | table |\n| --- |\n",
        "> [!NOTE] *title*\n> text\n\n>\n> [!TIP]\n> - x\nlazy\n\n> [!NOPE]\n",
        "- [ ] a\n- [x] www.a.io\n\n  - [X] b@c.io\n\nhttps://x.io. ~~del~~ ++ins++ ![a](b){width=1 height=2}\n",
        "[^1]: note\n    more\n\n    [^2]: nested\n\n[^1]: other\ntext[^1] [^2] ^[inline *x*]\n",
        "\\[\nx^2\n\\]\n$$\ny\n\n$$\ntext \$\$a\$\$ \\(b\\) $5\n",
        parsers = listOf(extended, limited)
    )

    @Test
    fun lineBreaksTabsAndSpecialCharacters() = check(
        "a\r\nb\r\n\r\n# c\r\n- d\r\n\r\n  e\r\n```\r\nf\r\n\r\n```\r\n",
        "a\rb\r\rc\n\rd\r\r\n\re\r",
        "a|b\r\n-|-\r\nc|d\r\n\r\n[a]: /u\r\n'title'\r\n\r\n[a]\r\n",
        "-\ta\n\n\t\tb\n>\t\tc\n\n\tcode\n1.\t\td\n",
        "\u0000 \uD83D\uDE00 *\uD83D\uDE00* \uFEFF&amp;&#x1F600;\\*\n\n\uD83D\n\n\uDE00\n",
        "\uFEFF# a\n",
    )

    // Each of these texts is parsed differently if the last block is parsed without the block before it

    @Test
    fun textAfterTheEndOfLatexBlock() = check("$$\nx\n$$ y\n\nz\n", "\\[\nx\n\\] $$\ny\n$$\n", parsers = listOf(extended))

    @Test
    fun alertDirectlyAfterList() = check("- a\n> [!NOTE]\n> b\n\nc\n", parsers = listOf(extended))

    @Test
    fun blockAfterMaxOpenBlockParsers() = check(
        "> > > a\n>\n# b\n\nc\n",
        "> > > ```\n# b\n\nc\n",
        "1. a\n   - b\n\n# c\n\n# d\n",
        parsers = listOf(limited, parser { maxOpenBlockParsers(1) }, parser { maxOpenBlockParsers(0) })
    )

    @Test
    fun tableHeaderThatLooksLikeDefinition() =
        check("x\n[a]: /u|\n-|-\n\ny\n", parsers = listOf(extended))

    @Test
    fun customBlocksThatDependOnOpenBlocks() {
        class LeafParser(override val block: Block) : AbstractBlockParser() {
            override fun tryContinue(parserState: ParserState) = BlockContinue.none()
            override fun addLine(line: SourceLine) {
                (block as? HtmlBlock)?.literal = line.content.toString()
            }
        }
        val factory = object : BlockParserFactory {
            override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
                val line = state.line.content.toString()
                val atRoot = matchedBlockParser.matchedBlockParser.block is Document
                return when {
                    // Another type of block, or other content, directly after a list
                    line == "@@" ->
                        BlockStart.of(arrayOf(LeafParser(if (atRoot) Heading(4) else ThematicBreak()))).atIndex(2)
                    line == "@x" ->
                        BlockStart.of(arrayOf(LeafParser(HtmlBlock()))).atIndex(if (atRoot) 1 else 0)
                    line == "@y" ->
                        BlockStart.of(arrayOf(LeafParser(HtmlBlock()))).atColumn(if (atRoot) 1 else 0)
                    line == "^^" && state.activeBlockParser.block is Paragraph ->
                        BlockStart.of(arrayOf(LeafParser(Heading(6)))).atIndex(2).replaceParagraphLines(1)
                    line == "%%" ->
                        BlockStart.of(arrayOf(LeafParser(ThematicBreak()), LeafParser(Heading(5)))).atIndex(2)
                    else -> BlockStart.none()
                }
            }
        }
        val texts = arrayOf("a\nb\n^^\nc\n%%\nd\n\n%%\n%%\n", "- a\n@@\n\nb\n", "- a\n@x\n\nb\n", "- a\n@y\n\nb\n")
        check(*texts, parsers = listOf(parser { customBlockParserFactory(factory) }))
    }

    @Test
    fun sourceSpanSettings() {
        val text = "# a\n\n- b\n- *c*\n\nd|e\n-|-\n"
        for (setting in IncludeSourceSpans.entries) {
            // Without definitions, so the checker doesn't need the source spans
            val parser = Parser.builder().extensions(ALL_EXTENSIONS).includeSourceSpans(setting).build()
            assertTrue(checkStream(parser, text.map { it.toString() }))
        }
    }

    @Test
    fun finishedAsSoonAsPossible() {
        // For each line, how many nodes it finishes
        fun assertFinished(expected: List<Int>, vararg lines: String) {
            val stream = extended.openStream()
            assertEquals(expected, lines.map { stream.append(it).finished.size }, lines.joinToString(""))
        }
        assertFinished(listOf(0, 1, 0, 1), "a\n", "\n", "b\n", "# c\n")
        assertFinished(listOf(0, 0, 1), "- a\n", "\n", "b\n")
        assertFinished(listOf(0, 0, 1), "```\n", "a\n", "```\n")
        assertFinished(listOf(0, 0, 0, 1), "a|b\n", "-|-\n", "c|d\n", "\n")
        assertFinished(listOf(0, 0, 0, 2), "[a]: /u\n", "b\n", "===\n", "\n")
        // Not by an incomplete line
        assertFinished(listOf(0, 0, 0, 1), "a\n", "#", " ", "b\n")
        assertFinished(listOf(0, 0, 0), "a\n", "#", "tag\n")
        // Not by a line break that may be half of \r\n
        assertFinished(listOf(0, 0, 1), "a\r\n", "\r", "\n")
    }

    @Test
    fun lateDefinitionsOnlyApplyToTailAndLaterNodes() {
        val text = "[a] [^1]\n\n[a] [^1]\n[a]: /no\n\n[a]: /u\n\n[^1]: x\n\n[a] [^1]\n"
        for (chunks in listOf(listOf(text), text.map { it.toString() }, listOf(text.take(40), text.drop(40)))) {
            val stream = extended.openStream()
            val updates = chunks.map { stream.append(it) }
            val nodes = updates.flatMap { it.finished } + updates.last().tail
            val links = nodes.filterIsInstance<Paragraph>().map { it.children().any { child -> child is Link } }
            assertEquals(listOf(false, false, true), links)
        }

        val stream = plain.openStream()
        val heading = stream.append("# [a]\n[a]: /u").tail.first()
        assertIs<Link>(heading.firstChild, "The definition applies to the whole tail")
    }

    @Test
    fun firstDefinitionWins() {
        val stream = plain.openStream()
        stream.append("[a]: /first\n\n")
        val link = assertIs<Link>(stream.append("[a]: /second\n\n[a]").tail.single().firstChild)
        assertEquals("/first", link.destination)
    }

    @Test
    fun linkProcessorSeesUndefinedReferences() {
        val labels = mutableListOf<String?>()
        val parser = parser {
            linkProcessor(object : LinkProcessor {
                override fun process(linkInfo: LinkInfo, scanner: Scanner, context: InlineParserContext): LinkResult? {
                    labels += linkInfo.text(scanner)
                    return LinkResult.replaceWith(Link("/resolved", null), linkInfo.afterTextBracket())
                }
            })
        }
        val update = parser.openStream().append("[a]\n\n[b]")
        assertEquals(listOf<String?>("a", "b"), labels)
        for (node in update.finished + update.tail) {
            assertEquals("/resolved", assertIs<Link>(node.firstChild).destination)
        }
    }

    @Test
    fun postProcessorsSeeFinishedNodesOnce() {
        val seen = mutableListOf<List<String>>()
        val parser = Parser.builder().postProcessor(object : PostProcessor {
            override fun process(node: Node): Node {
                seen += node.children().map { (it.firstChild as Text).literal }.toList()
                // The result may be another node
                return Document().also { result ->
                    node.children().toList().forEach { result.appendChild(it) }
                    if (result.firstChild != null) result.appendChild(ThematicBreak())
                }
            }
        }).build()

        val stream = parser.openStream()
        val first = stream.append("a\n\nb")
        assertEquals(listOf(listOf("a"), listOf("b")), seen)
        assertEquals(listOf(2, 2), listOf(first.finished.size, first.tail.size))
        seen.clear()
        stream.append("c\n\nd")
        assertEquals(listOf(listOf("bc"), listOf("d")), seen)
    }

    @Test
    fun streamsAreIndependent() {
        val a = extended.openStream()
        val b = extended.openStream()
        a.append("[a]: /u\n\n")
        assertIs<Text>(b.append("[a]").tail.single().firstChild)
        assertIs<Link>(a.append("[a]").tail.single().firstChild)
        assertIs<YamlFrontMatterBlock>(extended.openStream().append("---\na: b\n---\n").finished.single())
    }

    @Test
    fun nodesCanBeAddedToDocument() {
        val stream = plain.openStream()
        val document = Document()
        listOf("# a\n", "\n- b\n", "- c\n\nd", "\n\n").forEach { chunk ->
            stream.append(chunk).finished.forEach { document.appendChild(it) }
        }
        assertEquals(dump(plain.parse("# a\n\n- b\n- c\n\nd\n\n")), dump(document))
    }

    @Test
    fun randomDocuments() = checkRandomDocuments(plain, seed = 1)

    @Test
    fun randomDocumentsWithExtensions() = checkRandomDocuments(extended, seed = 2)

    @Test
    fun randomDocumentsWithLowLimits() = checkRandomDocuments(limited, seed = 3)

    private fun checkRandomDocuments(parser: Parser, seed: Int) {
        val random = Random(seed)
        val completed = (1..RANDOM_DOCUMENTS).count {
            val text = buildString {
                if (random.nextInt(8) == 0) append("---\na: b\n")
                if (random.nextInt(2) == 0) append("[a]: /u\n\n[^1]: x\n\n")
                repeat(random.nextInt(3, 14)) { append(FRAGMENTS.random(random)) }
            }
            checkStream(parser, text.randomChunks(random, maxLength = 9))
        }
        assertTrue(completed > RANDOM_DOCUMENTS / 2, "Only $completed documents without late definitions")
    }

    private fun check(vararg texts: String, parsers: List<Parser> = listOf(plain, extended, limited)) {
        val random = Random(1)
        for (parser in parsers) {
            for (text in texts) {
                assertTrue(checkStream(parser, text.map { it.toString() }), "Late definition in ${show(text)}")
                repeat(5) { checkStream(parser, text.randomChunks(random, maxLength = 20)) }
                checkStream(parser, listOf(text))
            }
        }
    }

    private fun parser(
        extensions: List<Extension> = emptyList(),
        configure: Parser.Builder.() -> Unit = {}
    ): Parser = Parser.builder().extensions(extensions)
        .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).apply(configure).build()

    private companion object {
        const val RANDOM_DOCUMENTS = 2_000

        val FRAGMENTS = listOf(
            "\n", "\n", "\n", "\n\n", "\n\n", "\r\n", "\r", "  \n", "\\\n", " ", "    ", "\t", "\n    ", "\n  ",
            "a", "foo ", "bar", "é", "\uD83D\uDE00", "*", "**", "_", "`", "``", "\\", "&amp;", "&", "!", ":", "\"", "'",
            "# ", "#", "- ", "\n- ", "\n  - ", "+ ", "1. ", "\n2) ", "> ", "\n> ", "\n> - ", ">", "---", "\n---\n", "===",
            "\n===\n", "***\n", "```", "\n```\n", "~~~\n", "<div>\n", "</div>", "<b>", "<!--", "-->", "<?", "?>",
            "[a]", "[b][a]", "![a](b)", "[", "]", "(", ")", "[a]: /u 't'\n", "[b]:\n/v\n", "\n[c]: /w\n'long\ntitle'\n", "'t'\n",
            "|", "a|b", "\na|b\n-|-\n", "|---|", "-|-\n", "c|d\n", "\\|", "[^1]", "\n[^1]: x\n", "[^2]: y\n", "^[z]",
            "> [!NOTE]\n", "\n> [!TIP] t\n", "[!NOTE]", "- [ ] ", "- [x] b\n", "~~", "~", "++", "{width=1}", "$$", "\n$$\n",
            "\\[", "\n\\]", "\\(x\\)", "$", "http://x.io", "www.x.io", "a@b.co",
        )
    }
}
