package org.commonmark.ext.gfm.alerts.internal

import org.commonmark.ext.gfm.alerts.Alert
import org.commonmark.ext.gfm.alerts.AlertTitle
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import kotlin.reflect.KClass

internal abstract class AlertNodeRenderer : NodeRenderer {
    override val nodeTypes: Set<KClass<out Node>>
        get() = setOf(Alert::class)

    override fun render(node: Node) {
        renderAlert(node as Alert)
    }

    protected abstract fun renderAlert(alert: Alert)

    /**
     * Renders the children of a parent node, excluding [AlertTitle] nodes, which are rendered separately.
     */
    protected fun renderChildren(parent: Node) {
        var node = parent.firstChild
        while (node != null) {
            val next = node.next
            if (node !is AlertTitle) {
                renderNode(node)
            }
            node = next
        }
    }

    /**
     * Renders a single node with the renderer's context.
     */
    protected abstract fun renderNode(node: Node)
}

internal fun Map<String, String>.defaultTitle(alert: Alert): String {
    return this[alert.type] ?: throw IllegalStateException("Unknown alert type: ${alert.type}")
}
