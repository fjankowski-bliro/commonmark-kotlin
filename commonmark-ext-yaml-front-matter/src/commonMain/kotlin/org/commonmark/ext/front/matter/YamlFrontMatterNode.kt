package org.commonmark.ext.front.matter

import org.commonmark.node.CustomNode

class YamlFrontMatterNode(var key: String, var values: List<String>) : CustomNode() {
    /** The [values] as they were in the source. */
    internal var sourceValues: List<SourceValue> = emptyList()

    /** Whether the source had a list, so that one with a single item stays a list. */
    internal var isList = false

    /** [isPlain] is false if it was a string, i.e. it had quotes or was a literal. */
    internal class SourceValue(val value: String, val isPlain: Boolean)
}
