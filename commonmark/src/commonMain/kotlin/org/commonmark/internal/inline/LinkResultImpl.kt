package org.commonmark.internal.inline

import org.commonmark.node.Node
import org.commonmark.parser.beta.LinkResult
import org.commonmark.parser.beta.Position

internal class LinkResultImpl(val type: Type, val node: Node, val position: Position) :
    LinkResult {
    override fun includeMarker(): LinkResult {
        this.isIncludeMarker = true
        return this
    }

    enum class Type {
        WRAP,
        REPLACE
    }

    var isIncludeMarker: Boolean = false
        private set
}
