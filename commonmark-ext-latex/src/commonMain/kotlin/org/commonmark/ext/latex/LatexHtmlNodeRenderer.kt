package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlock
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlNodeRendererContext
import kotlin.reflect.KClass

/** Writes formulas with their delimiters, for KaTeX or MathJax to pick up. */
class LatexHtmlNodeRenderer(private val context: HtmlNodeRendererContext) : NodeRenderer {

    override val nodeTypes: Set<KClass<out Node>> = setOf(LatexNode::class, LatexBlock::class)

    override fun render(node: Node) {
        val html = context.writer
        if (node is LatexNode) {
            html.text(node.openingDelimiter + node.latex + node.closingDelimiter)
        } else if (node is LatexBlock) {
            html.line()
            html.tag("p", context.extendAttributes(node, "p", mutableMapOf()))
            html.text(node.openingDelimiter + node.latex + node.closingDelimiter)
            html.tag("/p")
            html.line()
        }
    }
}
