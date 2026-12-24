package org.commonmark.ext.front.matter

import org.commonmark.parser.Parser
import kotlin.test.Test
import kotlin.test.assertEquals

class YamlFrontMatterExtensionTest {
    private val extensions = listOf(YamlFrontMatterExtension.create())
    private val parser = Parser.builder().extensions(extensions).build()

    @Test
    fun nonBreakingSpacesInLiteralsAreKept() {
        val visitor = YamlFrontMatterVisitor()
        parser.parse("---\na: |\n  b\u00A0\n---\n")!!.accept(visitor)

        assertEquals(listOf("b\u00A0"), visitor.data["a"])
    }
}
