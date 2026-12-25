package org.commonmark.renderer

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class HtmlRendererSafetyTest {
    private val parser = Parser.builder().build()

    @Test
    fun escapeHtml() {
        val renderer = HtmlRenderer.builder().escapeHtml(true).build()
        assertEquals(
            "<p>&lt;script&gt;alert(1)&lt;/script&gt;</p>\n<p>a &lt;img src=x onerror=&quot;alert(1)&quot;&gt;</p>\n",
            renderer.render(parser.parse("<script>alert(1)</script>\n\na <img src=x onerror=\"alert(1)\">"))
        )
    }

    @Test
    fun attributesAreAlwaysEscaped() {
        assertEquals(
            "<p><a href=\"/u&quot;onclick=&quot;x\" title=\"&quot;&gt;&lt;script&gt;\">a</a></p>\n",
            HtmlRenderer.builder().percentEncodeUrls(false).build()
                .render(parser.parse("[a](/u\"onclick=\"x '\"><script>')"))
        )
    }

    @Test
    fun sanitizeUrls() {
        val renderer = HtmlRenderer.builder().sanitizeUrls(true).build()
        for (url in listOf(
            "javascript:alert(1)", "JaVaScRiPt:alert(1)", "java&#115;cript:alert(1)", "javascript&colon;alert(1)",
            "<&#9;javascript:alert(1)>", "<java&#10;script:alert(1)>", "vbscript:x", "file:///etc/passwd",
        )) {
            assertEquals("<p><a rel=\"nofollow\" href=\"\">a</a></p>\n", renderer.render(parser.parse("[a]($url)")), url)
        }
        assertEquals("<p><img src=\"\" alt=\"a\" /></p>\n", renderer.render(parser.parse("![a](javascript:alert(1))")))
        assertEquals("<p><a rel=\"nofollow\" href=\"\">javascript:alert(1)</a></p>\n", renderer.render(parser.parse("<javascript:alert(1)>")))
        for (url in listOf("https://a.b/c", "mailto:a@b.c", "/a", "a")) {
            assertEquals("<p><a rel=\"nofollow\" href=\"$url\">a</a></p>\n", renderer.render(parser.parse("[a]($url)")))
        }
    }
}
