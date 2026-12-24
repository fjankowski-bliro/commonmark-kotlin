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

    @Test
    fun holdsAnyChar() {
        val set = BitSetWrapper()
        assertFalse(set['\u0000'.code])
        assertFalse(set['\uFFFF'.code])

        set.set('§'.code)
        set.set('\uFFFF'.code)

        assertTrue(set['§'.code])
        assertTrue(set.clone()['\uFFFF'.code])
        assertFalse(set['\u0000'.code])
        assertFalse(set['\u00E7'.code])

        set['§'.code] = false
        assertFalse(set['§'.code])
    }
}
