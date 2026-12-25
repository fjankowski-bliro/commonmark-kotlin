package org.commonmark.ext.image.attributes.internal

import org.commonmark.ext.image.attributes.ImageAttributes
import org.commonmark.node.Image
import org.commonmark.node.Node
import org.commonmark.renderer.html.AttributeProvider

internal class ImageAttributesAttributeProvider : AttributeProvider {
    override fun setAttributes(
        node: Node,
        tagName: String,
        attributes: MutableMap<String, String?>
    ) {
        if (node is Image) {
            // Only the children: an image inside the description has its own attributes
            generateSequence(node.firstChild) { it.next }
                .filterIsInstance<ImageAttributes>()
                .forEach { attributes.putAll(it.attributes) }
        }
    }
}
