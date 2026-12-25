package org.commonmark.ext.latex

import org.commonmark.node.Text
import org.commonmark.parser.beta.*

class LatexInlineContentParser : InlineContentParser {
    companion object {
        private const val DOLLAR_CHAR = '$'
        private const val BACKSLASH_CHAR = '\\'
        private const val OPENING_PAREN_DELIMITER = "\\("
        private const val CLOSING_PAREN_DELIMITER = "\\)"
        private const val DOUBLE_DOLLAR_DELIMITER = "$$"
    }

    // There is one instance per inline parsing run, and parsing only moves forward. Once no \) was found, there is none
    // for later openers either.
    private var noClosingParen = false

    override fun tryParse(inlineParserState: InlineParserState): ParsedInline? {
        val scanner = inlineParserState.scanner()
        val currentChar = scanner.peek()

        return when (currentChar) {
            DOLLAR_CHAR -> parseDollarDelimitedLatex(scanner)
            BACKSLASH_CHAR -> parseBackslashDelimitedLatex(scanner)
            else -> ParsedInline.none()
        }
    }

    private fun parseDollarDelimitedLatex(scanner: Scanner): ParsedInline? {
        scanner.next() // Consume the first $

        if (scanner.next(DOLLAR_CHAR)) {
            return parseDoubleDollarDelimitedLatex(scanner)
        }

        // As in Pandoc, the opening $ must be followed by a non-space character
        if (!scanner.hasNext() || scanner.peek().isWhitespace()) {
            return ParsedInline.none()
        }

        val latexContent = StringBuilder()
        while (scanner.hasNext()) {
            val c = scanner.peek()
            if (c == DOLLAR_CHAR) {
                scanner.next() // Consume the closing $
                // The closing $ must be preceded by a non-space character and not be followed by a digit
                if (latexContent.last().isWhitespace() || scanner.peek().isDigit()) {
                    return ParsedInline.none()
                }
                return ParsedInline.of(
                    LatexNode(
                        latexContent.toString(),
                        DOLLAR_CHAR.toString(),
                        DOLLAR_CHAR.toString()
                    ),
                    scanner.position
                )
            }
            appendNext(scanner, latexContent)
        }
        // No closing delimiter found
        return ParsedInline.none()
    }

    // A $$ formula within a paragraph, e.g. `$$x$$ is short.`
    private fun parseDoubleDollarDelimitedLatex(scanner: Scanner): ParsedInline? {
        val afterOpening = scanner.position
        val latexContent = StringBuilder()
        while (scanner.hasNext()) {
            if (scanner.next(DOUBLE_DOLLAR_DELIMITER)) {
                if (latexContent.isBlank()) {
                    break
                }
                return ParsedInline.of(
                    LatexNode(latexContent.toString(), DOUBLE_DOLLAR_DELIMITER, DOUBLE_DOLLAR_DELIMITER),
                    scanner.position
                )
            }
            appendNext(scanner, latexContent)
        }
        // Keep both as text, so that the second $ doesn't open a formula
        return ParsedInline.of(Text(DOUBLE_DOLLAR_DELIMITER), afterOpening)
    }

    /** Appends the next character, or the next two for an escape such as `\$`. */
    private fun appendNext(scanner: Scanner, latexContent: StringBuilder) {
        val c = scanner.peek()
        latexContent.append(c)
        scanner.next()
        if (c == BACKSLASH_CHAR && scanner.hasNext()) {
            latexContent.append(scanner.peek())
            scanner.next()
        }
    }

    // Only \(...\), because \[...\] is a block, see LatexBlockParser
    private fun parseBackslashDelimitedLatex(scanner: Scanner): ParsedInline? {
        scanner.next() // Consume the backslash
        if (noClosingParen || !scanner.next('(')) {
            return ParsedInline.none()
        }

        val latexContent = StringBuilder()
        while (scanner.hasNext()) {
            if (scanner.next(CLOSING_PAREN_DELIMITER)) {
                return ParsedInline.of(
                    LatexNode(latexContent.toString().trim(), OPENING_PAREN_DELIMITER, CLOSING_PAREN_DELIMITER),
                    scanner.position
                )
            }
            latexContent.append(scanner.peek())
            scanner.next()
        }
        noClosingParen = true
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
