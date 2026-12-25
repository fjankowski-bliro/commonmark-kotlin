package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlock
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlNodeRendererContext
import org.commonmark.renderer.html.HtmlNodeRendererFactory
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class LatexExtensionTest {
    private val extensions = listOf(LatexExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = TextContentRenderer.builder().extensions(extensions).build()

    // Inline formulas

    @Test
    fun inlineParenthesesKeepTheirDelimiters() {
        assertRendered("a \\(x\\) b", "a \\(x\\) b")
        assertRendered("a \\(\\frac{1}{2}\\) b", "a \\(\\frac{1}{2}\\) b")
    }

    @Test
    fun inlineDollarsKeepTheirDelimiters() {
        assertRendered("a \$x\$ b", "a \$x\$ b")
    }

    @Test
    fun unclosedInlineFormulaIsText() {
        assertRendered("a \\(x b", "a (x b")
    }

    @Test
    fun otherBackslashEscapesStillWork() {
        assertRendered("a \\* b", "a * b")
    }

    // Block formulas

    @Test
    fun markersOnTheirOwnLines() {
        assertBlocks("$DD\nx\n$DD\nafter", "latex[x] p")
        assertBlocks("\\[\nx\n\\]\nafter", "latex[x] p")
    }

    @Test
    fun singleLineBlock() {
        assertBlocks("${DD}x$DD\nafter", "latex[x] p")
    }

    @Test
    fun endMarkerAtTheEndOfALaterLineClosesTheBlock() {
        assertBlocks("$DD\nx $DD\nafter", "latex[x] p")
        assertBlocks("${DD}x\ny$DD\nafter", "latex[x\ny] p")
        assertBlocks("$DD\nx\ny $DD  \n\nafter", "latex[x\ny] p")
        assertBlocks("\\[\nx \\]\nafter", "latex[x] p")
    }

    @Test
    fun escapedEndMarkerIsContent() {
        assertBlocks("$DD\ncost \\$DD\nb\n$DD\nafter", "latex[cost \\$DD\nb] p")
        assertBlocks("\\[\na \\\\]\nb\n\\]\nafter", "latex[a \\\\]\nb] p")
    }

    @Test
    fun endMarkerInTheMiddleOfALineIsContent() {
        assertBlocks("$DD\nx $DD y\nz\n$DD\nafter", "latex[x $DD y\nz] p")
    }

    @Test
    fun punctuationAfterTheEndMarkerBelongsToTheFormula() {
        assertBlocks("${DD}a\nb$DD.\n\n# c", "latex[a\nb.] Heading")
        assertBlocks("$DD\\begin{a}\nx\n\\end{a}$DD,\nafter", "latex[\\begin{a}\nx\n\\end{a},] p")
        assertBlocks("\\[x = 1\n+ 2\\]. \n\nafter", "latex[x = 1\n+ 2.] p")
        assertBlocks("> $DD\n> x $DD;\n> after", "quote(latex[x;] p)")
        // Escaped, not at the end, or two markers
        assertBlocks("$DD\nx\\$DD.\n$DD\nafter", "latex[x\\$DD.] p")
        assertBlocks("$DD\nx$DD.y\n$DD\nafter", "latex[x$DD.y] p")
        assertBlocks("$DD\nx $DD$DD.\n$DD\nafter", "latex[x $DD$DD.] p")
    }

    @Test
    fun unclosedBlockRunsToTheEnd() {
        assertBlocks("$DD\nx", "latex[x]")
    }

    @Test
    fun blockInterruptsParagraph() {
        assertBlocks("a\n$DD\nx\n$DD", "p latex[x]")
    }

    @Test
    fun blockInBlockQuote() {
        assertBlocks("> $DD\n> x\n> $DD\n> after", "quote(latex[x] p)")
        assertBlocks("> ${DD}x$DD", "quote(latex[x])")
        assertBlocks("> \\[\n> x\n> \\]\n> after", "quote(latex[x] p)")
        assertBlocks("> $DD\n> x $DD\n> after", "quote(latex[x] p)")
    }

    @Test
    fun blockInListItem() {
        assertBlocks("- $DD\n  x\n  $DD\n  after", "ul(li(latex[x] p))")
        assertBlocks("- a\n\n  $DD\n  x\n  $DD", "ul(li(p latex[x]))")
        assertBlocks("1. \\[\n   x\n   \\]", "ol(li(latex[x]))")
    }

    @Test
    fun blockInNestedContainers() {
        assertBlocks("> - $DD\n>   x\n>   $DD\n>   after", "quote(ul(li(latex[x] p)))")
    }

    @Test
    fun overlappingMarkersDoNotCloseTheBlock() {
        assertBlocks("$DD\$", "latex[\$]")
        assertBlocks("$DD\$\nx\n$DD\nafter", "latex[\$\nx] p")
        assertBlocks("> $DD\$", "quote(latex[\$])")
        assertBlocks("- $DD\$", "ul(li(latex[\$]))")
        assertBlocks("\\[]", "latex[]]")
        assertBlocks("$DD$DD\nafter", "latex[] p")
        assertBlocks("\\[\\]\nafter", "latex[] p")
    }

    @Test
    fun formulaFollowedByTextIsNotABlock() {
        assertBlocks("${DD}x$DD is short.\n\nafter", "p p")
        assertBlocks("\\[x\\] text\n\nafter", "p p")
        assertHtml("${DD}x$DD is short.", "<p>${DD}x$DD is short.</p>\n")
        assertHtml("${DD}a_b_ c$DD is short.", "<p>${DD}a_b_ c$DD is short.</p>\n")
        assertRendered("\\[x\\] text", "[x] text")
    }

    @Test
    fun textAfterTheEndMarkerIsNotDropped() {
        assertBlocks("$DD\nx\n$DD where x is\nshort.\n\n# b\n\nc", "latex[x] p Heading p")
        assertBlocks("\\[\nx\n\\].\n\nafter", "latex[x] p p")
        assertBlocks("$DD\nx\n$DD (1)\n\nb\n\n$DD\ny\n$DD\n\nc", "latex[x] p p latex[y] p")
        assertBlocks("> - $DD\n>   x\n>   $DD text\n>\n>   after", "quote(ul(li(latex[x] p p)))")
        assertBlocks("$DD\nx\n$DD$DD  \nafter", "latex[x\n$DD] p")
        assertBlocks("$DD\nx\n$DD ${DD}y$DD is\n\n# b", "latex[x] p Heading")
        assertBlocks("$DD\nx\n$DD ${DD}y$DD\nafter", "latex[x] latex[y] p")
        assertBlocks("> $DD\n> x\n\n$DD y\n$DD\nafter", "quote(latex[x]) latex[y] p")
        assertHtml("$DD\nx\n$DD where \$x\$ is", "<p>${DD}x$DD</p>\n<p>where \$x\$ is</p>\n")
    }

    @Test
    fun textAfterTheEndMarkerAtTheNestingLimit() {
        val html = HtmlRenderer.builder().extensions(extensions).build()
        for (quotes in 0..2) {
            // The formula is the last block that can be opened
            val parser = Parser.builder().extensions(extensions).maxOpenBlockParsers(quotes + 1).build()
            val prefix = "> ".repeat(quotes)
            assertEquals(
                "<blockquote>\n".repeat(quotes) + "<p>\\[x\\]</p>\n<p>after</p>\n" + "</blockquote>\n".repeat(quotes),
                html.render(parser.parse("$prefix\\[\n${prefix}x\n$prefix\\] after"))
            )
        }
    }

    @Test
    fun sourceSpansIncludeTheEndMarkerButNotTheTextAfterIt() {
        val parser = Parser.builder().extensions(extensions).includeSourceSpans(IncludeSourceSpans.BLOCKS).build()
        val quote = parser.parse("> $DD\n> x\n> $DD where").firstChild!!
        fun spans(node: Node?) = node!!.sourceSpans.map { listOf(it.lineIndex, it.columnIndex, it.length) }
        assertEquals(listOf(listOf(0, 2, 2), listOf(1, 2, 1), listOf(2, 2, 2)), spans(quote.firstChild))
        assertEquals(listOf(listOf(2, 5, 5)), spans(quote.lastChild))
    }

    @Test
    fun indentedMarkerIsCode() {
        assertBlocks("    $DD\n    x", "IndentedCodeBlock")
        assertBlocks("a\n    $DD", "p")
        assertBlocks("   $DD\nx\n$DD", "latex[x]")
    }

    @Test
    fun dollarAmountsAreText() {
        for (text in listOf(
            "costs \$5 and I paid \$10", "a \$ x\$ b", "a \$x \$ b", "a \$x\$1 b", "a $DD b", "a ${DD}x\$ b",
        )) {
            assertHtml(text, "<p>$text</p>\n")
        }
        assertEquals(null, parse("costs \$5 and I paid \$10").firstChild?.firstChild?.next)
        assertHtml("a \\\$x\$ b", "<p>a \$x\$ b</p>\n")
        assertBlocks("\$a\\\$b\$", "p")
    }

    @Test
    fun manyUnclosedOpenersAreFast() {
        for (opener in listOf("\\(a ", "\$a ", "\$a \$a ", "${DD}a ", "\\[a ")) {
            parse("x " + opener.repeat(100_000))
        }
    }

    @Test
    fun openerAfterAFailedOneStillCloses() {
        assertHtml("\\(a\n\n\\(b\\)", "<p>(a</p>\n<p>\\(b\\)</p>\n")
        assertHtml("\$a \$b\$", "<p>\$a \$b\$</p>\n")
        assertEquals("p", describeChildren(parse("\$a \$b\$")))
    }

    // HTML

    @Test
    fun htmlKeepsDelimitersAndEscapes() {
        assertHtml("a \$x<y\$ b", "<p>a \$x&lt;y\$ b</p>\n")
        assertHtml("a \\(a_1 & b_2\\) b", "<p>a \\(a_1 &amp; b_2\\) b</p>\n")
        assertHtml("$DD\na_1 < b_2 & c\n$DD", "<p>${DD}a_1 &lt; b_2 &amp; c$DD</p>\n")
        assertHtml("\\[x\ny\\]", "<p>\\[x\ny\\]</p>\n")
        assertHtml("- \\[x\\]", "<ul>\n<li>\n<p>\\[x\\]</p>\n</li>\n</ul>\n")
    }

    @Test
    fun textOfFormulasFollowsTheLineBreakRendering() {
        val document = parse("a \$x\ny\$\n\n$DD\nx\ny\n$DD\n\n\\[z\\]\n\nb")
        for ((lineBreakRendering, expected) in listOf(
            LineBreakRendering.STRIP to "a \$x y\$ ${DD}x y$DD \\[z\\] b",
            LineBreakRendering.COMPACT to "a \$x\ny\$\n${DD}x\ny$DD\n\\[z\\]\nb",
            LineBreakRendering.SEPARATE_BLOCKS to "a \$x\ny\$\n\n${DD}x\ny$DD\n\n\\[z\\]\n\nb",
        )) {
            val renderer = TextContentRenderer.builder().lineBreakRendering(lineBreakRendering).extensions(extensions).build()
            assertEquals(expected, renderer.render(document))
        }
    }

    // Markdown

    @Test
    fun markdownRoundTrip() {
        for (source in listOf(
            "a \$x_1 < *y*\$ b\n",
            "a \\(a_1 & [b]\\) b\n",
            "a ${DD}x_1$DD b\n",
            "a \\(x\ny\\) b\n",
            "> a \$x\n> y\$\n",
            "- a \\(x\n  y\\)\n",
            "$DD\na_1 < b & *c*\n\nd\n$DD\n",
            "\\[\nx\ny\n\\]\n\ntext\n",
            "> $DD\n> x\n> > y\n> $DD\n",
            "- $DD\n  x\n  - y\n  $DD\n",
            "> 1. \\[\n>    x\n>    \\]\n",
            "$DD\n$DD\n",
            "$DD\n\$\n$DD\n",
            "$DD\nx $DD$DD\n",
            "costs \\\$5 and \\\$x\\\$\n",
        )) {
            assertEquals(source, markdown(source))
        }
    }

    @Test
    fun markdownOfTextInBracketsIsNotAFormula() {
        val html = HtmlRenderer.builder().extensions(extensions).build()
        for (source in listOf(
            "[TODO]", "[note\n\n# Title\n\ntext", "a\n[b\n\nc", "- [draft", "> [a]\n> [b] c", "*[a]*", "[a](b)", "a [b]",
        )) {
            assertHtml(markdown(source), html.render(parse(source)))
        }
        assertEquals("&#91;a\\] \\[b\\]\n", markdown("[a] [b]"))
    }

    @Test
    fun markdownOfFormulaOnOpeningLineParsesToTheSameFormula() {
        assertBlocks("$DD x $DD", "latex[x]")
        assertEquals("$DD\nx\n$DD\n", markdown("$DD x $DD"))
        assertEquals("# a \$x y\$\n", markdown("a \$x\ny\$\n==="))
        assertEquals("# a \$x y\$\n", markdown("a \$x % c\n% d\ny\$\n==="))
        assertEquals("# a \$\\alpha b\$\n", markdown("a \$\\alpha% c\nb\$\n==="))
        assertEquals("# a \$5\\% y \\\\ z\$\n", markdown("a \$5\\%\ny \\\\% c\n z\$\n==="))
        assertEquals("# a \$x y\$\n", markdown("a \$x\n" + "% c\n".repeat(5_000) + "y\$\n==="))
    }

    @Test
    fun manyPercentSignsInAHeadingAreFast() {
        val percentSigns = "%".repeat(100_000)
        // Generous, because it takes much longer if each percent sign is tried as the start of a comment
        val time = measureTime {
            assertEquals("# a\$x ${percentSigns}y\$\n", markdown("a\$x\n${percentSigns}y\$\n==="))
        }
        assertTrue(time < 10.seconds, "Took $time")
    }

    @Test
    fun markdownOfInlineFormulaDoesNotStartABlock() {
        for (line in listOf("- y", "+ y", "# y", "> y", "1. y", "% c", "---", "===", "$DD y", "```")) {
            val source = "> a \\(x\n>     $line\n> z\\) b\n"
            assertBlocks(source, "quote(p)")
            assertEquals(source, markdown(source))
        }
    }

    @Test
    fun customRendererAddedBeforeTheExtensionWins() {
        val factory = object : HtmlNodeRendererFactory {
            override fun create(context: HtmlNodeRendererContext) = object : NodeRenderer {
                override val nodeTypes: Set<KClass<out Node>> = setOf(LatexNode::class)
                override fun render(node: Node) = context.writer.raw("<math>${(node as LatexNode).latex}</math>")
            }
        }
        val renderer = HtmlRenderer.builder().nodeRendererFactory(factory).extensions(extensions).build()
        assertEquals("<p>a <math>x</math> b</p>\n", renderer.render(parse("a \$x\$ b")))
    }

    private fun markdown(source: String): String =
        MarkdownRenderer.builder().extensions(extensions).build().render(parse(source))

    private fun assertHtml(source: String, expected: String) {
        assertEquals(expected, HtmlRenderer.builder().extensions(extensions).build().render(parse(source)))
    }

    private fun parse(source: String): Node = parser.parse(source)

    private fun assertRendered(source: String, expected: String) {
        assertEquals(expected, renderer.render(parse(source)))
    }

    /** Compares the block structure, e.g. `quote(latex[x] p)` for a block quote with a formula and a paragraph. */
    private fun assertBlocks(source: String, expected: String) {
        assertEquals(expected, describeChildren(parse(source)))
    }

    private fun describeChildren(parent: Node): String =
        generateSequence(parent.firstChild) { it.next }.joinToString(" ") { describe(it) }

    private fun describe(node: Node): String = when (node) {
        is LatexBlock -> "latex[${node.latex}]"
        is Paragraph -> "p"
        is BlockQuote -> "quote(${describeChildren(node)})"
        is BulletList -> "ul(${describeChildren(node)})"
        is OrderedList -> "ol(${describeChildren(node)})"
        is ListItem -> "li(${describeChildren(node)})"
        else -> node::class.simpleName.orEmpty()
    }

    private companion object {
        /** The `$$` marker, as a constant because `$` starts a template in Kotlin strings. */
        const val DD = "\$\$"
    }
}
