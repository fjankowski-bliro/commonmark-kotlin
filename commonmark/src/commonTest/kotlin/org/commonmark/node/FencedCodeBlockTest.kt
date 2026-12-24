package org.commonmark.node

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FencedCodeBlockTest {
    private val block = FencedCodeBlock()

    @Test
    fun fencesHaveAtLeastThreeCharacters() {
        assertFailsWith<IllegalArgumentException> { block.openingFenceLength = 2 }
        assertFailsWith<IllegalArgumentException> { block.closingFenceLength = 2 }
        block.openingFenceLength = 3
        block.closingFenceLength = 3
        assertEquals(3, block.openingFenceLength)
        assertEquals(3, block.closingFenceLength)
    }

    @Test
    fun closingFenceIsNotShorterThanTheOpeningFence() {
        block.openingFenceLength = 4
        assertFailsWith<IllegalArgumentException> { block.closingFenceLength = 3 }
        block.closingFenceLength = 5
        assertFailsWith<IllegalArgumentException> { block.openingFenceLength = 6 }
        assertEquals(4, block.openingFenceLength)
        assertEquals(5, block.closingFenceLength)
    }

    @Suppress("DEPRECATION")
    @Test
    fun deprecatedFenceLengthIsNotChecked() {
        block.fenceLength = 2
        assertEquals(2, block.openingFenceLength)
        block.fenceLength = 0
        assertEquals(null, block.openingFenceLength)
    }
}
