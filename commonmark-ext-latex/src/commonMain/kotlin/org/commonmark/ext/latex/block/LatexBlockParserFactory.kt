package org.commonmark.ext.latex.block

import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

class LatexBlockParserFactory : AbstractBlockParserFactory() {

    override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
        val line = state.line.content
        // Skip indentation and the markers of enclosing blocks (such as > or -)
        val lineStr = line.toString().substring(state.nextNonSpaceIndex)

        // Check for the start marker of a LaTeX block formula
        when {
            // Block formula in \[ format
            lineStr.startsWith("\\[") -> {
                val content = StringBuilder()
                val afterMarker = lineStr.substring(2).trimStart()
                if (afterMarker.isNotEmpty()) {
                    content.append(afterMarker)
                }
                return BlockStart.of(arrayOf(LatexBlockParser(LatexBlockType.BACKSLASH_BRACKET)))
                    .atIndex(state.index)
            }

            // Block formula in $$ format
            lineStr.startsWith("$$") -> {
                val content = StringBuilder()
                val afterMarker = lineStr.substring(2)
                if (afterMarker.isNotEmpty()) {
                    content.append(afterMarker)
                }
                return BlockStart.of(arrayOf(LatexBlockParser(LatexBlockType.DOUBLE_DOLLAR)))
                    .atIndex(state.index)
            }
        }

        return BlockStart.none()
    }
}

