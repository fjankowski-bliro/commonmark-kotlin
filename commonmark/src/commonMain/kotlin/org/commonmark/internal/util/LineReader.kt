package org.commonmark.internal.util

import okio.BufferedSource
import okio.ByteString.Companion.encodeUtf8
import okio.Closeable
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
internal class LineReader(private var source: BufferedSource?) : Closeable {
    var lineTerminator: String? = null
        private set

    /**
     * Reads a line of text.
     * @return the line content, or null (if the stream has ended and there is no content)
     */
    @Throws(IOException::class)
    fun readLine(): String? {
        val src = source ?: return null
        if (!src.request(1)) {
            lineTerminator = null
            return null
        }

        // CR and LF bytes are never part of a multi-byte UTF-8 sequence, so lines can be split before decoding.
        val end = src.indexOfElement(TERMINATOR_BYTES)
        if (end == -1L) {
            // The search has buffered everything up to the end of the stream.
            lineTerminator = null
            return src.readText(src.buffer.size)
        }

        val line = src.readText(end)
        lineTerminator = when {
            src.readByte() == '\n'.code.toByte() -> "\n"
            src.request(1) && src.buffer[0] == '\n'.code.toByte() -> {
                src.skip(1)
                "\r\n"
            }

            else -> "\r"
        }
        return line
    }

    override fun close() {
        source?.close()
        source = null
    }
}

private val TERMINATOR_BYTES = "\r\n".encodeUtf8()
