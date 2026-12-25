package org.commonmark.internal

import org.commonmark.node.Block
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.ParserState

internal class ListItemParser(
    markerIndent: Int,
    /**
     * Minimum number of columns that the content has to be indented (relative to the containing block) to be part of
     * this list item.
     */
    private val contentIndent: Int
) : AbstractBlockParser() {
    override val block: ListItem = ListItem()

    private var lineBlank = false
    private var previousLineBlank = false

    init {
        block.markerIndent = markerIndent
        block.contentIndent = contentIndent
    }

    override val isContainer: Boolean
        get() = true

    override fun canContain(childBlock: Block): Boolean {
        if (previousLineBlank) {
            // A new block starts after a blank line, and blank lines after an empty list item end the item, so this item
            // already has a block before the blank line. That means the list block is loose.
            //
            // spec: if any of its constituent list items directly contain two block-level elements with a blank line
            // between them
            val parent = block.parent
            if (parent is ListBlock) {
                parent.isTight = false
            }
        }
        return true
    }

    override fun tryContinue(parserState: ParserState): BlockContinue? {
        // Only remember whether the previous line was blank, so that blank lines inside a block that continues afterwards
        // (e.g. a code block) don't affect if the list is tight.
        previousLineBlank = lineBlank
        lineBlank = parserState.isBlank
        if (lineBlank) {
            if (block.firstChild == null) {
                // Blank line after the empty list item
                return BlockContinue.none()
            } else {
                return BlockContinue.atIndex(parserState.nextNonSpaceIndex)
            }
        }

        return if (parserState.indent >= contentIndent) {
            BlockContinue.atColumn(parserState.column + contentIndent)
        } else {
            // Note: We'll hit this case for lazy continuation lines, they will get added later.
            BlockContinue.none()
        }
    }
}
