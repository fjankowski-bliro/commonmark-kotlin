package org.commonmark.parser

import org.commonmark.internal.Definitions
import org.commonmark.node.Node

/**
 * Parses a text that arrives in chunks, such as the output of an LLM. Create it with [Parser.openStream]:
 * ```
 * val stream = parser.openStream()
 * chunks.collect { chunk ->
 *     val update = stream.append(chunk)
 *     finished += update.finished
 *     show(finished + update.tail)
 * }
 * ```
 * The nodes returned as [Update.finished] so far, followed by the latest [Update.tail], are the top-level nodes that
 * [Parser.parse] returns for the whole text so far, including their source spans. The only exception are references to
 * definitions that come later:
 *
 *  * Finished nodes can only use the link reference definitions and footnote definitions up to their own end. If a
 *    definition comes later, `[foo]` stays text in them, and only the tail and later nodes can use it. This doesn't
 *    depend on how the text is split into chunks. To resolve such references yourself, use a
 *    [org.commonmark.parser.beta.LinkProcessor], which is also called for references without a definition. Or call
 *    [Parser.parse] with the whole text at the end, and replace all nodes with the result.
 *
 * To render HTML, add all nodes to one [org.commonmark.node.Document] and render that. If the nodes are rendered one by
 * one, footnotes are lost and heading IDs can repeat, because both need the whole document.
 *
 * The time for a chunk depends on the length of the tail, not on the length of the text before it. A top-level block is
 * part of the tail until it ends, so a very long list, table or code block gets slower while it grows.
 *
 * [Post processors][PostProcessor] and custom block parsers only see a part of the document: post processors get a
 * document with a group of finished nodes (once) or with the tail (every time), and block parsers can't look at nodes that
 * are already finished. The content of a block that a custom [org.commonmark.parser.block.BlockParserFactory] starts must
 * not depend on the block before it, unless it replaces lines of that block. Otherwise the result can differ from
 * [Parser.parse].
 *
 * There is no method to end the text. The last tail is the rest of the document.
 *
 * A stream must not be used by multiple threads at the same time. After [append] threw an exception, it can't be used any
 * more.
 */
class MarkdownStream internal constructor(private val parser: Parser) {
    private val definitions = Definitions()

    /** The text after the finished nodes */
    private var rest = ""
    private var restLineIndex = 0
    private var restInputIndex = 0
    private var hasFinishedNodes = false

    /**
     * Add the next part of the text. It may end anywhere, even within a word, a line break or a surrogate pair.
     *
     * @param chunk the text to add
     * @return the nodes that were finished by this chunk, and the current tail
     */
    fun append(chunk: String): Update {
        val input = rest + chunk
        val finished = mutableListOf<Node>()
        val documentParser = parser.createDocumentParser(Definitions(definitions))
        val tail = documentParser.parseRest(input, restLineIndex, restInputIndex, hasFinishedNodes) {
            hasFinishedNodes = true
            finished += takeChildren(parser.postProcess(it))
        }

        rest = input.substring(documentParser.restInputIndex - restInputIndex)
        restLineIndex = documentParser.restLineIndex
        restInputIndex = documentParser.restInputIndex
        return Update(finished, takeChildren(parser.postProcess(tail)))
    }

    private fun takeChildren(node: Node): List<Node> {
        val children = generateSequence(node.firstChild) { it.next }.toList()
        children.forEach { it.unlink() }
        return children
    }

    /**
     * The result of [append]. The nodes have no parent and no siblings, so they can be added to another node.
     */
    class Update internal constructor(
        /**
         * The top-level nodes that were finished by this chunk. They are returned only once, and the stream doesn't change
         * them afterwards.
         */
        val finished: List<Node>,

        /**
         * All top-level nodes after the finished ones. They may still change, so the next update replaces them with new
         * nodes.
         */
        val tail: List<Node>
    )
}
