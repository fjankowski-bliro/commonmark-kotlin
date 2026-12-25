package org.commonmark.internal.inline

import org.commonmark.node.Link
import org.commonmark.node.Text
import org.commonmark.parser.SourceLines
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.InlineParserState
import org.commonmark.parser.beta.ParsedInline
import org.commonmark.parser.beta.Scanner
import org.commonmark.text.AsciiMatcher

/**
 * Attempt to parse an autolink (URL or email in pointy brackets).
 */
internal class AutolinkInlineParser : InlineContentParser {

    override fun tryParse(inlineParserState: InlineParserState): ParsedInline? {
        val scanner: Scanner = inlineParserState.scanner()
        scanner.next()
        val textStart = scanner.position
        if (scanner.find(ANGLE_BRACKETS) > 0) {
            if (scanner.peek() != '>') {
                return ParsedInline.none()
            }

            val textSource: SourceLines = scanner.getSource(textStart, scanner.position)
            val content = textSource.content
            scanner.next()

            var destination: String? = null
            if (URI.matches(content)) {
                destination = content
            } else if (isEmail(content)) {
                destination = "mailto:$content"
            }

            if (destination != null) {
                val link = Link(destination, null)
                val text = Text(content)
                text.sourceSpans = textSource.sourceSpans
                link.appendChild(text)
                return ParsedInline.of(link, scanner.position)
            }
        }
        return ParsedInline.none()
    }

    class Factory : InlineContentParserFactory {
        override val triggerCharacters: Set<Char>
            get() = setOf('<')

        override fun create(): InlineContentParser {
            return AutolinkInlineParser()
        }
    }

    companion object {
        private val URI = Regex("^[a-zA-Z][a-zA-Z0-9.+-]{1,31}:[^<>\u0000-\u0020]*$")

        private val ANGLE_BRACKETS = AsciiMatcher.builder().c('<').c('>').build()
        private val LETTER_OR_DIGIT = AsciiMatcher.builder().range('a', 'z').range('A', 'Z').range('0', '9').build()
        private val EMAIL_LOCAL_PART = LETTER_OR_DIGIT.newBuilder().anyOf(".!#$%&'*+/=?^_`{|}~-").build()

        // Not a regex: the one in the spec overflows the stack for domains with many labels, and the possessive quantifier
        // that avoids it doesn't exist in JS.
        private fun isEmail(s: String): Boolean {
            val at = s.indexOf('@')
            return at > 0 && s.substring(0, at).all(EMAIL_LOCAL_PART::matches) &&
                    s.substring(at + 1).split('.').all { label ->
                        label.length in 1..63 && label.all { it == '-' || LETTER_OR_DIGIT.matches(it) } &&
                                label.first() != '-' && label.last() != '-'
                    }
        }
    }
}
