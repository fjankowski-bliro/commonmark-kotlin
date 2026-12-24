package org.commonmark.ext.gfm.tables

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentRenderer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TablesExtensionTest {
    private val extensions = listOf(TablesExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val htmlRenderer = HtmlRenderer.builder().extensions(extensions).build()
    private val textRenderer = TextContentRenderer.builder().extensions(extensions).build()
    private val markdownRenderer = MarkdownRenderer.builder().extensions(extensions).build()

    @Test
    fun alignment() {
        assertRendered(
            "|a|b|c|d|\n|:--|:-:|--:|---|\n|1|2|3|4|",
            "<table>\n<thead>\n<tr>\n<th align=\"left\">a</th>\n<th align=\"center\">b</th>\n<th align=\"right\">c</th>\n<th>d</th>\n</tr>\n</thead>\n<tbody>\n<tr>\n<td align=\"left\">1</td>\n<td align=\"center\">2</td>\n<td align=\"right\">3</td>\n<td>4</td>\n</tr>\n</tbody>\n</table>\n",
            "a| b| c| d\n1| 2| 3| 4",
            "|a|b|c|d|\n|:---|:---:|---:|---|\n|1|2|3|4|\n"
        )
    }

    @Test
    fun escapedPipes() {
        assertRendered(
            "|a\\|b|c|\n|---|---|\n|d|`e\\|f`|",
            "<table>\n<thead>\n<tr>\n<th>a|b</th>\n<th>c</th>\n</tr>\n</thead>\n<tbody>\n<tr>\n<td>d</td>\n<td><code>e|f</code></td>\n</tr>\n</tbody>\n</table>\n",
            "a|b| c\nd| \"e|f\"",
            "|a\\|b|c|\n|---|---|\n|d|`e\\|f`|\n"
        )
    }

    @Test
    fun rowsWithTooFewAndTooManyCells() {
        assertRendered(
            "|a|b|\n|---|---|\n|1|\n|2|3|4|",
            "<table>\n<thead>\n<tr>\n<th>a</th>\n<th>b</th>\n</tr>\n</thead>\n<tbody>\n<tr>\n<td>1</td>\n<td></td>\n</tr>\n<tr>\n<td>2</td>\n<td>3</td>\n</tr>\n</tbody>\n</table>\n",
            "a| b\n1| \n2| 3",
            "|a|b|\n|---|---|\n|1||\n|2|3|\n"
        )
    }

    @Test
    fun tooManyCells() {
        // Omitted cells count too, because they result in an empty cell
        val source = "A|B|C\n-|-|-\n1|2\nbad"
        fun parse(maxCells: Int?) {
            val extension = TablesExtension.builder().maxCells(maxCells).build()
            Parser.builder().extensions(listOf(extension)).build().parse(source)
        }
        assertFailsWith<IllegalArgumentException> { parse(6) }
        parse(9)
        parse(null)
    }

    private fun assertRendered(markdown: String, html: String, text: String, renderedMarkdown: String) {
        val document = parser.parse(markdown)
        assertEquals(html, htmlRenderer.render(document))
        assertEquals(text, textRenderer.render(document))
        assertEquals(renderedMarkdown, markdownRenderer.render(document))
    }
}
