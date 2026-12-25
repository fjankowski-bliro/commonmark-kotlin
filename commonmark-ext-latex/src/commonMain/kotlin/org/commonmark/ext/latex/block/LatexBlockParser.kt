package org.commonmark.ext.latex.block

import org.commonmark.parser.InlineParser
import org.commonmark.parser.SourceLine
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.ParserState

class LatexBlockParser(
    private val blockType: LatexBlockType
) : AbstractBlockParser() {
    private var finished = false
    private val content = StringBuilder() // Stores the block content
    private var lineIndex = 0 // Tracks the number of lines processed so far

    /** Where the text after the end marker starts on the line that closed the block, or -1 if there is none. */
    internal var textAfterEndIndex = -1
        private set

    override val block = LatexBlock("", blockType.openingDelimiter, blockType.closingDelimiter)

    override fun tryContinue(parserState: ParserState): BlockContinue? {
        if (finished) {
            return BlockContinue.none()
        }

        val line = parserState.line.content.toString()
        val endMarker = blockType.closingDelimiter
        val markerIndex = parserState.nextNonSpaceIndex
        if (line.startsWith(endMarker, markerIndex)) {
            val text = line.substring(markerIndex + endMarker.length).trimStart()
            // Only a second marker, as in `$$$$`, is content instead: as text, it would open another block
            if (text.isNotEmpty() && text.trimEnd() != endMarker) {
                // LatexBlockParserFactory skips the marker, so that the text is parsed as if it was on its own line
                textAfterEndIndex = line.length - text.length
                parserState.line.sourceSpan?.let {
                    addSourceSpan(it.subSpan(markerIndex, markerIndex + endMarker.length))
                }
                return BlockContinue.none()
            }
        }
        return BlockContinue.atIndex(parserState.index)
    }

    override fun addLine(line: SourceLine) {
        val lineStr = line.content.toString().trim()
        val startMarker = blockType.openingDelimiter
        val endMarker = blockType.closingDelimiter

        if (lineIndex == 0) {
            // First line: handle the content after the start marker
            val afterStartMarker = lineStr.substring(startMarker.length)
            // The markers must not overlap, as in `$$$`
            val hasEndMarker = endsWithUnescaped(afterStartMarker, endMarker)
            content.append((if (hasEndMarker) afterStartMarker.dropLast(endMarker.length) else afterStartMarker).trim())
            finished = hasEndMarker
        } else {
            // Punctuation after the marker, as in `$$.`, becomes part of the formula
            val punctuation = lineStr.takeLastWhile { it in ".,;:" }
            val beforePunctuation = lineStr.dropLast(punctuation.length)
            val formula = beforePunctuation.removeSuffix(endMarker).trimEnd()
            val hasEndMarker = endsWithUnescaped(beforePunctuation, endMarker) &&
                    // With two markers, as in `$$$$.`, the first one would close the block when it's written to Markdown
                    (punctuation.isEmpty() || !formula.endsWith(endMarker))
            val lineContent = if (hasEndMarker) formula + punctuation else lineStr
            // A line with only the end marker adds nothing
            if (!hasEndMarker || lineContent.isNotEmpty()) {
                if (content.isNotEmpty()) {
                    content.append('\n')
                }
                content.append(lineContent)
            }
            finished = hasEndMarker
        }
        lineIndex++
    }

    /**
     * Checks whether the line ends with the marker and the marker is not escaped, i.e. not preceded by an odd number of
     * backslashes (such as the line break `\\` followed by `]`, or the escaped dollar sign in `\$$`).
     */
    private fun endsWithUnescaped(line: String, marker: String): Boolean {
        if (!line.endsWith(marker)) {
            return false
        }
        val backslashes = line.dropLast(marker.length).takeLastWhile { it == '\\' }.length
        return backslashes % 2 == 0
    }

    override fun closeBlock() {
        block.latex = content.toString()
        content.setLength(0)
    }


    override fun parseInlines(inlineParser: InlineParser) {
        // Block LaTeX needs no further inline parsing
    }
}