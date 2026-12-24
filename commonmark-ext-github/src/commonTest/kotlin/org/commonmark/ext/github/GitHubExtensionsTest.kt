package org.commonmark.ext.github

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertContains

class GitHubExtensionsTest {
    private val extensions = GitHubExtensions.create()
    private val markdown = "|a|\n|---|\n|~~b~~|\n\n- [x] https://example.com\n\n> [!NOTE]\n> c[^1]\n\n[^1]: d\n"
    private val document = Parser.builder().extensions(extensions).build().parse(markdown)

    @Test
    fun allExtensionsAreIncluded() {
        val html = HtmlRenderer.builder().extensions(extensions).build().render(document)
        val features = listOf(
            "<th>a</th>", "<del>b</del>", "type=\"checkbox\"", "<a href=\"https://example.com\">",
            "markdown-alert-note", "class=\"footnote-ref\"",
        )
        features.forEach { assertContains(html, it) }
    }

    @Test
    fun markdownIsRendered() {
        val rendered = MarkdownRenderer.builder().extensions(extensions).build().render(document)
        listOf("~~b~~", "- [x] ", "> [!NOTE]\n> c[^1]", "[^1]: d").forEach { assertContains(rendered, it) }
    }
}
