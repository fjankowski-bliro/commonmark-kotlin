package org.commonmark.ext.front.matter

import org.commonmark.ext.front.matter.parser.RawContentParser
import org.commonmark.ext.front.matter.parser.YamlSubsetParser
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.CustomNode
import org.commonmark.node.Node

class YamlFrontMatterVisitor : AbstractVisitor() {
    /**
     * The YAML front matter metadata, if the document has front matter and the extension uses [YamlSubsetParser]
     * (default), otherwise empty.
     */
    val data = LinkedHashMap<String?, List<String>>()

    /**
     * The raw content of the front matter, if the document has front matter and the extension uses [RawContentParser]
     * or the ending separator is missing, otherwise empty.
     */
    var rawContent: String = ""
        private set

    /**
     * Whether the document has front matter with content.
     */
    var isFrontMatterPresent: Boolean = false
        private set

    override fun visit(customNode: CustomNode) {
        if (customNode is YamlFrontMatterNode) {
            data.put(customNode.key, customNode.values)
            isFrontMatterPresent = true
        } else if (customNode is YamlFrontMatterRawContent) {
            rawContent = customNode.content
            isFrontMatterPresent = true
        } else {
            super.visit(customNode)
        }
    }

    companion object {
        /**
         * Reads the YAML front matter metadata, see [data].
         */
        fun readData(document: Node): Map<String?, List<String>> {
            return YamlFrontMatterVisitor().also { document.accept(it) }.data
        }

        /**
         * Reads the raw content of the front matter, see [rawContent].
         */
        fun readRawContent(document: Node): String {
            return YamlFrontMatterVisitor().also { document.accept(it) }.rawContent
        }
    }
}
