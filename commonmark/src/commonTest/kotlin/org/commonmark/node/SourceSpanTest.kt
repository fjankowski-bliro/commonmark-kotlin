package org.commonmark.node

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SourceSpanTest {
    @Test
    fun spansWithTheSameValuesAreEqual() {
        assertEquals(SourceSpan.of(1, 2, 3, 4), SourceSpan.of(1, 2, 3, 4))
        assertEquals(SourceSpan.of(1, 2, 3, 4).hashCode(), SourceSpan.of(1, 2, 3, 4).hashCode())
        assertNotEquals(SourceSpan.of(1, 2, 3, 4), SourceSpan.of(1, 2, 3, 5))
    }
}
