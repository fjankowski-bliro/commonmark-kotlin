package org.commonmark.ext.task.list.items

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import kotlin.test.Test
import kotlin.test.assertEquals

class TaskListItemsExtensionTest {
    private val extensions = listOf(TaskListItemsExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()
    private val renderer = HtmlRenderer.builder().extensions(extensions).build()

    @Test
    fun itemsWithCheckboxes() {
        assertRendered(
            "- [ ] a\n- [x] b",
            "<ul>\n<li><input type=\"checkbox\" disabled=\"\"> a</li>\n" +
                    "<li><input type=\"checkbox\" disabled=\"\" checked=\"\"> b</li>\n</ul>\n"
        )
    }

    @Test
    fun nonBreakingSpaceIsNoCheckbox() {
        assertRendered("- [\u00A0] a", "<ul>\n<li>[\u00A0] a</li>\n</ul>\n")
    }

    private fun assertRendered(markdown: String, expected: String) {
        assertEquals(expected, renderer.render(parser.parse(markdown)!!))
    }
}
