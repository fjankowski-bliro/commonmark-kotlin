package org.commonmark.ext.latex

import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentNodeRendererContext
import kotlin.reflect.KClass

class LatexTextNodeRenderer(
    private val context: TextContentNodeRendererContext
) : NodeRenderer {

    override val nodeTypes: Set<KClass<out Node>> = setOf(LatexNode::class)

    override fun render(node: Node) {
        if (node is LatexNode) {
            val writer = context.writer
            // For inline LaTeX rendering, wrap with the node's delimiters: \( and \), or $ and $
            writer.write(node.openingDelimiter)
            if (context.lineBreakRendering() == LineBreakRendering.STRIP) {
                writer.writeStripped(node.latex)
            } else {
                writer.write(node.latex)
            }
            writer.write(node.closingDelimiter)
        }
    }
}
