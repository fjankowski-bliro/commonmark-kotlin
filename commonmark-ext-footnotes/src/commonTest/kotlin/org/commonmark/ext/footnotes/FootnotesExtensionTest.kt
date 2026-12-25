package org.commonmark.ext.footnotes

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class FootnotesExtensionTest {
    private val extensions = listOf(FootnotesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun linkAroundAFootnoteIsText() {
        val html = renderer.render(parser.parse("[a [^1]](/b)\n\n[^1]: c"))

        assertEquals(
            "<p>[a <sup class=\"footnote-ref\"><a href=\"#fn-1\" id=\"fnref-1\" data-footnote-ref>1</a></sup>](/b)</p>",
            html.lines().first()
        )
    }

    @Test
    fun bracketsInLabels() {
        fun reference(label: String) =
            renderer.render(parser.parse("$label\n\n[^a\\[b]: x\n[^c]: y\n[^a\\[&#93;]: z")).lines().first().contains("footnote-ref")

        assertTrue(reference("[^a\\[b]"))
        assertTrue(reference("[^a\\[&#93;]"))
        assertTrue(reference("[^a\\[&#93;][d]"))
        assertTrue(reference("[[^c]][d]"))
        assertTrue(reference("[^[^c]][d]"))
        assertFalse(reference("[^c\\]]"))
        assertFalse(reference("[^[c]]"))
    }

    @Test
    fun deeplyNestedBracketsAreFast() {
        val source = "[".repeat(150_000) + "a" + "][b]".repeat(150_000)
        // Generous, because it takes much longer if the text of each pair of brackets is extracted
        val time = measureTime {
            assertEquals("<p>$source</p>\n", renderer.render(parser.parse(source)))
        }
        assertTrue(time < 10.seconds, "Took $time")
    }

    @Test
    fun severalAndNestedFootnotes() {
        assertRendered(
            "a[^1] b[^2] c[^1]\n" +
                "\n" +
                "[^1]: one[^3]\n" +
                "[^2]: two\n" +
                "[^3]: three[^4]\n" +
                "[^4]: four[^1]\n",
            "<p>a<sup class=\"footnote-ref\"><a href=\"#fn-1\" id=\"fnref-1\" data-footnote-ref>1</a></sup> " +
                "b<sup class=\"footnote-ref\"><a href=\"#fn-2\" id=\"fnref-2\" data-footnote-ref>2</a></sup> " +
                "c<sup class=\"footnote-ref\"><a href=\"#fn-1\" id=\"fnref-1-2\" " +
                "data-footnote-ref>1</a></sup></p>\n" +
                "<section class=\"footnotes\" data-footnotes>\n" +
                "<ol>\n" +
                "<li id=\"fn-1\">\n" +
                "<p>one<sup class=\"footnote-ref\"><a href=\"#fn-3\" id=\"fnref-3\" data-footnote-ref>3</a></sup> " +
                "<a href=\"#fnref-1\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"1\" aria-label=\"Back to reference 1\">↩</a> <a href=\"#fnref-1-2\" " +
                "class=\"footnote-backref\" data-footnote-backref data-footnote-backref-idx=\"1-2\" " +
                "aria-label=\"Back to reference 1-2\"><sup class=\"footnote-ref\">2</sup>↩</a> <a " +
                "href=\"#fnref-1-3\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"1-3\" aria-label=\"Back to reference 1-3\"><sup " +
                "class=\"footnote-ref\">3</sup>↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn-2\">\n" +
                "<p>two <a href=\"#fnref-2\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"2\" aria-label=\"Back to reference 2\">↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn-3\">\n" +
                "<p>three<sup class=\"footnote-ref\"><a href=\"#fn-4\" id=\"fnref-4\" " +
                "data-footnote-ref>4</a></sup> <a href=\"#fnref-3\" class=\"footnote-backref\" " +
                "data-footnote-backref data-footnote-backref-idx=\"3\" aria-label=\"Back to reference " +
                "3\">↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn-4\">\n" +
                "<p>four<sup class=\"footnote-ref\"><a href=\"#fn-1\" id=\"fnref-1-3\" " +
                "data-footnote-ref>1</a></sup> <a href=\"#fnref-4\" class=\"footnote-backref\" " +
                "data-footnote-backref data-footnote-backref-idx=\"4\" aria-label=\"Back to reference " +
                "4\">↩</a></p>\n" +
                "</li>\n" +
                "</ol>\n" +
                "</section>\n"
        )
    }

    @Test
    fun nestedFootnotesAreNumberedBreadthFirst() {
        val html = renderer.render(parser.parse("a[^a] b[^b]\n\n[^a]: one[^c]\n[^b]: two[^d]\n[^c]: three\n[^d]: four\n"))

        assertEquals(
            listOf("one", "two", "three", "four"),
            Regex("<li id=[^>]*>\n<p>([a-z]+)").findAll(html).map { it.groupValues[1] }.toList()
        )
    }

    @Test
    fun nestedInlineFootnotes() {
        assertRendered(
            "x^[outer ^[inner] and[^n]]\n" +
                "\n" +
                "[^n]: note^[deep]\n",
            "<p>x<sup class=\"footnote-ref\"><a href=\"#fn1\" id=\"fnref1\" " +
                "data-footnote-ref>1</a></sup></p>\n" +
                "<section class=\"footnotes\" data-footnotes>\n" +
                "<ol>\n" +
                "<li id=\"fn1\">\n" +
                "<p>outer <sup class=\"footnote-ref\"><a href=\"#fn2\" id=\"fnref2\" " +
                "data-footnote-ref>2</a></sup> and<sup class=\"footnote-ref\"><a href=\"#fn-n\" id=\"fnref-n\" " +
                "data-footnote-ref>3</a></sup> <a href=\"#fnref1\" class=\"footnote-backref\" " +
                "data-footnote-backref data-footnote-backref-idx=\"1\" aria-label=\"Back to reference " +
                "1\">↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn2\">\n" +
                "<p>inner <a href=\"#fnref2\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"2\" aria-label=\"Back to reference 2\">↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn-n\">\n" +
                "<p>note<sup class=\"footnote-ref\"><a href=\"#fn4\" id=\"fnref4\" data-footnote-ref>4</a></sup> " +
                "<a href=\"#fnref-n\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"3\" aria-label=\"Back to reference 3\">↩</a></p>\n" +
                "</li>\n" +
                "<li id=\"fn4\">\n" +
                "<p>deep <a href=\"#fnref4\" class=\"footnote-backref\" data-footnote-backref " +
                "data-footnote-backref-idx=\"4\" aria-label=\"Back to reference 4\">↩</a></p>\n" +
                "</li>\n" +
                "</ol>\n" +
                "</section>\n"
        )
    }

    private fun assertRendered(markdown: String, expected: String) {
        val extensions = listOf(FootnotesExtension.builder().inlineFootnotes(true).build())
        val parser = Parser.builder().extensions(extensions).build()
        val renderer = HtmlRenderer.builder().extensions(extensions).build()
        assertEquals(expected, renderer.render(parser.parse(markdown)))
    }
}
