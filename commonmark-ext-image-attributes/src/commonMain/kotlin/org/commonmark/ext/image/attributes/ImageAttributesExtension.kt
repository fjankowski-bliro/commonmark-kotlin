package org.commonmark.ext.image.attributes

import org.commonmark.Extension
import org.commonmark.ext.image.attributes.internal.ImageAttributesAttributeProvider
import org.commonmark.ext.image.attributes.internal.ImageAttributesDelimiterProcessor
import org.commonmark.ext.image.attributes.internal.ImageAttributesMarkdownNodeRenderer
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.renderer.markdown.MarkdownNodeRendererFactory
import org.commonmark.renderer.markdown.MarkdownRenderer

/**
 * Extension for adding attributes to image nodes.
 *
 *
 * Create it with [.create] and then configure it on the builders
 * ([Parser.Builder.extensions],
 * [HtmlRenderer.Builder.extensions], [MarkdownRenderer.Builder.extensions]).
 *
 *
 * @since 0.15.0
 */
class ImageAttributesExtension private constructor() : Parser.ParserExtension,
    HtmlRenderer.HtmlRendererExtension, MarkdownRenderer.MarkdownRendererExtension {
    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customDelimiterProcessor(ImageAttributesDelimiterProcessor())
    }

    override fun extend(rendererBuilder: HtmlRenderer.Builder) {
        rendererBuilder.attributeProviderFactory { ImageAttributesAttributeProvider() }
    }

    override fun extend(rendererBuilder: MarkdownRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : MarkdownNodeRendererFactory {
            override fun create(context: MarkdownNodeRendererContext): NodeRenderer {
                return ImageAttributesMarkdownNodeRenderer(context)
            }

            // So that a literal { after an image is escaped and doesn't turn into attributes
            override val specialCharacters: Set<Char>
                get() = setOf('{')
        })
    }

    companion object {
        fun create(): Extension {
            return ImageAttributesExtension()
        }
    }
}
