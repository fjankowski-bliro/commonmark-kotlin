package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlock
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.parser.Parser
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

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

    private fun parse(source: String): Node = assertNotNull(parser.parse(source))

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
