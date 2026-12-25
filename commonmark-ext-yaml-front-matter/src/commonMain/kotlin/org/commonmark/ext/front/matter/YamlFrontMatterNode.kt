package org.commonmark.ext.front.matter

import org.commonmark.node.CustomNode

class YamlFrontMatterNode(var key: String, var values: List<String>) : CustomNode() {
    /** For each of the [values], the same value if it had no quotes in the source, otherwise null. */
    internal var plainValues: List<String?> = emptyList()
}
