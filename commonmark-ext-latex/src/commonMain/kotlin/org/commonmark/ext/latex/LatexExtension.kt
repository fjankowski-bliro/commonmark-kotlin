package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlockParserFactory
import org.commonmark.ext.latex.block.LatexBlockTextRenderer
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.text.TextContentNodeRendererContext
import org.commonmark.renderer.text.TextContentNodeRendererFactory
import org.commonmark.renderer.text.TextContentRenderer

class LatexExtension : Parser.ParserExtension, TextContentRenderer.TextContentRendererExtension {

    override fun extend(parserBuilder: Parser.Builder) {
        // Add the block parser first (higher priority)
        parserBuilder.customBlockParserFactory(LatexBlockParserFactory())
        // Then add the inline parser
        parserBuilder.customInlineContentParserFactory(LatexInlineContentParser.Factory())
    }

    override fun extend(rendererBuilder: TextContentRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : TextContentNodeRendererFactory {
            override fun create(context: TextContentNodeRendererContext): NodeRenderer {
                return LatexTextNodeRenderer(context)
            }
        })

        rendererBuilder.nodeRendererFactory(object : TextContentNodeRendererFactory {
            override fun create(context: TextContentNodeRendererContext): NodeRenderer {
                return LatexBlockTextRenderer(context)
            }
        })
    }

    companion object {
        fun create(): LatexExtension {
            return LatexExtension()
        }
    }
}
