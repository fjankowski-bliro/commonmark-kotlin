package org.commonmark.type

internal class BitSetWrapper {
    private var words = LongArray(2)

    operator fun get(index: Int): Boolean {
        val word = index ushr 6
        return word < words.size && words[word] and (1L shl index) != 0L
    }

    fun set(index: Int) = set(index, true)

    operator fun set(index: Int, value: Boolean) {
        val word = index ushr 6
        if (word >= words.size) {
            words = words.copyOf(word + 1)
        }
        val mask = 1L shl index
        words[word] = if (value) words[word] or mask else words[word] and mask.inv()
    }

    fun clone(): BitSetWrapper = BitSetWrapper().also {
        it.words = words.copyOf()
    }
}
