package org.commonmark.ext.front.matter.internal

import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.ext.front.matter.YamlFrontMatterRawContent
import org.commonmark.ext.front.matter.parser.FrontMatterParser
import org.commonmark.node.Document
import org.commonmark.parser.block.*

internal class YamlFrontMatterBlockParser(private val frontMatterParser: FrontMatterParser) : AbstractBlockParser() {
    override val block: YamlFrontMatterBlock = YamlFrontMatterBlock()
    private val source = StringBuilder()
    private var finished = false

    override fun tryContinue(parserState: ParserState): BlockContinue {
        val line = parserState.line

        if (REGEX_END.matches(line.content)) {
            return when (frontMatterParser.onEndingSeparator(block, line)) {
                FrontMatterParser.SeparatorRole.BLOCK_END -> {
                    finished = true
                    BlockContinue.finished()
                }

                FrontMatterParser.SeparatorRole.CONTENT -> {
                    source.append(line.content).append('\n')
                    BlockContinue.atIndex(parserState.index)
                }
            }
        }

        source.append(line.content).append('\n')
        frontMatterParser.onNextLine(block, line)
        return BlockContinue.atIndex(parserState.index)
    }

    override fun closeBlock() {
        if (finished) {
            return
        }
        // Without an ending separator, this is probably not front matter but the whole document, so keep all of it
        block.hasEndingSeparator = false
        while (true) {
            (block.firstChild ?: break).unlink()
        }
        if (source.isNotEmpty()) {
            block.appendChild(YamlFrontMatterRawContent(source.toString()))
        }
    }

    class Factory(private val frontMatterParserFactory: FrontMatterParser.Factory) : AbstractBlockParserFactory() {
        override fun tryStart(
            state: ParserState,
            matchedBlockParser: MatchedBlockParser
        ): BlockStart? {
            val line = state.line.content
            val parentParser = matchedBlockParser.matchedBlockParser
            // check whether this line is the first line of whole document or not
            if (parentParser.block is Document && parentParser.block.firstChild == null &&
                REGEX_BEGIN.matchEntire(line) != null
            ) {
                return BlockStart.of(arrayOf(YamlFrontMatterBlockParser(frontMatterParserFactory.create())))
                    .atIndex(state.nextNonSpaceIndex)
            }

            return BlockStart.none()
        }
    }

    companion object {
        // Java's `\s` and `.`. In Kotlin/JS they would match more, such as non-breaking spaces and U+0085.
        private const val WS = "[ \\t\\n\\u000B\\f\\r]"
        private const val ANY = "[^\\n\\r\\u0085\\u2028\\u2029]"

        private val REGEX_BEGIN = Regex("^-{3}($WS$ANY*)?")
        private val REGEX_END = Regex("^(-{3}|\\.{3})($WS$ANY*)?")
    }
}
