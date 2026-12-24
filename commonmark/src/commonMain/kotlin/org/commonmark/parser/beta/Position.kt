package org.commonmark.parser.beta

/**
 * Position within a [Scanner]. This is intentionally kept opaque so as not to expose the internal structure of
 * the Scanner.
 */
class Position internal constructor(val lineIndex: Int, val index: Int) : Comparable<Position> {
    override fun compareTo(other: Position): Int = compareValuesBy(this, other, Position::lineIndex, Position::index)

    override fun equals(other: Any?): Boolean =
        other is Position && lineIndex == other.lineIndex && index == other.index

    override fun hashCode(): Int = 31 * lineIndex + index
}
