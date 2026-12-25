package org.commonmark.ext.front.matter

import org.commonmark.Extension
import org.commonmark.ext.front.matter.internal.YamlFrontMatterBlockParser
import org.commonmark.ext.front.matter.internal.YamlFrontMatterMarkdownNodeRenderer
import org.commonmark.ext.front.matter.parser.FrontMatterParser
import org.commonmark.ext.front.matter.parser.RawContentParser
import org.commonmark.ext.front.matter.parser.YamlSubsetParser
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.renderer.markdown.MarkdownNodeRendererFactory
import org.commonmark.renderer.markdown.MarkdownRenderer

/**
 * Extension for YAML-like metadata.
 *
 *
 * Create it with [.create] and then configure it on the builders
 * ([Parser.Builder.extensions],
 * [org.commonmark.renderer.html.HtmlRenderer.Builder.extensions]).
 *
 *
 *
 * By default, the extension parses a subset of YAML with the built-in [YamlSubsetParser]. The parsed metadata is turned
 * into [YamlFrontMatterNode]. You can access the metadata using [YamlFrontMatterVisitor.readData].
 *
 * The subset doesn't include nested keys, comments, or text blocks other than `|`, among others. They are lost or changed
 * when the document is rendered to Markdown. To write front matter back unchanged, use [RawContentParser.Factory].
 *
 * Alternatively, you can create the extension with [RawContentParser.Factory]. It turns the YAML front matter into a
 * [YamlFrontMatterRawContent] node, which stores the entire front matter as a string. You can access the content with
 * [YamlFrontMatterVisitor.readRawContent] to process it with other tools.
 *
 * If the document starts with `---` but has no ending separator, everything after it is kept in a
 * [YamlFrontMatterRawContent] node. It's written back to Markdown unchanged, but not rendered to HTML or text.
 *
 * Implement the [FrontMatterParser] interface and the corresponding factory to parse the front matter with a custom
 * parser.
 */
class YamlFrontMatterExtension private constructor(
    private val frontMatterParserFactory: FrontMatterParser.Factory
) : Parser.ParserExtension, MarkdownRenderer.MarkdownRendererExtension {
    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customBlockParserFactory(YamlFrontMatterBlockParser.Factory(frontMatterParserFactory))
    }

    override fun extend(rendererBuilder: MarkdownRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : MarkdownNodeRendererFactory {
            override fun create(context: MarkdownNodeRendererContext): NodeRenderer {
                return YamlFrontMatterMarkdownNodeRenderer(context)
            }

            override val specialCharacters: Set<Char>
                get() = emptySet()
        })
    }

    companion object {
        fun create(): Extension {
            return create(YamlSubsetParser.Factory())
        }

        /**
         * @param parser creates the parser for the content of the front matter
         */
        fun create(parser: FrontMatterParser.Factory): Extension {
            return YamlFrontMatterExtension(parser)
        }
    }
}
