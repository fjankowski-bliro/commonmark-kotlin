package org.commonmark.ext.front.matter.parser

import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.parser.SourceLine

/**
 * Parses the content of the front matter block between `---` separators. The implementations should add at least 1 child
 * node to [YamlFrontMatterBlock] to store the result of the parsing.
 */
interface FrontMatterParser {
    fun onNextLine(block: YamlFrontMatterBlock, line: SourceLine)

    /**
     * Notifies about finding the line with the ending separator (`---` or `...`, without initial whitespace). Advanced
     * parsers may be able to determine that the separator is a part of the single-/double-quoted multiline string and
     * return [SeparatorRole.CONTENT]. In this case, front matter parsing continues until finding another separator, and
     * the line is not passed to [onNextLine]. To end the parsing, return [SeparatorRole.BLOCK_END].
     *
     * @param block main block node
     * @param separator `---` or `...`
     * @return separator role: block end or the part of the front matter content
     */
    fun onEndingSeparator(block: YamlFrontMatterBlock, separator: SourceLine): SeparatorRole

    fun interface Factory {
        fun create(): FrontMatterParser
    }

    enum class SeparatorRole {
        BLOCK_END,
        CONTENT
    }
}
