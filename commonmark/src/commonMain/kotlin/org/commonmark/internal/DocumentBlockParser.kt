package org.commonmark.internal

import org.commonmark.node.Block
import org.commonmark.node.Document
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.ParserState

internal class DocumentBlockParser : AbstractBlockParser() {
    override val isContainer: Boolean = true

    override fun canContain(childBlock: Block): Boolean {
        return true
    }

    override val block: Document = Document()

    override fun tryContinue(parserState: ParserState): BlockContinue {
        return BlockContinue.atIndex(parserState.index)
    }
}
