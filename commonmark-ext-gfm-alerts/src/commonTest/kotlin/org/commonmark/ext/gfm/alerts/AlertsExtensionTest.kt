package org.commonmark.ext.gfm.alerts

import org.commonmark.Extension
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.LineBreakRendering
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AlertsExtensionTest {
    private val default = AlertsExtension.create()
    private val customTitles = AlertsExtension.builder().allowCustomTitles(true).build()
    private val nested = AlertsExtension.builder().allowNestedAlerts(true).build()

    @Test
    fun standardTypes() {
        for ((type, title) in AlertsExtension.STANDARD_TYPES) {
            assertRendered("> [!$type]\n> *a*\n>\n> - b", alert(type, title, "<p><em>a</em></p>\n<ul>\n<li>b</li>\n</ul>\n"))
        }
        assertRendered("> [!note]\n> a", alert("NOTE", "Note", "<p>a</p>\n"))
    }

    @Test
    fun markerHasToBeOnItsOwnLine() {
        assertRendered("> [!NOTE] a", "<blockquote>\n<p>[!NOTE] a</p>\n</blockquote>\n")
        assertRendered("> [!NOTE]\u00A0", "<blockquote>\n<p>[!NOTE]\u00A0</p>\n</blockquote>\n")
        assertRendered("> [!OTHER]\n> a", "<blockquote>\n<p>[!OTHER]\na</p>\n</blockquote>\n")
    }

    @Test
    fun emptyLinesBeforeTheMarker() {
        assertRendered(">\n>  \n> [!TIP]\n> a", alert("TIP", "Tip", "<p>a</p>\n"))
    }

    @Test
    fun noLazyContinuationAfterTheMarker() {
        assertRendered("> [!NOTE]\na", alert("NOTE", "Note", "") + "<p>a</p>\n")
    }

    @Test
    fun titles() {
        assertRendered("> [!NOTE]  a *b*  \n> c", alert("NOTE", "a <em>b</em>", "<p>c</p>\n"), customTitles)
        assertRendered("> [!NOTE]a *b\n> c*", alert("NOTE", "a *b", "<p>c*</p>\n"), customTitles)
        assertRendered("> [!NOTE]  \n> c", alert("NOTE", "Note", "<p>c</p>\n"), customTitles)
    }

    @Test
    fun alertsInOtherBlocks() {
        val source = "- > [!TIP]\n  > a"
        assertRendered(source, "<ul>\n<li>\n<blockquote>\n<p>[!TIP]\na</p>\n</blockquote>\n</li>\n</ul>\n")
        assertRendered(source, "<ul>\n<li>\n" + alert("TIP", "Tip", "<p>a</p>\n") + "</li>\n</ul>\n", nested)
    }

    @Test
    fun types() {
        val extension = AlertsExtension.builder()
            .setAllowedTypes(mapOf("TIP" to "Hint"))
            .addCustomType("BUG", "Known <bug>")
            .build()
        assertRendered("> [!TIP]", alert("TIP", "Hint", ""), extension)
        assertRendered("> [!BUG]", alert("BUG", "Known &lt;bug&gt;", ""), extension)
        assertRendered("> [!NOTE]", "<blockquote>\n<p>[!NOTE]</p>\n</blockquote>\n", extension)

        val builder = AlertsExtension.builder()
        assertFailsWith<IllegalArgumentException> { builder.addCustomType("info", "Info") }
        assertFailsWith<IllegalArgumentException> { builder.addCustomType("", "Info") }
        assertFailsWith<IllegalArgumentException> { builder.addCustomType("INFO", "") }
        assertFailsWith<IllegalArgumentException> { builder.setAllowedTypes(emptyMap()) }
    }

    @Test
    fun markdownRoundTrip() {
        val markdown = "> [!NOTE] a *b*\n> c\n> \n> - d\n\n> [!TIP]\n\ne\n"
        val renderer = MarkdownRenderer.builder().extensions(listOf(customTitles)).build()
        assertEquals(markdown, renderer.render(parse(markdown, customTitles)))
    }

    @Test
    fun text() {
        val document = parse("> [!NOTE]\n> a\n\nb", default)
        fun render(lineBreaks: LineBreakRendering) =
            TextContentRenderer.builder().extensions(listOf(default)).lineBreakRendering(lineBreaks).build().render(document)
        assertEquals("Note: a b", render(LineBreakRendering.STRIP))
        assertEquals("Note\na\nb", render(LineBreakRendering.COMPACT))
        assertEquals("Note\n\na\n\nb", render(LineBreakRendering.SEPARATE_BLOCKS))
    }

    private fun alert(type: String, title: String, body: String): String {
        val name = type.lowercase()
        return "<div class=\"markdown-alert markdown-alert-$name\" data-alert-type=\"$name\">\n" +
                "<p class=\"markdown-alert-title\">$title</p>\n$body</div>\n"
    }

    private fun parse(markdown: String, extension: Extension) =
        Parser.builder().extensions(listOf(extension)).build().parse(markdown)

    private fun assertRendered(markdown: String, expected: String, extension: Extension = default) {
        val renderer = HtmlRenderer.builder().extensions(listOf(extension)).build()
        assertEquals(expected, renderer.render(parse(markdown, extension)))
    }
}
