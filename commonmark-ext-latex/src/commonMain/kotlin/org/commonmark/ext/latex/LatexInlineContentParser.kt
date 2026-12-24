package org.commonmark.ext.latex

import org.commonmark.parser.beta.*

class LatexInlineContentParser : InlineContentParser {
    companion object {
        private const val DOLLAR_CHAR = '$'
        private const val BACKSLASH_CHAR = '\\'
        private const val OPENING_PAREN_DELIMITER = "\\("
        private const val CLOSING_PAREN_DELIMITER = "\\)"
    }

    override fun tryParse(inlineParserState: InlineParserState): ParsedInline? {
        val scanner = inlineParserState.scanner()
        val start = scanner.position()
        val currentChar = scanner.peek()


        return when (currentChar) {
            DOLLAR_CHAR -> parseDollarDelimitedLatex(scanner)
            BACKSLASH_CHAR -> parseBackslashDelimitedLatex(scanner, start)
            else -> ParsedInline.none()
        }
    }

    private fun parseDollarDelimitedLatex(scanner: Scanner): ParsedInline? {
        val firstDollar = scanner.position()
        scanner.next() // Consume the first $

        // Check for a double dollar sign $$; if so, back off (let LatexBlock handle it)
        if (scanner.peek() == DOLLAR_CHAR) {
            scanner.setPosition(firstDollar)
            return ParsedInline.none()
        }

        val latexContent = StringBuilder()
        while (scanner.hasNext()) {
            val c = scanner.peek()
            if (c == DOLLAR_CHAR) {
                // For inline, a single $ is enough
                scanner.next() // Consume the closing $
                return ParsedInline.of(
                    LatexNode(
                        latexContent.toString().trim(),
                        DOLLAR_CHAR.toString(),
                        DOLLAR_CHAR.toString()
                    ),
                    scanner.position()
                )
            } else if (c == BACKSLASH_CHAR) {
                // Handle escaped characters
                scanner.next() // Consume the backslash
                latexContent.append(BACKSLASH_CHAR)
                if (scanner.hasNext()) {
                    val nextChar = scanner.peek()
                    latexContent.append(nextChar)
                    scanner.next()
                }
            } else {
                latexContent.append(c)
                scanner.next() // Consume the current character
            }
        }
        // No closing delimiter found, reset the position and report no match
        scanner.setPosition(firstDollar)
        return ParsedInline.none()
    }

    private fun parseBackslashDelimitedLatex(scanner: Scanner, start: Position): ParsedInline? {
        val originalPosition = scanner.position()
        scanner.next() // Consume the backslash
        when (scanner.peek()) {
            '(' -> {
                scanner.next() // Consume (
                return parseUntilClosing(scanner, originalPosition)
            }

            '[' -> {
                // Back off for the \[...\] format, let LatexBlock handle it
                scanner.setPosition(originalPosition)
                return ParsedInline.none()
            }

            else -> {
                // Not a LaTeX delimiter, back off
                scanner.setPosition(start)
                return ParsedInline.none()
            }
        }
    }

    private fun parseUntilClosing(
        scanner: Scanner,
        originalPosition: Position,
    ): ParsedInline? {
        val closingChar = ')'
        val latexContent = StringBuilder()

        while (scanner.hasNext()) {
            val c = scanner.peek()
            if (c == BACKSLASH_CHAR) {
                // Check whether this is the closing delimiter \)
                val currentPos = scanner.position()

                scanner.next() // Consume the backslash
                if (scanner.hasNext() && scanner.peek() == closingChar) {
                    // Found the closing delimiter \)
                    scanner.next() // Consume the closing delimiter
                    return ParsedInline.of(
                        LatexNode(
                            latexContent.toString().trim(),
                            OPENING_PAREN_DELIMITER,
                            CLOSING_PAREN_DELIMITER
                        ),
                        scanner.position()
                    )
                } else {
                    // Not the closing delimiter, this is the start of a LaTeX command
                    // Go back to the backslash position, then process normally
                    scanner.setPosition(currentPos)
                    latexContent.append(c)
                    scanner.next()
                }
            } else {
                latexContent.append(c)
                scanner.next()
            }
        }

        // No matching closing delimiter found, reset the position and report no match
        scanner.setPosition(originalPosition)
        return ParsedInline.none()
    }


    class Factory : InlineContentParserFactory {
        override val triggerCharacters: Set<Char>
            get() = setOf(BACKSLASH_CHAR, DOLLAR_CHAR)

        override fun create(): InlineContentParser {
            return LatexInlineContentParser()
        }
    }
}
