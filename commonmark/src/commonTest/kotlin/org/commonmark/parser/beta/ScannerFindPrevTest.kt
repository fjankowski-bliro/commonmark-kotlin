package org.commonmark.parser.beta

import org.commonmark.parser.SourceLine
import org.commonmark.parser.SourceLines
import org.commonmark.text.AsciiMatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ScannerFindPrevTest {
    @Test
    fun findsTheNearestMatch() {
        val scanner = scannerOf("abXcdX")
        val start = scanner.position
        repeat(4) { scanner.next() }

        assertEquals(2, scanner.findPrev('X', start))
        assertEquals('X', scanner.peek())
        assertEquals(0, scanner.findPrev('X', start))
        assertEquals(-1, scanner.findPrev('z', start))
        assertEquals(start, scanner.position)
    }

    @Test
    fun searchesAcrossLinesUpToTheBound() {
        val scanner = scannerOf("aXb", "cYd")
        val start = scanner.position
        repeat(3) { scanner.next() }
        val lineBreak = scanner.position
        repeat(4) { scanner.next() }
        val end = scanner.position

        assertEquals(4, scanner.findPrev('\n', start))
        assertEquals(lineBreak, scanner.position)
        scanner.position = end
        assertEquals(-1, scanner.findPrev('X', lineBreak))
        assertEquals(lineBreak, scanner.position)
        scanner.position = end
        assertEquals(6, scanner.findPrev(AsciiMatcher.builder().c('X').build(), start))
    }

    @Test
    fun theEndOfTheInputNeverMatches() {
        val scanner = scannerOf("a")
        val start = scanner.position
        scanner.next()
        assertEquals(-1, scanner.findPrev(Scanner.END, start))

        val empty = Scanner.of(SourceLines.empty())
        assertEquals(-1, empty.findPrev('a', empty.position))
    }

    @Test
    fun boundMustNotBeAfterThePosition() {
        val scanner = scannerOf("ab")
        val start = scanner.position
        scanner.next()
        val later = scanner.position
        scanner.position = start
        assertFailsWith<IllegalArgumentException> { scanner.findPrev('a', later) }
        assertEquals(start, scanner.position)
    }

    private fun scannerOf(vararg lines: String) =
        Scanner.of(SourceLines.of(lines.map { SourceLine.of(it, null) }))
}
