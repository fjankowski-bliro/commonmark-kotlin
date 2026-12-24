package org.commonmark.type

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BitSetWrapperTest {
    @Test
    fun cloneIsIndependentOfTheOriginal() {
        val original = BitSetWrapper()
        original.set('!'.code)

        val copy = original.clone()
        copy.set('*'.code)
        original.set('_'.code)

        assertTrue(copy['!'.code])
        assertTrue(copy['*'.code])
        assertFalse(copy['_'.code])
        assertFalse(original['*'.code])
    }
}
