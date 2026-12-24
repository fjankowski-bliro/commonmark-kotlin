package org.commonmark.internal

import okio.Buffer
import okio.IOException
import okio.Source
import okio.Timeout
import okio.buffer
import org.commonmark.internal.util.LineReader
import org.commonmark.node.Node
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * The expected results are those of commonmark-java's `parseReader(new InputStreamReader(input, UTF_8))`.
 */
class ParseReaderTest {
    private val parser = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
    private val renderer = HtmlRenderer.builder().build()

    /** Hands out one byte per read, so that characters and line terminators are split across reads. */
    private class OneByteSource(bytes: ByteArray) : Source {
        private val data = Buffer().write(bytes)
        var closed = false

        override fun read(sink: Buffer, byteCount: Long): Long = data.read(sink, minOf(byteCount, 1L))

        override fun timeout(): Timeout = Timeout.NONE

        override fun close() {
            closed = true
        }
    }

    private fun sources(bytes: ByteArray) = listOf(Buffer().write(bytes), OneByteSource(bytes).buffer())

    @Test
    fun malformedInputIsReplaced() {
        // How many replacement characters there are for longer malformed sequences depends on the platform
        val cases = listOf(
            "636166E9" to "caf\uFFFD",
            "80" to "\uFFFD",
            "C241" to "\uFFFDA",
            "F09F98" to "\uFFFD",
            "F09F98F09F9880" to "\uFFFD\uD83D\uDE00",
            "EFBBBF61" to "\uFEFFa",
            "610062" to "a\u0000b"
        )
        for ((hex, expected) in cases) {
            val bytes = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            for (source in sources(bytes)) {
                assertEquals(expected, LineReader(source).readLine(), hex)
            }
        }
    }

    @Test
    fun linesAndTerminators() {
        // U+1000A and U+1000D must not be mistaken for line terminators
        val text = "a\uD800\uDC0Ab\uD800\uDC0D\n\r\r\nc\r\uD83D\uDE00\r"
        for (source in sources(text.encodeToByteArray())) {
            val reader = LineReader(source)
            val lines = generateSequence { reader.readLine()?.let { it to reader.lineTerminator } }.toList()
            assertEquals(
                listOf(
                    "a\uD800\uDC0Ab\uD800\uDC0D" to "\n",
                    "" to "\r",
                    "" to "\r\n",
                    "c" to "\r",
                    "\uD83D\uDE00" to "\r"
                ),
                lines
            )
            assertNull(reader.lineTerminator)
        }
    }

    @Test
    fun emptyInput() {
        for (source in sources(ByteArray(0))) {
            val document = parser.parseReader(source)
            assertNull(document.firstChild)
        }
    }

    @Test
    fun sourceSpansCountUtf16Units() {
        val text = "\uFEFF# a\r\n\r\n*\uD83D\uDE00* b \uD800\uDC0A c\r> d\u0000\r"
        for (source in sources(text.encodeToByteArray())) {
            val document = parser.parseReader(source)
            assertEquals(
                "<p>\uFEFF# a</p>\n<p><em>\uD83D\uDE00</em> b \uD800\uDC0A c</p>\n" +
                        "<blockquote>\n<p>d\uFFFD</p>\n</blockquote>\n",
                renderer.render(document)
            )
            assertEquals(
                "Document(Paragraph 0,0,0,4(Text 0,0,0,4())" +
                        "Paragraph 2,0,8,11(Emphasis 2,0,8,4(Text 2,1,9,2())Text 2,4,12,7())" +
                        "BlockQuote 3,0,20,4(Paragraph 3,2,22,2(Text 3,2,22,2())))",
                spans(document)
            )
        }
    }

    @Test
    fun sourceIsNotClosed() {
        val source = OneByteSource("a\rb".encodeToByteArray())
        parser.parseReader(source.buffer())
        assertFalse(source.closed)
    }

    @Test
    fun exceptionsOfTheSourcePropagate() {
        // Fails in the middle of a line, and when looking for the LF after a CR
        for (start in listOf("a", "a\r")) {
            val data = Buffer().writeUtf8(start)
            val source = object : Source {
                override fun read(sink: Buffer, byteCount: Long): Long {
                    if (data.exhausted()) throw IOException("broken")
                    return data.read(sink, byteCount)
                }

                override fun timeout(): Timeout = Timeout.NONE

                override fun close() {}
            }
            assertFailsWith<IOException> { parser.parseReader(source.buffer()) }
        }
    }

    private fun spans(node: Node): String {
        val spans = node.getSourceSpans().joinToString("") { " ${it.lineIndex},${it.columnIndex},${it.inputIndex},${it.length}" }
        val children = generateSequence(node.firstChild) { it.next }.joinToString("") { spans(it) }
        return "${node::class.simpleName}$spans($children)"
    }
}
