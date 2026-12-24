package org.commonmark.node

/**
 * A list of source spans that can be added to. Takes care of merging adjacent source spans.
 *
 * @since 0.16.0
 */
class SourceSpans {
    private var mutableSourceSpans: MutableList<SourceSpan>? = null

    val sourceSpans: List<SourceSpan>
        get() = mutableSourceSpans ?: emptyList()

    fun addAllFrom(nodes: Iterable<Node>) {
        for (node in nodes) {
            addAll(node.sourceSpans)
        }
    }

    fun addAll(other: List<SourceSpan>) {
        if (other.isEmpty()) {
            return
        }

        val sourceSpans = mutableSourceSpans ?: mutableListOf<SourceSpan>().also { mutableSourceSpans = it }

        if (sourceSpans.isEmpty()) {
            sourceSpans.addAll(other)
        } else {
            val lastIndex = sourceSpans.size - 1
            val a = sourceSpans[lastIndex]
            val b = other[0]
            if (a.inputIndex + a.length == b.inputIndex) {
                sourceSpans[lastIndex] = SourceSpan.of(
                    a.lineIndex,
                    a.columnIndex,
                    a.inputIndex,
                    a.length + b.length
                )
                sourceSpans.addAll(other.subList(1, other.size))
            } else {
                sourceSpans.addAll(other)
            }
        }
    }

    companion object {
        fun empty(): SourceSpans {
            return SourceSpans()
        }
    }
}
