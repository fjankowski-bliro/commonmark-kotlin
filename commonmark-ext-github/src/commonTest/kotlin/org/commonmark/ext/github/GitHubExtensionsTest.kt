package org.commonmark.ext.github

import org.commonmark.Extension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.Text
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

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
    fun sourceSpansOfLinksInTaskListsAreExact() {
        for (extensions in listOf(extensions, extensions.reversed())) {
            assertEquals(listOf("a &amp; ", "https://e.f"), sources("- [x] a &amp; https://e.f", extensions))
            assertEquals(listOf("https://e.f", " b"), sources("- [ ]  https://e.f b", extensions))
        }
    }

    @Test
    fun sourceSpansOfLinksInTablesAreExact() {
        for (extensions in listOf(extensions, extensions.reversed())) {
            assertEquals(
                listOf("a", "x \\| &amp; ", "www.a.io", " y"),
                sources("|a|\n|---|\n|x \\| &amp; www.a.io y|", extensions)
            )
        }
    }

    /** The source of each link and of the texts around them, by their source spans. */
    private fun sources(markdown: String, extensions: List<Extension>): List<String> {
        val parser = Parser.builder().extensions(extensions).includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
        val sources = mutableListOf<String>()
        parser.parse(markdown).accept(object : AbstractVisitor() {
            override fun visit(link: Link) = add(link)
            override fun visit(text: Text) = add(text)
            private fun add(node: Node) {
                node.sourceSpans.forEach { sources.add(markdown.substring(it.inputIndex, it.inputIndex + it.length)) }
            }
        })
        return sources
    }

    @Test
    fun markdownIsRendered() {
        val rendered = MarkdownRenderer.builder().extensions(extensions).build().render(document)
        listOf("~~b~~", "- [x] ", "> [!NOTE]\n> c[^1]", "[^1]: d").forEach { assertContains(rendered, it) }
    }
}
