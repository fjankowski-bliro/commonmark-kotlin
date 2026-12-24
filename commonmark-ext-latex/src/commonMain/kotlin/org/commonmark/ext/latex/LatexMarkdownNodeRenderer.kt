package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlock
import org.commonmark.node.Heading
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import kotlin.reflect.KClass

class LatexMarkdownNodeRenderer(context: MarkdownNodeRendererContext) : NodeRenderer {

    private val writer = context.writer

    // Lines starting with a letter never start a block
    private val blockStartLine = Regex("\n(?![A-Za-z])")

    // Escapes are matched too, so that `\%` isn't taken for a comment
    private val escapeOrComment = Regex("\\\\.| *%.*(?=\n)")
    private val lineBreaks = Regex("\n+")

    override val nodeTypes: Set<KClass<out Node>> = setOf(LatexNode::class, LatexBlock::class)

    override fun render(node: Node) {
        if (node is LatexNode) {
            val formula = node.openingDelimiter + node.latex + node.closingDelimiter
            // A heading has to stay on one line. A comment would then hide the rest of the formula, so leave it out.
            val inHeading = generateSequence(node.getParent1()) { it.getParent1() }.any { it is Heading }
            // Indented lines can't start a list, heading or other block. The parser removes the indentation again.
            writeLines(
                if (inHeading) {
                    formula.replace(escapeOrComment) { if (it.value.startsWith('\\')) it.value else "" }
                        .replace(lineBreaks, " ")
                } else {
                    formula.replace(blockStartLine, "\n    ")
                }
            )
        } else if (node is LatexBlock) {
            writer.raw(node.openingDelimiter)
            writer.line()
            if (node.latex.isNotEmpty()) {
                writeLines(node.latex)
                // Content ending with the delimiter (from `x $$$$`) would close the block on its own line
                if (!node.latex.endsWith(node.closingDelimiter)) {
                    writer.line()
                }
            }
            writer.raw(node.closingDelimiter)
            writer.block()
        }
    }

    // Line by line, so that the prefixes of block quotes and list items are written
    private fun writeLines(s: String) {
        s.split('\n').forEachIndexed { i, line ->
            if (i > 0) {
                writer.line()
            }
            writer.raw(line)
        }
    }
}
