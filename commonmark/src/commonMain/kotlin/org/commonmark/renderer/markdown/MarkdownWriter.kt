package org.commonmark.renderer.markdown

import okio.IOException
import org.commonmark.text.CharMatcher

/**
 * Writer for Markdown (CommonMark) text.
 */
class MarkdownWriter(private val buffer: Appendable, private val lineSeparator: String) {
    constructor(out: Appendable) : this(out, "\n")

    private var blockSeparator = 0

    /**
     * @return the last character that was written
     */
    var lastChar: Char = 0.toChar()
        private set

    /**
     * @return whether we're at the line start (not counting any prefixes), i.e. after a [.line] or [.block].
     */
    var isAtLineStart: Boolean = true
        private set

    // Stacks of settings that affect various rendering behaviors. The common pattern here is that callers use "push" to
    // change a setting, render some nodes, and then "pop" the setting off the stack again to restore previous state.
    // ArrayDeque, not MutableList: removeLast() on a list becomes java.util.List.removeLast, which Android only has
    // from API 35.
    private val prefixes = ArrayDeque<String>()
    private val tight = ArrayDeque<Boolean>()
    private val rawEscapes = ArrayDeque<CharMatcher>()

    /**
     * Write the supplied string (raw/unescaped except if [.pushRawEscape] was used).
     */
    fun raw(s: String) {
        flushBlockSeparator()
        write(s, null)
    }

    /**
     * Write the supplied character (raw/unescaped except if [.pushRawEscape] was used).
     */
    fun raw(c: Char) {
        flushBlockSeparator()
        write(c)
    }

    /**
     * Write the supplied string with escaping.
     *
     * @param s      the string to write
     * @param escape which characters to escape
     */
    fun text(s: String, escape: CharMatcher?) {
        if (s.isEmpty()) {
            return
        }
        flushBlockSeparator()
        write(s, escape)

        lastChar = s[s.length - 1]
        this.isAtLineStart = false
    }

    /**
     * Write a newline (line terminator).
     */
    fun line() {
        writeLineSeparator()
        writePrefixes()
        this.isAtLineStart = true
    }

    /**
     * Enqueue a block separator to be written before the next text is written. Block separators are not written
     * straight away because if there are no more blocks to write we don't want a separator (at the end of the document).
     */
    fun block() {
        // Remember whether this should be a tight or loose separator now because tight could get changed in between
        // this and the next flush.
        blockSeparator = if (isTight()) 1 else 2
        this.isAtLineStart = true
    }

    /**
     * Push a prefix onto the top of the stack. All prefixes are written at the beginning of each line, until the
     * prefix is popped again.
     *
     * @param prefix the raw prefix string
     */
    fun pushPrefix(prefix: String) {
        prefixes.add(prefix)
    }

    /**
     * Write a prefix.
     *
     * @param prefix the raw prefix string to write
     */
    fun writePrefix(prefix: String) {
        val tmp = this.isAtLineStart
        raw(prefix)
        this.isAtLineStart = tmp
    }

    /**
     * Remove the last prefix from the top of the stack.
     */
    fun popPrefix() {
        prefixes.removeLast()
    }

    /**
     * Change whether blocks are tight or loose. Loose is the default where blocks are separated by a blank line. Tight
     * is where blocks are not separated by a blank line. Tight blocks are used in lists, if there are no blank lines
     * within the list.
     *
     *
     * Note that changing this does not affect block separators that have already been enqueued with [.block],
     * only future ones.
     */
    fun pushTight(tight: Boolean) {
        this.tight.add(tight)
    }

    /**
     * Remove the last "tight" setting from the top of the stack.
     */
    fun popTight() {
        this.tight.removeLast()
    }

    /**
     * Escape the characters matching the supplied matcher, in all text (text and raw). This might be useful to
     * extensions that add another layer of syntax, e.g. the tables extension that uses `|` to separate cells and needs
     * all `|` characters to be escaped (even in code spans).
     *
     * @param rawEscape the characters to escape in raw text
     */
    fun pushRawEscape(rawEscape: CharMatcher) {
        rawEscapes.add(rawEscape)
    }

    /**
     * Remove the last raw escape from the top of the stack.
     */
    fun popRawEscape() {
        rawEscapes.removeLast()
    }

    private fun write(s: String, escape: CharMatcher?) {
        try {
            if (rawEscapes.isEmpty() && escape == null) {
                // Normal fast path
                buffer.append(s)
            } else {
                append(s, escape)
            }
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        val length: Int = s.length
        if (length != 0) {
            lastChar = s[length - 1]
        }
        this.isAtLineStart = false
    }

    private fun writeLineSeparator() {
        try {
            buffer.append(lineSeparator)
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        lastChar = lineSeparator.last()
        this.isAtLineStart = false
    }

    private fun write(c: Char) {
        try {
            append(c, null)
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        lastChar = c
        this.isAtLineStart = false
    }

    private fun writePrefixes() {
        if (!prefixes.isEmpty()) {
            for (prefix in prefixes) {
                write(prefix, null)
            }
        }
    }

    /**
     * If a block separator has been enqueued with [.block] but not yet written, write it now.
     */
    private fun flushBlockSeparator() {
        if (blockSeparator != 0) {
            writeLineSeparator()
            writePrefixes()
            if (blockSeparator > 1) {
                writeLineSeparator()
                writePrefixes()
            }
            blockSeparator = 0
        }
    }

    @Throws(IOException::class)
    private fun append(s: String, escape: CharMatcher?) {
        // Append unescaped spans at once
        var start = 0
        for (i in s.indices) {
            if (needsEscaping(s[i], escape)) {
                buffer.append(s, start, i)
                appendEscaped(s[i])
                start = i + 1
            }
        }
        buffer.append(s, start, s.length)
    }

    @Throws(IOException::class)
    private fun append(c: Char, escape: CharMatcher?) {
        if (needsEscaping(c, escape)) {
            appendEscaped(c)
        } else {
            buffer.append(c)
        }
    }

    @Throws(IOException::class)
    private fun appendEscaped(c: Char) {
        if (c == '\n') {
            // Can't escape these with \, use numeric character reference
            buffer.append("&#10;")
        } else if (c == '\r') {
            buffer.append("&#13;")
        } else {
            buffer.append('\\')
            buffer.append(c)
        }
    }

    private fun isTight(): Boolean {
        return !tight.isEmpty() && tight.last()
    }

    private fun needsEscaping(c: Char, escape: CharMatcher?): Boolean {
        return (escape != null && escape.matches(c)) || rawNeedsEscaping(c)
    }

    private fun rawNeedsEscaping(c: Char): Boolean {
        if (rawEscapes.isEmpty()) {
            return false
        }
        for (rawEscape in rawEscapes) {
            if (rawEscape.matches(c)) {
                return true
            }
        }
        return false
    }
}
