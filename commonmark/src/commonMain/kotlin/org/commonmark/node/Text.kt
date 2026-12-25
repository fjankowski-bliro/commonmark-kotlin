package org.commonmark.node

/**
 * A text node, e.g. in:
 * <pre>
 * foo *bar*
</pre> *
 *
 *
 * The `foo ` is a text node, and the `bar` inside the emphasis is also a text node.
 *
 * @see [CommonMark Spec](https://spec.commonmark.org/0.31.2/.textual-content)
 */
class Text(literal: String) : Node() {
    var literal: String = literal
        set(value) {
            field = value
            parts = null
        }

    /**
     * Where the parts of the literal come from, or null if that's not known in more detail than the source spans. The
     * literal can be shorter than its source, e.g. `&` for `&amp;`.
     */
    private var parts: List<Part>? = null

    /**
     * Create a text node with a part of this node's literal, and with the source spans of that part. If only a part of
     * an entity such as `&#x1F600;` is included, the source span is the one of the whole entity. If the literal was
     * changed after parsing, the source spans can be the ones of this whole node.
     */
    fun subText(beginIndex: Int, endIndex: Int): Text {
        // Kotlin/JS doesn't check them in `substring`
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > literal.length) {
            throw IndexOutOfBoundsException("beginIndex $beginIndex, endIndex $endIndex, length ${literal.length}")
        }
        val text = Text(literal.substring(beginIndex, endIndex))
        if (beginIndex < endIndex) {
            val parts = getParts()
            val first = parts.binarySearch { if (it.endIndex <= beginIndex) -1 else if (it.beginIndex > beginIndex) 1 else 0 }
            val subParts = mutableListOf<Part>()
            for (i in first until parts.size) {
                val part = parts[i]
                if (part.beginIndex >= endIndex) {
                    break
                }
                subParts.add(part.sub(beginIndex, endIndex))
            }
            text.setParts(subParts)
        }
        return text
    }

    /** Remember that the source span is longer than the literal only because spaces at the end were dropped. */
    internal fun setTrimmed() {
        parts = listOf(Part(0, literal.length, sourceSpans, isTrimmed = true))
    }

    /** Append the literals and source spans of the other nodes. */
    internal fun append(others: List<Text>, includeSourceSpans: Boolean) {
        val texts = listOf(this) + others
        val parts = if (includeSourceSpans) mutableListOf<Part>() else null
        val sb = StringBuilder(texts.sumOf { it.literal.length })
        for (text in texts) {
            parts?.addAll(text.getParts().map { it.shift(sb.length) })
            sb.append(text.literal)
        }
        literal = sb.toString()
        if (parts != null) {
            setParts(parts)
        }
    }

    private fun getParts(): List<Part> = parts ?: listOf(Part(0, literal.length, sourceSpans))

    private fun setParts(parts: List<Part>) {
        val spans = SourceSpans()
        parts.forEach { spans.addAll(it.sourceSpans) }
        sourceSpans = spans.sourceSpans
        // Usually, each character of the literal is one in the source, and then the source spans are enough
        this.parts = if (Part(0, literal.length, sourceSpans).isAligned) null else parts
    }

    private class Part(
        val beginIndex: Int,
        val endIndex: Int,
        val sourceSpans: List<SourceSpan>,
        private val isTrimmed: Boolean = false,
    ) {
        /** Whether each character of the literal is the one at the same position in the source span. */
        val isAligned: Boolean
            get() = sourceSpans.size == 1 && (isTrimmed || sourceSpans[0].length == endIndex - beginIndex)

        fun shift(offset: Int) = Part(beginIndex + offset, endIndex + offset, sourceSpans, isTrimmed)

        /** The part between the indexes, which are relative to the literal. The result is relative to [begin]. */
        fun sub(begin: Int, end: Int): Part {
            val from = maxOf(begin, beginIndex)
            val to = minOf(end, endIndex)
            val spans = if (isAligned) listOf(sourceSpans[0].subSpan(from - beginIndex, to - beginIndex)) else sourceSpans
            return Part(from - begin, to - begin, spans)
        }
    }

    override fun accept(visitor: Visitor) {
        visitor.visit(this)
    }

    override fun toStringAttributes(): String? {
        return "literal=$literal"
    }
}
