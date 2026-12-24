package org.commonmark.ext.gfm.tables

import org.commonmark.Extension
import org.commonmark.ext.gfm.tables.internal.TableBlockParser
import org.commonmark.ext.gfm.tables.internal.TableHtmlNodeRenderer
import org.commonmark.ext.gfm.tables.internal.TableMarkdownNodeRenderer
import org.commonmark.ext.gfm.tables.internal.TableTextContentNodeRenderer
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlNodeRendererContext
import org.commonmark.renderer.html.HtmlNodeRendererFactory
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.renderer.markdown.MarkdownNodeRendererFactory
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentNodeRendererContext
import org.commonmark.renderer.text.TextContentNodeRendererFactory
import org.commonmark.renderer.text.TextContentRenderer

/**
 * Extension for GFM tables using "|" pipes (GitHub Flavored Markdown).
 *
 *
 * Create it with [.create] and then configure it on the builders
 * ([Parser.Builder.extensions],
 * [HtmlRenderer.Builder.extensions]).
 *
 *
 *
 * The parsed tables are turned into [TableBlock] blocks.
 *
 *
 * @see [Tables
](https://github.github.com/gfm/.tables-extension-) */
class TablesExtension private constructor(builder: Builder) : Parser.ParserExtension,
    HtmlRenderer.HtmlRendererExtension,
    TextContentRenderer.TextContentRendererExtension, MarkdownRenderer.MarkdownRendererExtension {
    private val maxCells: Int? = builder.maxCells

    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customBlockParserFactory(TableBlockParser.Factory(maxCells))
    }

    override fun extend(rendererBuilder: HtmlRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : HtmlNodeRendererFactory {
            override fun create(context: HtmlNodeRendererContext): NodeRenderer {
                return TableHtmlNodeRenderer(context)
            }
        })
    }

    override fun extend(rendererBuilder: TextContentRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : TextContentNodeRendererFactory {
            override fun create(context: TextContentNodeRendererContext): NodeRenderer {
                return TableTextContentNodeRenderer(context)
            }
        })
    }

    override fun extend(rendererBuilder: MarkdownRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : MarkdownNodeRendererFactory {
            override fun create(context: MarkdownNodeRendererContext): NodeRenderer {
                return TableMarkdownNodeRenderer(context)
            }

            override val specialCharacters: Set<Char>
                get() = setOf('|')
        })
    }

    class Builder {
        internal var maxCells: Int? = DEFAULT_MAX_CELLS

        /**
         * Set the maximum number of cells that are parsed for a single table; if more cells are present in the source,
         * parsing will throw an [IllegalArgumentException]. This is to guard against malicious input.
         *
         * The default is [DEFAULT_MAX_CELLS]; use `null` for no limit.
         *
         * @return `this`
         */
        fun maxCells(maxCells: Int?): Builder {
            this.maxCells = maxCells
            return this
        }

        /**
         * @return a configured extension
         */
        fun build(): Extension {
            return TablesExtension(this)
        }
    }

    companion object {
        /**
         * The default limit for the maximum number of cells, see [Builder.maxCells].
         */
        const val DEFAULT_MAX_CELLS: Int = 1_000_000

        /**
         * @return the extension with default options
         */
        fun create(): Extension {
            return builder().build()
        }

        /**
         * @return a builder to configure the behavior of the extension
         */
        fun builder(): Builder {
            return Builder()
        }
    }
}
