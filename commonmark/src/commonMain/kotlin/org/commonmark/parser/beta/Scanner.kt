package org.commonmark.parser.beta

import org.commonmark.node.SourceSpan
import org.commonmark.parser.SourceLine
import org.commonmark.parser.SourceLines
import org.commonmark.text.Characters
import kotlin.require

/**
 * The Scanner class parses an input source line by line and provides character iteration and matching.
 *
 * It supports reading multi-line content character by character, with methods for parsing characters, matching content and
 * querying positions, for cases where source content needs to be scanned step by step.
 *
 * The constructor is internal; creating instances via the `of` method of the companion object is recommended.
 *
 * Features:
 * - Get the character or code point at the current position.
 * - Query the code point before the current position.
 * - Check whether there is a next character, or advance to the next character.
 * - Match a specific character, string or set of characters.
 * - Count consecutive matching characters.
 * - Find the position of a specific character or set of characters.
 * - Handle whitespace characters.
 * - Manage and restore the current position of the scanner.
 * - Get the content within a given range.
 *
 * This class is mainly intended for parsers or cases that process text line by line, and aims to make this more efficient and intuitive.
 */
class Scanner internal constructor(
    // Lines without newlines at the end. The scanner will yield `\n` between lines because they're significant for
    // parsing and the final output. There is no `\n` after the last line.
    private val lines: List<SourceLine>,
    // Which line we're at.
    private var lineIndex: Int,
    // The index within the line. If index == length(), we pretend that there's a `\n` and only advance after we yield
    // that.
    private var index: Int
) {
    // Current line or "" if at the end of the lines (using "" instead of null saves a null check)
    /**
     * The line currently being processed, or `""` if past the last line (or if there are no lines).
     * An empty string is used instead of `null` to avoid null checks.
     */
    private var line: SourceLine = SourceLine.of("", null)

    /**
     * The length of the line currently being processed.
     * Helps the scanner keep track of the number of characters in the current line while parsing the input string.
     * This variable may be updated dynamically during parsing to fit the content of different lines.
     */
    private var lineLength = 0

    init {
        if (!lines.isEmpty()) {
            checkPosition(lineIndex, index)
            setLine(lines[lineIndex])
        }
    }

    /**
     * Returns the character at the current position of the scanner.
     *
     * If the current position is within the current line, returns the character at the current index.
     * If the current position is past the current line but there are more lines, returns the newline character `\n`.
     * If already at the end of the last line in the file, returns the special end character `END`.
     *
     * @return the character at the current index, or a newline or the end character depending on the position.
     */
    fun peek(): Char {
        return if (index < lineLength) {
            line.content[index]
        } else {
            if (lineIndex < lines.size - 1) {
                '\n'
            } else {
                // Don't return a newline for the end of the last line
                END
            }
        }
    }

    /**
     * Gets the code point (Unicode code point) at the current scanner position, without moving the scanner.
     * If there is a high surrogate at the current position and a low surrogate at the next position,
     * computes and returns the corresponding supplementary code point (surrogate pair).
     * For a regular character, returns its code point value.
     * At the end of the last line, returns the predefined end marker code point.
     *
     * @return the code point at the current scanner position, or the end marker code point if at the end of the last line with no more code points.
     */
    fun peekCodePoint(): Int {
        if (index < lineLength) {
            val c = line.content[index]
            if (c.isHighSurrogate() && index + 1 < lineLength) {
                val low = line.content[index + 1]
                if (low.isLowSurrogate()) {
                    return Characters.toCodePoint(c, low)
                }
            }
            return c.code
        } else {
            return if (lineIndex < lines.size - 1) {
                '\n'.code
            } else {
                // Don't return a newline for the end of the last line
                END.code
            }
        }
    }

    /**
     * Gets the Unicode code point before the current position. If there is a valid previous character or surrogate pair, returns its Unicode code point;
     * if at the beginning of the first line, returns the code point of the end marker [END]; if at the beginning of any later line, returns the code point of the newline character `\n`.
     *
     * @return the previous Unicode code point, or '\n'.code or END.code if there is no valid previous character
     */
    fun peekPreviousCodePoint(): Int {
        if (index > 0) {
            val prev = index - 1
            val c: Char = line.content[prev]
            if (c.isLowSurrogate() && prev > 0) {
                val high: Char = line.content[prev - 1]
                if (high.isHighSurrogate()) {
                    return Characters.toCodePoint(high, c)
                }
            }
            return c.code
        } else {
            return if (lineIndex > 0) {
                '\n'.code
            } else {
                END.code
            }
        }
    }

    /**
     * Checks whether the scanner has more characters or lines to process.
     *
     * @return true if there are unprocessed characters or lines left in the scanner, false otherwise.
     */
    fun hasNext(): Boolean {
        return if (index < lineLength) {
            true
        } else {
            // No newline at the end of the last line
            lineIndex < lines.size - 1
        }
    }

    /**
     * Advances the current position of the scanner, moving to the next line if needed. If the current position exceeds the length of the current line, the scanner is moved to the next line.
     * If the last line has already been reached, sets an empty line and resets the current position to the beginning of the line.
     */
    fun next() {
        index++
        if (index > lineLength) {
            lineIndex++
            if (lineIndex < lines.size) {
                setLine(lines[lineIndex])
            } else {
                setLine(SourceLine.of("", null))
            }
            index = 0
        }
    }

    /**
     * Moves back by one character, to the end of the previous line if needed. Does nothing at the beginning of the input.
     */
    private fun prev() {
        if (index > 0) {
            index--
        } else if (lineIndex > 0) {
            lineIndex--
            // After the end of the input, the line index can be past the last line
            setLine(if (lineIndex < lines.size) lines[lineIndex] else SourceLine.of("", null))
            index = lineLength
        }
    }

    /**
     * Tries to match the next character of the scanner against the given character.
     * If it matches, advances the scanner to the next character and returns true; otherwise returns false without moving the scanner.
     *
     * @param c the character to match against the next character of the scanner
     * @return true if the character matched, false otherwise
     */
    fun next(c: Char): Boolean {
        if (peek() == c) {
            next()
            return true
        } else {
            return false
        }
    }

    /**
     * Checks whether the content at the current scanner position matches the given string, and consumes it if so.
     *
     * @param content the string to match.
     * @return true if the content at the current scanner position matched the given string and was consumed, false otherwise.
     */
    fun next(content: String): Boolean {
        if (index < lineLength && index + content.length <= lineLength) {
            // Can't use startsWith because it's not available on CharSequence
            for (i in 0..<content.length) {
                if (line.content[index + i] != content[i]) {
                    return false
                }
            }
            index += content.length
            return true
        } else {
            return false
        }
    }

    /**
     * Matches the given character and returns the number of consecutive matches.
     * Uses the internal `peek` method to check the current character; if it matches the given character, counts it and advances to the next character.
     *
     * @param c the character to match.
     * @return the number of consecutive matching characters.
     */
    fun matchMultiple(c: Char): Int {
        var count = 0
        while (peek() == c) {
            count++
            next()
        }
        return count
    }

    /**
     * Matches and counts the consecutive characters in the input that satisfy the given character matcher.
     *
     * @param matcher the matcher that defines the condition for whether a character matches.
     * @return the number of consecutive matching characters.
     */
    fun match(matcher: org.commonmark.text.CharMatcher): Int {
        var count = 0
        while (matcher.matches(peek())) {
            count++
            next()
        }
        return count
    }

    /**
     * Counts and returns the number of consecutive whitespace characters.
     *
     * Goes through the characters of the input until a non-whitespace character is found.
     * The following are whitespace characters:
     * - Space (' ')
     * - Tab ('\t')
     * - Newline ('\n')
     * - Vertical tab ('\u000B')
     * - Form feed ('\u000C')
     * - Carriage return ('\r')
     *
     * @return the number of consecutive whitespace characters
     */
    fun whitespace(): Int {
        var count = 0
        while (true) {
            when (peek()) {
                ' ', '\t', '\n', '\u000B', '\u000c', '\r' -> {
                    count++
                    next()
                }

                else -> return count
            }
        }
    }

    /**
     * Finds the given character in the input and returns the position of its first occurrence.
     * Advances the scanner to that character, or to the end of the input if it is not found.
     *
     * @param c the character to find.
     * @return the index of the character relative to where the current scan started, or -1 if the end of the input was reached without finding it.
     */
    fun find(c: Char): Int {
        var count = 0
        while (true) {
            val cur = peek()
            if (cur == END) {
                return -1
            } else if (cur == c) {
                return count
            }
            count++
            next()
        }
    }

    /**
     * Finds the position of the first character in the text that matches the given condition.
     * The condition is defined by the `matcher` parameter. The method searches from the current position across all
     * remaining lines, and advances the scanner to the matching character, or to the end of the input if there is none.
     *
     * @param matcher the condition for matching characters, must implement the `CharMatcher` interface.
     * @return the index of the first matching character relative to where the scan started, or -1 if there is no match.
     */
    fun find(matcher: org.commonmark.text.CharMatcher): Int {
        var count = 0
        while (true) {
            val c = peek()
            if (c == END) {
                return -1
            } else if (matcher.matches(c)) {
                return count
            }
            count++
            next()
        }
    }

    /**
     * Finds the nearest [c] at or before the current position and at or after [bound], and moves the scanner to it.
     *
     * The current character is included, matching [find], so an immediate match returns `0`. From the end of the input, a
     * match on the character immediately before the end returns `1`. A newline between lines can be matched. [END] is
     * skipped and never matches.
     *
     * The character at [bound] is examined too, and the search never moves before it. If there is no match, the scanner
     * is left at [bound]. On an empty input the search returns `-1`; the position at the beginning of that input is a
     * valid bound.
     *
     * @param c the character to find (including a newline)
     * @param bound inclusive lower bound, a position from this scanner
     * @return the number of characters moved backward, or `-1` if not found
     * @throws IllegalArgumentException if [bound] is after the current position or outside the input
     */
    fun findPrev(c: Char, bound: Position): Int = findPrev(bound) { it == c }

    /**
     * Finds the nearest character matched by [matcher] at or before the current position and at or after [bound], and
     * moves the scanner to it. See the other `findPrev` for the bound, [END], and a search with no match. [END] is not
     * passed to [matcher].
     *
     * @param matcher matcher applied to each character
     * @param bound inclusive lower bound, a position from this scanner
     * @return the number of characters moved backward, or `-1` if not found
     * @throws IllegalArgumentException if [bound] is after the current position or outside the input
     */
    fun findPrev(matcher: org.commonmark.text.CharMatcher, bound: Position): Int = findPrev(bound, matcher::matches)

    private inline fun findPrev(bound: Position, matches: (Char) -> Boolean): Int {
        checkLowerBound(bound)
        var count = 0
        while (true) {
            val cur = peek()
            if (cur != END && matches(cur)) {
                return count
            }
            val before = position
            if (before == bound) {
                return -1
            }
            prev()
            if (position == before) {
                return -1
            }
            count++
        }
    }

    /**
     * The current position of the scanner. Save it and set it again to go back.
     */
    // Don't expose the int index, because it would be good if we could switch input to a List<String> of lines later
    // instead of one contiguous String.
    var position: Position
        get() = Position(lineIndex, index)
        set(value) {
            checkPosition(value.lineIndex, value.index)
            lineIndex = value.lineIndex
            index = value.index
            setLine(lines[lineIndex])
        }

    /**
     * Returns the source lines between the given begin and end positions.
     *
     * @param begin the begin position, consisting of a line index and an index within the line
     * @param end the end position, consisting of a line index and an index within the line
     * @return the source lines representing the content from the begin position to the end position
     */
// For cases where the caller appends the result to a StringBuilder, we could offer another method to avoid some
    // unnecessary copying.
    fun getSource(begin: Position, end: Position): SourceLines {
        if (begin.lineIndex == end.lineIndex) {
            // Shortcut for the common case of the text from a single line
            val line = lines[begin.lineIndex]
            val newContent = line.content.subSequence(begin.index, end.index)
            var newSourceSpan: SourceSpan? = null
            val sourceSpan = line.sourceSpan
            if (sourceSpan != null) {
                newSourceSpan = sourceSpan.subSpan(begin.index, end.index)
            }
            return SourceLines.of(SourceLine.of(newContent, newSourceSpan))
        } else {
            val sourceLines: SourceLines = SourceLines.empty()

            val firstLine: SourceLine = lines[begin.lineIndex]
            sourceLines.addLine(firstLine.substring(begin.index, firstLine.content.length))

            // Lines between start and end (we are appending the full line)
            for (line in begin.lineIndex + 1..<end.lineIndex) {
                sourceLines.addLine(lines[line])
            }

            val lastLine: SourceLine = lines[end.lineIndex]
            sourceLines.addLine(lastLine.substring(0, end.index))
            return sourceLines
        }
    }

    /**
     * Sets the content of the line currently being processed.
     *
     * @param line the SourceLine instance containing the text content to set and its related information
     */
    private fun setLine(line: SourceLine) {
        this.line = line
        this.lineLength = line.content.length
    }

    /**
     * Checks whether the given line index and character index are within the valid range.
     *
     * @param lineIndex the line index, used to locate the text line to check.
     * @param index the character index, used to determine the position within the text line.
     * @throws IllegalArgumentException if the line index is out of range or the character index exceeds the length of the given line.
     */
    private fun checkPosition(lineIndex: Int, index: Int) {
        require(!(lineIndex < 0 || lineIndex >= lines.size)) { "Line index " + lineIndex + " out of range, number of lines: " + lines.size }
        val line = lines[lineIndex]
        require(
            !(index < 0 || index > line.content.length)
        ) { "Index " + index + " out of range, line length: " + line.content.length }
    }

    private fun checkLowerBound(bound: Position) {
        if (lines.isEmpty()) {
            require(bound.lineIndex == 0) { "Line index ${bound.lineIndex} out of range, number of lines: 0" }
            require(bound.index == 0) { "Index ${bound.index} out of range, line length: 0" }
        } else {
            checkPosition(bound.lineIndex, bound.index)
        }
        require(bound <= position) {
            "Bound line ${bound.lineIndex} index ${bound.index} is after the current position " +
                "line $lineIndex index $index"
        }
    }

    /**
     * Companion object of the scanner, providing helper methods and constants.
     */
    companion object {
        /**
         * Constant for the end character in the scanner. Its value is the Unicode null character '\u0000'.
         *
         * Used during scanning to mark the end position or as an empty placeholder. Can be used to check whether the end of the data stream has been reached.
         */
        const val END: Char = '\u0000'

        /**
         * Creates a new Scanner instance and initializes its state.
         *
         * @param lines the input SourceLines object, containing the lines of content to parse.
         * @return a new Scanner instance for scanning and parsing characters.
         */
        fun of(lines: SourceLines): Scanner {
            return Scanner(lines.lines, 0, 0)
        }
    }
}
