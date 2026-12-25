package org.commonmark.ext.gfm.alerts.internal

import org.commonmark.ext.gfm.alerts.Alert
import org.commonmark.ext.gfm.alerts.AlertTitle
import org.commonmark.node.Node
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentNodeRendererContext

internal class AlertTextContentNodeRenderer(
    private val context: TextContentNodeRendererContext,
    private val allowedTypes: Map<String, String>
) : AlertNodeRenderer() {
    private val textContent = context.writer

    override fun renderAlert(alert: Alert) {
        val defaultTitle = allowedTypes.defaultTitle(alert)
        val first = alert.firstChild
        if (first is AlertTitle) {
            renderChildren(first)
        } else {
            textContent.write(defaultTitle)
        }

        if (alert.hasBody()) {
            if (context.lineBreakRendering() == LineBreakRendering.STRIP) {
                textContent.write(": ")
            } else {
                textContent.block()
            }
            renderChildren(alert)
        }

        textContent.block()
    }

    override fun renderNode(node: Node) {
        context.render(node)
    }
}
