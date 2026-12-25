package org.commonmark.parser

import org.commonmark.node.Node
import org.commonmark.parser.delimiter.DelimiterProcessor
import org.commonmark.parser.delimiter.DelimiterRun
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * Input that is slow to parse, or nested so deeply that the stack overflows, unless the parser guards against it. From
 * commonmark-java's `PathologicalTest`.
 */
class MaliciousInputTest {
    private val parser = Parser.builder().build()
    private val renderer = HtmlRenderer.builder().build()

    @Test
    fun delimitersAndBracketsWithoutACounterpart() {
        for (text in listOf("a_", "_a", "a]", "[a", "[ a_", "*a_")) {
            assertText("$text ".repeat(COUNT).trim())
        }
        assertText("a**b" + "c* ".repeat(COUNT).trim())
        assertText("[".repeat(COUNT) + "a" + "]".repeat(COUNT))
        assertText("[](".repeat(COUNT))
    }

    @Test
    fun linksAfterDelimitersWithoutACounterpart() {
        fun text(link: String) = "*a $link ".repeat(100_000).trim()
        assertRendered(text("[a](b)"), "<p>${text("<a href=\"b\">a</a>")}</p>\n")
    }

    @Test
    fun linksAfterOpeningBrackets() {
        for (opener in listOf("[", "![")) {
            val openers = opener.repeat(60_000)
            assertRendered(openers + "[a](b)".repeat(60_000), "<p>$openers${"<a href=\"b\">a</a>".repeat(60_000)}</p>\n")
        }
    }

    @Test
    fun nestedImagesWithoutADestination() {
        assertText("![".repeat(60_000) + "a" + "]".repeat(60_000))
    }

    @Test
    fun delimiterRunsOfDifferentLengths() {
        var calls = 0
        val processor = object : DelimiterProcessor {
            override val openingCharacter = '+'
            override val closingCharacter = '+'
            override val minLength = 1
            override fun process(openingRun: DelimiterRun, closingRun: DelimiterRun): Int {
                calls++
                return 0
            }
        }
        val parser = Parser.builder().customDelimiterProcessor(processor).build()
        parser.parse("+a ".repeat(1000) + (1..100).joinToString(" ") { "b" + "+".repeat(it) })
        // Each opener is only tried for a few kinds of closers and not for each of the 100 lengths
        assertTrue(calls <= 5000, "$calls calls")
    }

    @Test
    fun htmlWithoutAnEnd() {
        for (text in listOf("x <? >", "x <!-- >", "x <![CDATA[ >", "x <!A ")) {
            assertText(text.repeat(COUNT).trim())
        }
        assertText("<".repeat(COUNT))
        assertText("<a" + " a".repeat(4000))
    }

    @Test
    fun backticksOfDifferentLengths() {
        assertText((1..1000).joinToString("") { "`".repeat(it) + "x" })
    }

    @Test
    fun longMailAddress() {
        val email = "a@" + "a.".repeat(4000) + "a"
        assertRendered("<$email>", "<p><a href=\"mailto:$email\">$email</a></p>\n")
    }

    @Test
    fun paragraphOfLinesThatTryBlockStarts() {
        assertText("1\n".repeat(COUNT).trim())
    }

    @Test
    fun deeplyNestedInlines() {
        val sources = listOf(
            "*".repeat(COUNT) + "x" + "*".repeat(COUNT),
            "*".repeat(COUNT) + "x" + "*".repeat(COUNT) + "b*".repeat(COUNT),
            "*a ".repeat(COUNT) + " b*".repeat(COUNT),
            "![".repeat(COUNT) + "x" + "](u)".repeat(COUNT),
            "*![".repeat(COUNT) + "x" + "](u)*".repeat(COUNT),
            "![*".repeat(COUNT) + "x" + "*](u)".repeat(COUNT),
        )
        for (source in sources) {
            assertFast(source) {
                val document = parser.parse(source)
                assertTrue(depth(document) < 110)
                renderer.render(document)
            }
        }
    }

    @Test
    fun deeplyNestedBlocks() {
        for (source in listOf("> ".repeat(COUNT) + "a", "- ".repeat(COUNT) + "a")) {
            assertFast(source) {
                val document = parser.parse(source)
                assertTrue(depth(document) < 110)
                renderer.render(document)
            }
        }
    }

    @Test
    fun deeplyNestedInlinesWithoutALimit() {
        val parser = Parser.builder().maxInlineNesting(Int.MAX_VALUE).build()
        assertTrue(depth(parser.parse("*".repeat(COUNT) + "x" + "*".repeat(COUNT))) > 1000)
    }

    private fun assertText(text: String) {
        val escaped = text.replace("<", "&lt;").replace(">", "&gt;")
        assertRendered(text, "<p>$escaped</p>\n")
    }

    private fun assertRendered(source: String, expected: String) {
        assertFast(source) { assertEquals(expected, renderer.render(parser.parse(source))) }
    }

    /** The limit is generous, because without the guards it takes minutes. */
    private fun assertFast(source: String, block: () -> Unit) {
        val time = measureTime(block)
        assertTrue(time < 10.seconds, "Took $time: ${source.take(20)}")
    }

    /** The depth of the deepest node, determined without recursion. */
    private fun depth(document: Node): Int {
        var node = document
        var depth = 0
        var max = 0
        while (true) {
            val child = node.firstChild
            if (child != null) {
                node = child
                max = maxOf(max, ++depth)
                continue
            }
            while (node.next == null) {
                node = node.parent ?: return max
                depth--
            }
            node = node.next!!
        }
    }

    private companion object {
        const val COUNT = 20_000
    }
}
