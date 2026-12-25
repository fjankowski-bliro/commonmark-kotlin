package org.commonmark.internal.util

import okio.BufferedSource
import okio.ByteString.Companion.encodeUtf8
import okio.IOException


/**
 * Reads lines from a reader like [java.io.BufferedReader] but also returns the line terminators.
 *
 *
 * Line terminators can be either a line feed `"\n"`, carriage return `"\r"`, or a carriage return followed
 * by a line feed `"\r\n"`. Call [.getLineTerminator] after [.readLine] to obtain the
 * corresponding line terminator. If a stream has a line at the end without a terminator, [.getLineTerminator]
 * returns `null`.
 */
internal class LineReader(private val source: BufferedSource) {
    var lineTerminator: String? = null
        private set

    /**
     * Reads a line of text.
     * @return the line content, or null (if the stream has ended and there is no content)
     */
    @Throws(IOException::class)
    fun readLine(): String? {
        if (!source.request(1)) {
            lineTerminator = null
            return null
        }

        // CR and LF bytes are never part of a multi-byte UTF-8 sequence, so lines can be split before decoding.
        val end = source.indexOfElement(TERMINATOR_BYTES)
        if (end == -1L) {
            // The search has buffered everything up to the end of the stream.
            lineTerminator = null
            return source.readText(source.buffer.size)
        }

        val line = source.readText(end)
        lineTerminator = when {
            source.readByte() == '\n'.code.toByte() -> "\n"
            source.request(1) && source.buffer[0] == '\n'.code.toByte() -> {
                source.skip(1)
                "\r\n"
            }

            else -> "\r"
        }
        return line
    }
}

private val TERMINATOR_BYTES = "\r\n".encodeUtf8()
