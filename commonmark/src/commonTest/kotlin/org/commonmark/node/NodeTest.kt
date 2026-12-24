package org.commonmark.node

import kotlin.test.Test
import kotlin.test.assertSame

class NodeTest {
    private val first = Text("a")
    private val last = Text("b")
    private val emphasis = Emphasis("*").apply {
        appendChild(first)
        appendChild(last)
    }
    private val block = Paragraph()

    // As in commonmark-java, only appendChild and prependChild reject a block within an inline node
    @Test
    fun blockCanBeInsertedAfterTheLastInline() {
        last.insertAfter(block)
        assertSame(block, emphasis.lastChild)
        assertSame(emphasis, block.parent)
    }

    @Test
    fun blockCanBeInsertedBeforeTheFirstInline() {
        first.insertBefore(block)
        assertSame(block, emphasis.firstChild)
    }

    @Test
    fun blockBetweenInlinesCanBeUnlinked() {
        first.insertAfter(block)
        block.unlink()
        assertSame(last, first.next)
        assertSame(first, last.previous)
    }
}
