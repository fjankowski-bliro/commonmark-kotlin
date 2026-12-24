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

    override val block = LatexBlock("")

    override fun tryContinue(parserState: ParserState): BlockContinue? {
        if (finished) {
            return BlockContinue.none()
        }

        val line = parserState.line
        val lineContent = line.content.toString()

        // Only check for the end marker when lineIndex > 0
        if (lineIndex > 0) {
            // Check for the end marker based on the block type
            val isEndMarker = when (blockType) {
                LatexBlockType.BACKSLASH_BRACKET -> lineContent.trimStart().startsWith("\\]")
                LatexBlockType.DOUBLE_DOLLAR -> lineContent.trimStart().startsWith("$$")
            }

            if (isEndMarker) {
                finished = true
                return BlockContinue.atIndex(parserState.index)
            }
        }
        return BlockContinue.atIndex(parserState.index)
    }

    override fun addLine(line: SourceLine) {
        if (finished) {
            return // Already finished, don't add any more content
        }

        val lineStr = line.content.toString().trim()
        val endMarker = when (blockType) {
            LatexBlockType.BACKSLASH_BRACKET -> "\\]"
            LatexBlockType.DOUBLE_DOLLAR -> "$$"
        }

        if (lineIndex == 0) {
            // First line: handle the content after the start marker
            val startMarker = when (blockType) {
                LatexBlockType.BACKSLASH_BRACKET -> "\\["
                LatexBlockType.DOUBLE_DOLLAR -> "$$"
            }
            val startIndex = lineStr.indexOf(startMarker)
            if (startIndex >= 0) {
                // Found the start marker, add the content after it
                // If the first line ends with an end marker, strip it
                val hasEndMarker = lineStr.endsWith(endMarker) && lineStr.length > endMarker.length
                val afterStartMarker = lineStr.substring(
                    startIndex = startIndex + startMarker.length,
                    endIndex = if (hasEndMarker) lineStr.length - endMarker.length else lineStr.length
                )
                if (afterStartMarker.trim().isNotEmpty()) {
                    content.append(afterStartMarker)
                }
                finished = hasEndMarker // If the first line ends with the end marker, mark as finished
            }
        } else {
            // Not the first line: check whether it starts with the end marker
            val trimmedLine = lineStr.trimStart()
            if (trimmedLine.startsWith(endMarker)) {
                // This line starts with the end marker
                val endIndex = lineStr.indexOf(endMarker)
                if (endIndex > 0) {
                    // Add any content before the end marker (never reached: the trimmed line starts with it)
                    val contentBeforeEnd = lineStr.substring(0, endIndex)
                    if (contentBeforeEnd.trim().isNotEmpty()) {
                        if (content.isNotEmpty()) {
                            content.append('\n')
                        }
                        content.append(contentBeforeEnd)
                    }
                }
                // Mark as finished
                finished = true
            } else {
                // No end marker at the start, add the whole line
                if (content.isNotEmpty()) {
                    content.append('\n')
                }
                content.append(lineStr.trimEnd())
            }
        }
        lineIndex++
    }

    override fun closeBlock() {
        block.latex = content.toString()
        content.setLength(0)
    }


    override fun parseInlines(inlineParser: InlineParser) {
        // Block LaTeX needs no further inline parsing
    }
}