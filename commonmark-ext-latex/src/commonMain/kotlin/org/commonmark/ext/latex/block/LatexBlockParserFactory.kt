package org.commonmark.ext.latex.block

import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

class LatexBlockParserFactory : AbstractBlockParserFactory() {

    override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
        val textAfterEndIndex = (state.activeBlockParser as? LatexBlockParser)?.textAfterEndIndex ?: -1
        if (textAfterEndIndex >= 0) {
            return BlockStart.of(arrayOf()).atIndex(textAfterEndIndex)
        }

        // Indented code
        if (state.indent >= 4) {
            return BlockStart.none()
        }

        // Skip indentation and the markers of enclosing blocks (such as > or -)
        val lineStr = state.line.content.toString().substring(state.nextNonSpaceIndex)

        val blockType = LatexBlockType.entries.firstOrNull { lineStr.startsWith(it.openingDelimiter) }
            ?: return BlockStart.none()

        // A formula that is closed on its opening line and followed by other text is part of a paragraph
        val end = indexOfUnescaped(lineStr, blockType.closingDelimiter, blockType.openingDelimiter.length)
        if (end >= 0 && lineStr.substring(end + blockType.closingDelimiter.length).isNotBlank()) {
            return BlockStart.none()
        }

        return BlockStart.of(arrayOf(LatexBlockParser(blockType))).atIndex(state.index)
    }

    private fun indexOfUnescaped(line: String, marker: String, startIndex: Int): Int {
        var i = startIndex
        while (i < line.length) {
            if (line.startsWith(marker, i)) {
                return i
            }
            i += if (line[i] == '\\') 2 else 1
        }
        return -1
    }
}
