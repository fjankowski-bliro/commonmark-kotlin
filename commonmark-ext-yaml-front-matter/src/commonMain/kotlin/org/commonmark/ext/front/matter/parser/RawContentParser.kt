package org.commonmark.ext.front.matter.parser

import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.ext.front.matter.YamlFrontMatterRawContent
import org.commonmark.parser.SourceLine

/**
 * Turns the front matter into a single [YamlFrontMatterRawContent], for processing it with other tools.
 */
class RawContentParser : FrontMatterParser {
    private val content = StringBuilder()

    override fun onNextLine(block: YamlFrontMatterBlock, line: SourceLine) {
        content.append(line.content).append('\n')
    }

    override fun onEndingSeparator(
        block: YamlFrontMatterBlock,
        separator: SourceLine
    ): FrontMatterParser.SeparatorRole {
        block.appendChild(YamlFrontMatterRawContent(content.toString()))
        return FrontMatterParser.SeparatorRole.BLOCK_END
    }

    class Factory : FrontMatterParser.Factory {
        override fun create(): FrontMatterParser = RawContentParser()
    }
}
