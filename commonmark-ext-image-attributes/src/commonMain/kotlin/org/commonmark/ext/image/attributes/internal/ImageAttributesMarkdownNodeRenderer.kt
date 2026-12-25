package org.commonmark.ext.image.attributes.internal

import org.commonmark.ext.image.attributes.ImageAttributes
import org.commonmark.node.Image
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.markdown.CoreMarkdownNodeRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.text.AsciiMatcher
import kotlin.reflect.KClass

/** Renders images with their attributes, which are children of the image but have to be written after it. */
internal class ImageAttributesMarkdownNodeRenderer(private val context: MarkdownNodeRendererContext) : NodeRenderer {
    private val imageRenderer = CoreMarkdownNodeRenderer(context)
    private val escape =
        AsciiMatcher.builder().anyOf("[]<>`*_&\n\r\\").anyOf(context.specialCharacters).build()

    override val nodeTypes: Set<KClass<out Node>> = setOf(Image::class)

    override fun render(node: Node) {
        imageRenderer.render(node)
        generateSequence(node.firstChild) { it.next }.filterIsInstance<ImageAttributes>().forEach { child ->
            context.writer.raw('{')
            context.writer.text(child.attributes.entries.joinToString(" ") { "${it.key}=${it.value}" }, escape)
            context.writer.raw('}')
        }
    }
}
