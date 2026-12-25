package org.commonmark.ext.front.matter.parser

import org.commonmark.ext.front.matter.YamlFrontMatterBlock
import org.commonmark.ext.front.matter.YamlFrontMatterNode
import org.commonmark.parser.SourceLine

/**
 * Parses a subset of YAML into [YamlFrontMatterNode]s.
 */
class YamlSubsetParser : FrontMatterParser {
    private var inLiteral = false
    private var currentKey: String? = null
    private var currentKeyIndent = 0
    private var currentValues = mutableListOf<StringBuilder>()
    private var arePlain = mutableListOf<Boolean>()
    private var isList = false

    override fun onNextLine(block: YamlFrontMatterBlock, line: SourceLine) {
        val indent = line.content.indexOfFirst { it != ' ' }
        // commonmark-java takes a line like `b: c` in a literal for a new key if it's indented by less than 4 spaces
        val isLiteralLine = inLiteral && indent > currentKeyIndent
        val metadataMatch = if (isLiteralLine) null else REGEX_METADATA.matchEntire(line.content)
        if (metadataMatch != null) {
            appendCurrentNode(block)

            inLiteral = false
            currentKey = metadataMatch.groupValues[1]
            currentKeyIndent = indent
            currentValues = mutableListOf()
            arePlain = mutableListOf()
            isList = false
            val value = metadataMatch.groupValues[2]
            if ("|" == value) {
                inLiteral = true
            } else if ("" != value) {
                addValue(value)
            }
        } else if (inLiteral) {
            val literalMatch = REGEX_METADATA_LITERAL.matchEntire(line.content)
            if (literalMatch != null) {
                val literalValue = literalMatch.groupValues[1].trim { it <= ' ' }
                if (currentValues.size == 1) {
                    currentValues[0].append('\n').append(literalValue)
                } else {
                    currentValues.add(StringBuilder(literalValue))
                    arePlain.add(false)
                }
            }
        } else {
            val listMatch = REGEX_METADATA_LIST.matchEntire(line.content)
            // Otherwise it's the next item of a list that contains the current key
            if (listMatch != null && indent >= currentKeyIndent) {
                addValue(listMatch.groupValues[1])
                isList = true
            }
        }
    }

    override fun onEndingSeparator(
        block: YamlFrontMatterBlock,
        separator: SourceLine
    ): FrontMatterParser.SeparatorRole {
        appendCurrentNode(block)
        return FrontMatterParser.SeparatorRole.BLOCK_END
    }

    private fun addValue(source: String) {
        val value = parseString(source)
        currentValues.add(StringBuilder(value))
        arePlain.add(value == source)
    }

    private fun appendCurrentNode(block: YamlFrontMatterBlock) {
        currentKey?.let { key ->
            val node = YamlFrontMatterNode(key, currentValues.map { it.toString() })
            node.sourceValues = node.values.zip(arePlain, YamlFrontMatterNode::SourceValue)
            node.isList = isList
            block.appendChild(node)
        }
    }

    class Factory : FrontMatterParser.Factory {
        override fun create(): FrontMatterParser = YamlSubsetParser()
    }

    private companion object {
        // Java's `\s` and `.`. In Kotlin/JS they would match more, such as non-breaking spaces and U+0085.
        private const val WS = "[ \\t\\n\\u000B\\f\\r]"
        private const val ANY = "[^\\n\\r\\u0085\\u2028\\u2029]"

        private val REGEX_METADATA = Regex("^ {0,3}([A-Za-z0-9._-]+):$WS*($ANY*)")
        // Without indentation, `-` needs a space after it, so that a line like `----` is not a list
        private val REGEX_METADATA_LIST = Regex("^(?: +-|-(?=$WS|$))$WS*($ANY*)")
        private val REGEX_METADATA_LITERAL = Regex("^$WS*($ANY*)")

        private fun parseString(s: String): String {
            // Limited parsing of https://yaml.org/spec/1.2.2/#73-flow-scalar-styles
            // We assume input is well-formed and otherwise treat it as a plain string. In a real
            // parser, e.g. `'foo` would be invalid because it's missing a trailing `'`.
            if (s.length < 2) {
                // A single quote character is not a quoted string
                return s
            } else if (s.startsWith("'") && s.endsWith("'")) {
                val inner = s.substring(1, s.length - 1)
                return inner.replace("''", "'")
            } else if (s.startsWith("\"") && s.endsWith("\"")) {
                val inner = s.substring(1, s.length - 1)
                // Only support escaped `\` and `"`, nothing else.
                return inner.replace("\\\"", "\"")
                    .replace("\\\\", "\\")
            } else {
                return s
            }
        }
    }
}
