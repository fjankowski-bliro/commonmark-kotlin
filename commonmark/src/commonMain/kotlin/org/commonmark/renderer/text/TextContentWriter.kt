package org.commonmark.renderer.text

import okio.IOException

class TextContentWriter(
    private val buffer: Appendable,
    private val lineBreakRendering: LineBreakRendering
) {
    // ArrayDeque, not MutableList: removeLast() on a list becomes java.util.List.removeLast, which Android only has
    // from API 35.
    private val prefixes = ArrayDeque<String>()
    private val tight = ArrayDeque<Boolean>()

    private var blockSeparator: String? = null
    private var lastChar = 0.toChar()

    constructor(out: Appendable) : this(out, LineBreakRendering.COMPACT)

    fun whitespace() {
        if (lastChar.code != 0 && lastChar != ' ') {
            write(' ')
        }
    }

    fun colon() {
        if (lastChar.code != 0 && lastChar != ':') {
            write(':')
        }
    }

    fun line() {
        append('\n')
        writePrefixes()
    }

    fun block() {
        blockSeparator = if (lineBreakRendering === LineBreakRendering.STRIP) " " else  //
            if (lineBreakRendering === LineBreakRendering.COMPACT || isTight()) "\n" else "\n\n"
    }

    fun resetBlock() {
        blockSeparator = null
    }

    fun writeStripped(s: String) {
        write(s.replace(WHITESPACE, " "))
    }

    fun write(s: String) {
        flushBlockSeparator()
        append(s)
    }

    fun write(c: Char) {
        flushBlockSeparator()
        append(c)
    }

    /**
     * Push a prefix onto the top of the stack. All prefixes are written at the beginning of each line, until the prefix
     * is popped again.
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
        write(prefix)
    }

    /**
     * Remove the last prefix from the top of the stack.
     */
    fun popPrefix() {
        prefixes.removeLast()
    }

    /**
     * Change whether blocks are tight or loose. Loose is the default where blocks are separated by a blank line. Tight
     * is where blocks are not separated by a blank line. Tight blocks are used in lists if there are no blank lines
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

    private fun isTight(): Boolean {
        return !tight.isEmpty() && tight.last()
    }

    private fun writePrefixes() {
        for (i in prefixes.indices) {
            append(prefixes[i])
        }
    }

    /**
     * If a block separator has been enqueued with [.block] but not yet written, write it now.
     */
    private fun flushBlockSeparator() {
        blockSeparator?.let {
            for (separator in it) {
                append(separator)
                if (separator == '\n') {
                    writePrefixes()
                }
            }
            blockSeparator = null
        }
    }

    private fun append(s: String) {
        try {
            buffer.append(s)
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        val length: Int = s.length
        if (length != 0) {
            lastChar = s[length - 1]
        }
    }

    private fun append(c: Char) {
        try {
            buffer.append(c)
        } catch (e: IOException) {
            throw RuntimeException(e)
        }

        lastChar = c
    }

    private companion object {
        // Java's `\s`. In Kotlin/JS it would include more, such as non-breaking spaces.
        private val WHITESPACE = Regex("[ \\t\\n\\u000B\\f\\r]+")
    }
}
