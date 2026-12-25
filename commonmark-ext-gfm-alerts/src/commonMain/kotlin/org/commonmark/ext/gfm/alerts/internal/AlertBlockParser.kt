package org.commonmark.ext.gfm.alerts.internal

import org.commonmark.ext.gfm.alerts.Alert
import org.commonmark.ext.gfm.alerts.AlertTitle
import org.commonmark.node.Block
import org.commonmark.node.BlockQuote
import org.commonmark.node.Document
import org.commonmark.parser.InlineParser
import org.commonmark.parser.SourceLine
import org.commonmark.parser.SourceLines
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState
import org.commonmark.text.Characters

internal class AlertBlockParser private constructor(type: String, private val titleLine: SourceLine?) : AbstractBlockParser() {
    override val block = Alert(type)

    override val isContainer: Boolean = true

    override fun canContain(childBlock: Block): Boolean {
        return true
    }

    override fun tryContinue(parserState: ParserState): BlockContinue? {
        // Same continuation rule as a block quote: line must start with '>' (with up to 3 leading spaces, optional space
        // after '>')
        val line = parserState.line.content
        val nextNonSpace = parserState.nextNonSpaceIndex
        if (parserState.indent >= CODE_BLOCK_INDENT || nextNonSpace >= line.length || line[nextNonSpace] != '>') {
            return BlockContinue.none()
        }

        var newColumn = parserState.column + parserState.indent + 1
        if (Characters.isSpaceOrTab(line, nextNonSpace + 1)) {
            newColumn++
        }
        return BlockContinue.atColumn(newColumn)
    }

    override fun parseInlines(inlineParser: InlineParser) {
        if (titleLine == null || titleLine.content.isEmpty()) {
            return
        }

        // Inline-parse the title in its own scope so delimiters are isolated from the body text. For example:
        //
        // > [!NOTE] 2*2 = 4
        // > But 3*3 = 9
        val titleNode = AlertTitle()
        inlineParser.parse(SourceLines.of(titleLine), titleNode)
        titleLine.sourceSpan?.let { titleNode.sourceSpans = listOf(it) }

        // Body blocks were attached as children during block parsing. Prepend the title.
        block.prependChild(titleNode)
    }

    class Factory(
        private val allowedTypes: Set<String>,
        private val customTitlesAllowed: Boolean,
        private val nestedAlertsAllowed: Boolean
    ) : AbstractBlockParserFactory() {
        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            if (state.indent >= CODE_BLOCK_INDENT) {
                return BlockStart.none()
            }

            val matched = matchedBlockParser.matchedBlockParser.block
            if (!nestedAlertsAllowed && !isAtRoot(matched)) {
                return BlockStart.none()
            }

            val line = state.line.content
            val nextNonSpace = state.nextNonSpaceIndex

            // Fresh start: the line begins with '>'
            if (nextNonSpace < line.length && line[nextNonSpace] == '>') {
                val afterMarker = nextNonSpace + 1
                val start = if (Characters.isSpaceOrTab(line, afterMarker)) afterMarker + 1 else afterMarker
                return tryStart(state, start)
            }

            // Promotion: we're already inside a block quote whose body so far is empty (only blank '>' lines), and the '>'
            // of the current line has already been consumed by it. Replace the block quote with an alert.
            if (isEmptyBlockQuote(matched)) {
                val blockStart = tryStart(state, state.index)
                @Suppress("DEPRECATION")
                return if (isEmptyBlockQuote(state.activeBlockParser.block)) {
                    blockStart?.replaceActiveBlockParser()
                } else {
                    blockStart
                }
            }

            return BlockStart.none()
        }

        private fun tryStart(state: ParserState, markerIndex: Int): BlockStart? {
            val sourceLine = state.line
            val line = sourceLine.content
            val pattern = if (customTitlesAllowed) ALERT_CUSTOM_TITLE else ALERT_NO_CUSTOM_TITLE
            val match = pattern.matchEntire(line.subSequence(markerIndex, line.length)) ?: return BlockStart.none()

            val type = match.groupValues[1].uppercase()
            if (type !in allowedTypes) {
                return BlockStart.none()
            }

            val titleLine = if (customTitlesAllowed) {
                // The title is everything after the marker, without the spaces and tabs around it
                val start = Characters.skipSpaceTab(line, line.length - match.groupValues[2].length, line.length)
                val end = Characters.skipSpaceTabBackwards(line, line.length - 1, start) + 1
                sourceLine.substring(start, end)
            } else {
                null
            }

            // Consume the rest of the line
            return BlockStart.of(arrayOf(AlertBlockParser(type, titleLine))).atIndex(line.length)
        }
    }

    private companion object {
        private const val CODE_BLOCK_INDENT = 4

        // Java's `\s` and `.`. In Kotlin/JS they would match more, such as non-breaking spaces and U+0085.
        private const val WS = "[ \\t\\n\\u000B\\f\\r]"
        private const val ANY = "[^\\n\\r\\u0085\\u2028\\u2029]"

        // The closing bracket has to be escaped, otherwise Kotlin/JS throws a SyntaxError
        private val ALERT_NO_CUSTOM_TITLE = Regex("^\\[!([a-zA-Z]+)\\]$WS*")
        private val ALERT_CUSTOM_TITLE = Regex("^\\[!([a-zA-Z]+)\\]($ANY*)")

        private fun isAtRoot(matched: Block): Boolean {
            // An empty top-level block quote can still be promoted to an alert
            return matched is Document || (isEmptyBlockQuote(matched) && matched.parent is Document)
        }

        private fun isEmptyBlockQuote(block: Block): Boolean {
            return block is BlockQuote && block.firstChild == null
        }
    }
}
