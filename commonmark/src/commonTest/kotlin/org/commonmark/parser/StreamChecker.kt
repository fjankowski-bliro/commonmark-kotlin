package org.commonmark.parser

import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.footnotes.FootnoteDefinition
import org.commonmark.ext.footnotes.FootnoteReference
import org.commonmark.ext.footnotes.FootnotesExtension
import org.commonmark.ext.front.matter.YamlFrontMatterExtension
import org.commonmark.ext.front.matter.YamlFrontMatterNode
import org.commonmark.ext.gfm.alerts.Alert
import org.commonmark.ext.gfm.alerts.AlertsExtension
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.image.attributes.ImageAttributes
import org.commonmark.ext.image.attributes.ImageAttributesExtension
import org.commonmark.ext.ins.InsExtension
import org.commonmark.ext.latex.LatexNode
import org.commonmark.ext.latex.LatexExtension
import org.commonmark.ext.latex.block.LatexBlock
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.internal.util.Escaping
import org.commonmark.node.*
import kotlin.random.Random
import kotlin.test.assertEquals

internal val ALL_EXTENSIONS = listOf(
    YamlFrontMatterExtension.create(),
    AutolinkExtension.create(),
    FootnotesExtension.builder().inlineFootnotes(true).build(),
    AlertsExtension.builder().allowCustomTitles(true).build(),
    StrikethroughExtension.create(),
    TablesExtension.create(),
    TaskListItemsExtension.create(),
    ImageAttributesExtension.create(),
    InsExtension.create(),
    LatexExtension.create(),
)

/**
 * Compares a stream with [Parser.parse] after every chunk.
 *
 * @return false if the comparison stopped early, because a definition came after a reference to it
 */
internal fun checkStream(parser: Parser, chunks: List<String>): Boolean {
    val stream = parser.openStream()
    val finished = mutableListOf<Node>()
    val finishedDumps = mutableListOf<String>()
    var text = ""
    for (chunk in chunks) {
        text += chunk
        val document = parser.parse(text)
        if (hasLateDefinition(document, text)) {
            return false
        }
        val update = stream.append(chunk)
        finished += update.finished
        finishedDumps += update.finished.map(::dump)
        assertEquals(
            document.children().joinToString("") { dump(it) },
            (finishedDumps + update.tail.map(::dump)).joinToString(""),
            "Different after ${show(text)}, last chunk ${show(chunk)}"
        )
    }
    assertEquals(finishedDumps, finished.map(::dump), "Finished nodes were changed: ${show(text)}")
    assertEquals(finished.size, finished.toSet().size, "Finished nodes were returned twice: ${show(text)}")
    return true
}

internal fun String.randomChunks(random: Random, maxLength: Int): List<String> {
    val chunks = mutableListOf<String>()
    var start = 0
    while (start < length) {
        val end = minOf(length, start + random.nextInt(1, maxLength + 1))
        chunks += substring(start, end)
        start = end
    }
    return chunks
}

/** Whether the text has `[label]` before the first definition of the label. Needs source spans. */
private fun hasLateDefinition(document: Node, text: String): Boolean {
    val seen = mutableSetOf<String>()
    fun visit(node: Node): Boolean {
        val label = when (node) {
            is LinkReferenceDefinition -> node.label
            is FootnoteDefinition -> "^" + node.label
            else -> null
        }
        if (label != null && seen.add(normalize(label)) &&
            "[${normalize(label)}]" in normalize(text.substring(0, node.sourceSpans.first().inputIndex))
        ) {
            return true
        }
        return node.children().any { visit(it) }
    }
    return visit(document)
}

private fun normalize(label: String) = Escaping.normalizeLabelContent(label.replace('>', ' '))

internal fun Node.children(): Sequence<Node> = generateSequence(firstChild) { it.next }

internal fun show(text: String) = "\"" + text.replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t") + "\""

/** The type, properties, source spans and children of a node. */
internal fun dump(node: Node): String = buildString { appendNode(node, 0) }

private fun StringBuilder.appendNode(node: Node, depth: Int) {
    append("  ".repeat(depth)).append(node::class.simpleName)
    append(properties(node)).append(' ')
    node.sourceSpans.joinTo(this) { "${it.lineIndex}:${it.columnIndex}@${it.inputIndex}+${it.length}" }
    append('\n')
    node.children().forEach { appendNode(it, depth + 1) }
}

private fun properties(node: Node): List<Any?> = when (node) {
    is Heading -> listOf(node.level)
    is FencedCodeBlock -> listOf(
        node.fenceCharacter, node.openingFenceLength, node.closingFenceLength, node.fenceIndent, node.info, node.literal
    )
    is IndentedCodeBlock -> listOf(node.literal)
    is HtmlBlock -> listOf(node.literal)
    is ThematicBreak -> listOf(node.literal)
    is BulletList -> listOf(node.isTight, node.marker)
    is OrderedList -> listOf(node.isTight, node.markerStartNumber, node.markerDelimiter)
    is ListItem -> listOf(node.markerIndent, node.contentIndent)
    is LinkReferenceDefinition -> listOf(node.label, node.destination, node.title)
    is Text -> listOf(node.literal)
    is Code -> listOf(node.literal)
    is HtmlInline -> listOf(node.literal)
    is Link -> listOf(node.destination, node.title)
    is Image -> listOf(node.destination, node.title)
    is Emphasis -> listOf(node.openingDelimiter)
    is StrongEmphasis -> listOf(node.openingDelimiter)
    is YamlFrontMatterNode -> listOf(node.key, node.values)
    is FootnoteDefinition -> listOf(node.label)
    is FootnoteReference -> listOf(node.label)
    is Alert -> listOf(node.type)
    is Strikethrough -> listOf(node.openingDelimiter)
    is TableCell -> listOf(node.isHeader, node.alignment, node.width)
    is TaskListItemMarker -> listOf(node.isChecked)
    is ImageAttributes -> listOf(node.attributes)
    is LatexBlock -> listOf(node.latex, node.openingDelimiter, node.closingDelimiter)
    is LatexNode -> listOf(node.latex, node.openingDelimiter, node.closingDelimiter)
    else -> emptyList()
}
