package org.commonmark.ext.latex

import org.commonmark.ext.latex.block.LatexBlockParserFactory
import org.commonmark.ext.latex.block.LatexBlockTextRenderer
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.renderer.markdown.MarkdownNodeRendererFactory
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentRenderer

/**
 * Parses LaTeX formulas, and renders them with their delimiters.
 *
 * To render [LatexNode] or [org.commonmark.ext.latex.block.LatexBlock] differently, add your own `nodeRendererFactory`
 * to the renderer builder before calling `extensions`, because the first renderer for a node type wins.
 */
class LatexExtension : Parser.ParserExtension, TextContentRenderer.TextContentRendererExtension,
    HtmlRenderer.HtmlRendererExtension, MarkdownRenderer.MarkdownRendererExtension {

    override fun extend(parserBuilder: Parser.Builder) {
        // Add the block parser first (higher priority)
        parserBuilder.customBlockParserFactory(LatexBlockParserFactory())
        // Then add the inline parser
        parserBuilder.customInlineContentParserFactory(LatexInlineContentParser.Factory())
    }

    override fun extend(rendererBuilder: TextContentRenderer.Builder) {
        rendererBuilder.nodeRendererFactory { LatexTextNodeRenderer(it) }

        rendererBuilder.nodeRendererFactory { LatexBlockTextRenderer(it) }
    }

    override fun extend(rendererBuilder: HtmlRenderer.Builder) {
        rendererBuilder.nodeRendererFactory { LatexHtmlNodeRenderer(it) }
    }

    override fun extend(rendererBuilder: MarkdownRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : MarkdownNodeRendererFactory {
            override fun create(context: MarkdownNodeRendererContext): NodeRenderer {
                return LatexMarkdownNodeRenderer(context)
            }

            // So that a literal $ or [ in text is escaped and doesn't turn into a formula
            override val specialCharacters: Set<Char>
                get() = setOf('$', '[')
        })
    }

    companion object {
        fun create(): LatexExtension {
            return LatexExtension()
        }
    }
}
