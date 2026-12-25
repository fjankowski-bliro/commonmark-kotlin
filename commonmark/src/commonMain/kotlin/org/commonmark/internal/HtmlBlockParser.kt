package org.commonmark.internal

import org.commonmark.node.HtmlBlock
import org.commonmark.node.Paragraph
import org.commonmark.parser.SourceLine
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

internal class HtmlBlockParser private constructor(private val closingPattern: Regex?) :
    AbstractBlockParser() {
    override val block: HtmlBlock = HtmlBlock()

    private var finished = false
    private var content: BlockContent? = BlockContent()

    override fun tryContinue(parserState: ParserState): BlockContinue? {
        if (finished) {
            return BlockContinue.none()
        }

        // Blank line ends type 6 and type 7 blocks
        return if (parserState.isBlank && closingPattern == null) {
            BlockContinue.none()
        } else {
            BlockContinue.atIndex(parserState.index)
        }
    }

    override fun addLine(line: SourceLine) {
        content?.add(line.content)

        if (closingPattern != null && closingPattern.containsMatchIn(line.content)) {
            finished = true
        }
    }

    override fun closeBlock() {
        block.literal = content?.string.orEmpty()
        content = null
    }

    class Factory : AbstractBlockParserFactory() {
        override fun tryStart(
            state: ParserState,
            matchedBlockParser: MatchedBlockParser
        ): BlockStart? {
            val nextNonSpace: Int = state.nextNonSpaceIndex
            val line: CharSequence = state.line.content

            if (state.indent < 4 && line[nextNonSpace] == '<') {
                val content = line.subSequence(nextNonSpace, line.length)
                for (blockType in 1..7) {
                    // Type 7 cannot interrupt a paragraph (not even a lazy one)
                    if (blockType == 7 && (matchedBlockParser.matchedBlockParser.block is Paragraph ||
                                state.activeBlockParser.canHaveLazyContinuationLines())
                    ) {
                        continue
                    }
                    val opener = BLOCK_PATTERNS[blockType][0]
                    val closer = BLOCK_PATTERNS[blockType][1]
                    // Not containsMatchIn: Kotlin/Native would try to match at every index, despite the "^"
                    if (opener?.matchesAt(content, 0) == true) {
                        return BlockStart.of(arrayOf(HtmlBlockParser(closer))).atIndex(state.index)
                    }
                }
            }
            return BlockStart.none()
        }
    }

    companion object {
        // Java's `\s`. In Kotlin/JS it would include more, such as non-breaking spaces.
        private const val WS = "[ \\t\\n\\u000B\\f\\r]"
        private const val TAGNAME = "[A-Za-z][A-Za-z0-9-]*"
        private const val ATTRIBUTENAME = "[a-zA-Z_:][a-zA-Z0-9:._-]*"
        private const val UNQUOTEDVALUE = "[^\"'=<>`\\x00-\\x20]+"
        private const val SINGLEQUOTEDVALUE = "'[^']*'"
        private const val DOUBLEQUOTEDVALUE = "\"[^\"]*\""
        private const val ATTRIBUTEVALUE =
            "(?:$UNQUOTEDVALUE|$SINGLEQUOTEDVALUE|$DOUBLEQUOTEDVALUE)"
        private const val ATTRIBUTEVALUESPEC = "(?:$WS*=$WS*$ATTRIBUTEVALUE)"
        private const val ATTRIBUTE = "(?:$WS+$ATTRIBUTENAME$ATTRIBUTEVALUESPEC?)"

        // Possessive ("*+") so that many attributes don't overflow the stack on the JVM. JS neither supports nor needs it.
        private val ATTRIBUTES = try {
            Regex("$ATTRIBUTE*+").pattern
        } catch (_: Throwable) {
            "$ATTRIBUTE*"
        }

        private val OPENTAG = "<$TAGNAME$ATTRIBUTES$WS*/?>"
        private const val CLOSETAG = "</$TAGNAME$WS*[>]"

        private val BLOCK_PATTERNS: Array<Array<Regex?>> = arrayOf<Array<Regex?>>(
            arrayOf(null, null),  // not used (no type 0)
            arrayOf(
                Regex("^<(?:${ignoreCase("script|pre|style|textarea")})(?:$WS|>|$)"),
                Regex("</(?:${ignoreCase("script|pre|style|textarea")})>")
            ),
            arrayOf(
                Regex("^<!--"),
                Regex("-->")
            ),
            arrayOf(
                Regex("^<[?]"),
                Regex("\\?>")
            ),
            arrayOf(
                Regex("^<![A-Za-z]"),
                Regex(">")
            ),
            arrayOf(
                Regex("^<!\\[CDATA\\["),
                // The leading ']' must be escaped: Kotlin/JS and Kotlin/Wasm compile a
                // Regex with the JS RegExp unicode flag, where a bare ']' outside a
                // character class is a SyntaxError ("lone quantifier brackets") — the
                // companion object then fails to initialize and every HTML parse throws
                Regex("\\]\\]>")
            ),
            arrayOf(
                Regex(
                    "^</?(?:" + ignoreCase(
                            "address|article|aside|" +
                            "base|basefont|blockquote|body|" +
                            "caption|center|col|colgroup|" +
                            "dd|details|dialog|dir|div|dl|dt|" +
                            "fieldset|figcaption|figure|footer|form|frame|frameset|" +
                            "h1|h2|h3|h4|h5|h6|head|header|hr|html|" +
                            "iframe|" +
                            "legend|li|link|" +
                            "main|menu|menuitem|" +
                            "nav|noframes|" +
                            "ol|optgroup|option|" +
                            "p|param|" +
                            "search|section|summary|" +
                            "table|tbody|td|tfoot|th|thead|title|tr|track|" +
                            "ul"
                            ) + ")(?:$WS|/?>|$)"
                ),
                null // terminated by a blank line
            ),
            arrayOf(
                Regex("^(?:$OPENTAG|$CLOSETAG)$WS*$"),
                null // terminated by a blank line
            )
        )

        /**
         * Java's `CASE_INSENSITIVE`, which is for ASCII only. `RegexOption.IGNORE_CASE` would also match other
         * characters, such as the Kelvin sign for `k`.
         */
        private fun ignoreCase(names: String): String = names.map { char ->
            if (char in 'a'..'z') "[$char${char.uppercaseChar()}]" else char.toString()
        }.joinToString("")
    }
}
