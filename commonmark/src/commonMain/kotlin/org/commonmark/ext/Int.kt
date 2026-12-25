package org.commonmark.ext

/** Like Java's `Character.toChars`, as a string. */
internal fun codePointToString(codePoint: Int): String = when {
    codePoint ushr 16 == 0 -> codePoint.toChar().toString()
    codePoint in 0x10000..0x10FFFF -> charArrayOf(
        (Char.MIN_HIGH_SURROGATE.code + ((codePoint - 0x10000) shr 10)).toChar(),
        (Char.MIN_LOW_SURROGATE.code + (codePoint and 0x3FF)).toChar(),
    ).concatToString()

    else -> throw IllegalArgumentException("Not a valid Unicode code point: $codePoint")
}
