package org.commonmark.ext.image.attributes.internal

import org.commonmark.ext.image.attributes.ImageAttributes
import org.commonmark.node.Image
import org.commonmark.node.Node
import org.commonmark.node.Nodes
import org.commonmark.node.Text
import org.commonmark.parser.delimiter.DelimiterProcessor
import org.commonmark.parser.delimiter.DelimiterRun

internal class ImageAttributesDelimiterProcessor : DelimiterProcessor {
    override val openingCharacter: Char
        get() = '{'

    override val closingCharacter: Char
        get() = '}'

    override val minLength: Int
        get() = 1

    override fun process(openingRun: DelimiterRun, closingRun: DelimiterRun): Int {
        if (openingRun.length() != 1) {
            return 0
        }

        // Check if the attributes can be applied - if the previous node is an Image, and if all the attributes are in
        // the set of SUPPORTED_ATTRIBUTES
        val opener: Text = openingRun.opener
        val nodeToStyle = opener.previous
        if (nodeToStyle !is Image) {
            return 0
        }

        val toUnlink = ArrayList<Node>()
        val content = StringBuilder()

        for (node in Nodes.between(opener, closingRun.closer)) {
            // Only Text nodes can be used for attributes
            if (node is Text) {
                content.append(node.literal)
                toUnlink.add(node)
            } else {
                // This node type is not supported, so stop here (no need to check any further ones).
                return 0
            }
        }

        val attributesMap = LinkedHashMap<String, String?>()
        val attributes = content.toString()
        for (s in splitLikeJava(attributes, WHITESPACE)) {
            val attribute = splitLikeJava(s, EQUALS)
            if (attribute.size > 1 && SUPPORTED_ATTRIBUTES.contains(attribute[0].lowercase())) {
                attributesMap.put(attribute[0], attribute[1])
            } else {
                // This attribute is not supported, so stop here (no need to check any further ones).
                return 0
            }
        }

        // Unlink the tmp nodes
        for (node in toUnlink) {
            node.unlink()
        }

        if (attributesMap.isNotEmpty()) {
            val imageAttributes = ImageAttributes(attributesMap)

            // The new node is added as a child of the image node to which the attributes apply.
            nodeToStyle.appendChild(imageAttributes)
        }

        return 1
    }

    companion object {
        // Only allow a defined set of attributes to be used.
        private val SUPPORTED_ATTRIBUTES: Set<String> = setOf("width", "height")

        // Java's `\s`. In Kotlin/JS it would include more, such as non-breaking spaces.
        private val WHITESPACE = Regex("[ \\t\\n\\u000B\\f\\r]+")
        private val EQUALS = Regex("=")

        /** Java's `String.split`: without trailing empty strings, unless there is nothing to split. */
        private fun splitLikeJava(s: String, separator: Regex): List<String> {
            val parts = separator.split(s)
            return if (parts.size == 1) parts else parts.dropLastWhile { it.isEmpty() }
        }
    }
}
