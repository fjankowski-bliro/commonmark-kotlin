package org.commonmark.ext.front.matter.internal

import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.ext.front.matter.YamlFrontMatterNode
import org.commonmark.ext.front.matter.YamlFrontMatterRawContent
import org.commonmark.node.Node
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import kotlin.reflect.KClass

internal class YamlFrontMatterMarkdownNodeRenderer(context: MarkdownNodeRendererContext) : NodeRenderer {
    private val writer = context.writer

    override val nodeTypes: Set<KClass<out Node>>
        get() = setOf(YamlFrontMatterBlock::class)

    override fun render(node: Node) {
        if (!(node as YamlFrontMatterBlock).hasEndingSeparator) {
            renderWithoutEndingSeparator(node)
            return
        }
        renderLine("---")
        var child = node.firstChild
        while (child != null) {
            when (child) {
                is YamlFrontMatterNode -> renderNode(child)
                is YamlFrontMatterRawContent -> renderContent(child)
            }
            child = child.next
        }
        renderLine("---")
        writer.line()
    }

    private fun renderWithoutEndingSeparator(node: YamlFrontMatterBlock) {
        writer.raw("---")
        (node.firstChild as? YamlFrontMatterRawContent)?.content?.removeSuffix("\n")?.split('\n')?.forEach {
            writer.line()
            writer.raw(it)
        }
        writer.block()
    }

    private fun renderNode(node: YamlFrontMatterNode) {
        val key = node.key
        val values = node.values
        if (values.isEmpty()) {
            renderLine("$key:")
        } else if (values.size == 1) {
            val value = values[0]
            if (value.contains('\n')) {
                renderLine("$key: |")
                value.split('\n').dropLastWhile { it.isEmpty() }.forEach { renderLine("  $it") }
            } else {
                renderLine("$key: ${escapeValue(node, 0)}")
            }
        } else {
            renderLine("$key:")
            values.indices.forEach { renderLine("  - ${escapeValue(node, it)}") }
        }
    }

    private fun renderContent(content: YamlFrontMatterRawContent) {
        content.content.removeSuffix("\n").split('\n').forEach { renderLine(it) }
    }

    private fun renderLine(s: String) {
        writer.raw(s)
        writer.line()
    }

    private fun escapeValue(node: YamlFrontMatterNode, index: Int): String {
        val value = node.values[index]
        // Without quotes in the source, `# a` is a comment, `*a` an alias etc., and quotes would turn them into strings
        val isPlain = node.plainValues.getOrNull(index) == value
        return if (needsQuoting(value) || (!isPlain && hasSpecialMeaning(value))) {
            "'" + value.replace("'", "''") + "'"
        } else {
            value
        }
    }

    private fun hasSpecialMeaning(value: String): Boolean {
        // Would be trimmed
        return value.first() in " \t" ||
                value.last() in " \t" ||
                // A comment, literal, alias, tag etc.
                value.first() in "#|>*&!%@`,?]}" ||
                // Key/value separator
                value.endsWith(":")
    }

    private fun needsQuoting(value: String): Boolean {
        // Deliberately not escaping values which are balanced flow-style arrays/mappings. These are parsed as a plain
        // string, so outputting them as-is results in a valid flow-style array/mapping again.
        val isFlowCollection = (value.startsWith("[") && value.endsWith("]")) ||
                (value.startsWith("{") && value.endsWith("}"))
        if (isFlowCollection) {
            return false
        }

        return value.isEmpty() ||
                // Key/value separator
                value.contains(": ") ||
                // Comment indicator
                value.contains(" #") ||
                // List indicator
                value.startsWith("-") ||
                value.contains("'") ||
                value.contains("\"") ||
                // Unbalanced flow-style list or mapping
                value.startsWith("[") ||
                value.startsWith("{")
    }
}
