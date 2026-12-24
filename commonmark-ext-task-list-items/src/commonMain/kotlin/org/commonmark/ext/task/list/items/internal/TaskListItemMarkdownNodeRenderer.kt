package org.commonmark.ext.task.list.items.internal

import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import kotlin.reflect.KClass

internal class TaskListItemMarkdownNodeRenderer(private val context: MarkdownNodeRendererContext) : NodeRenderer {
    private val writer = context.writer

    override val nodeTypes: Set<KClass<out Node>>
        get() = setOf(TaskListItemMarker::class)

    override fun render(node: Node) {
        if (node is TaskListItemMarker) {
            writer.raw(if (node.isChecked) "[x] " else "[ ] ")
            renderChildren(node)
        }
    }

    private fun renderChildren(parent: Node) {
        var node = parent.firstChild
        while (node != null) {
            val next = node.next
            context.render(node)
            node = next
        }
    }
}
