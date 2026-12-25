package org.commonmark.parser

import org.commonmark.node.SourceSpan

/**
 * A line or part of a line from the input source.
 *
 * @since 0.16.0
 */
class SourceLine private constructor(
    val content: CharSequence,
    val sourceSpan: SourceSpan?,
    private val parts: List<Part>? = null
) {
    internal val isJoined: Boolean
        get() = parts != null

    /** The lines that this one was joined from, or only this one. */
    internal val joinedLines: List<SourceLine>
        get() = parts?.map { it.line } ?: listOf(this)

    fun substring(beginIndex: Int, endIndex: Int): SourceLine {
        if (parts != null) {
            return substringOfParts(parts, beginIndex, endIndex)
        }
        val newContent = content.subSequence(beginIndex, endIndex)
        var newSourceSpan: SourceSpan? = null
        if (sourceSpan != null) {
            val length = endIndex - beginIndex
            if (length != 0) {
                val columnIndex: Int = sourceSpan.columnIndex + beginIndex
                val inputIndex: Int = sourceSpan.inputIndex + beginIndex
                newSourceSpan = SourceSpan.of(sourceSpan.lineIndex, columnIndex, inputIndex, length)
            }
        }
        return of(newContent, newSourceSpan)
    }

    private fun substringOfParts(parts: List<Part>, beginIndex: Int, endIndex: Int): SourceLine {
        val lines = mutableListOf<SourceLine>()
        var i = parts.binarySearch { if (it.endIndex <= beginIndex) -1 else if (it.beginIndex > beginIndex) 1 else 0 }
        while (i in parts.indices && parts[i].beginIndex < endIndex) {
            val part = parts[i]
            val line = part.line
            val from = maxOf(beginIndex, part.beginIndex) - part.beginIndex
            val to = minOf(endIndex, part.endIndex) - part.beginIndex
            lines.add(if (line.isExact) line.substring(from, to) else of(line.content.subSequence(from, to), line.sourceSpan))
            i++
        }
        return join(lines)
    }

    /** Whether each character of the content is one in the source. */
    private val isExact: Boolean
        get() = sourceSpan?.length == content.length

    private class Part(val beginIndex: Int, val line: SourceLine) {
        val endIndex: Int
            get() = beginIndex + line.content.length
    }

    companion object {
        fun of(content: CharSequence, sourceSpan: SourceSpan?): SourceLine {
            return SourceLine(content, sourceSpan)
        }

        /**
         * Join parts that directly follow each other in the same line of the source. Use it if the content of some parts
         * differs from their source, e.g. `|` for `\|`, so that everything around them keeps its exact source span.
         *
         * @since 0.33.0
         */
        fun join(lines: List<SourceLine>): SourceLine {
            val nonEmpty = lines.filter { it.content.isNotEmpty() }
            if (nonEmpty.size == 1) {
                val line = nonEmpty[0]
                if (line.sourceSpan == null || line.isExact || line.parts != null) {
                    return line
                }
            }
            val content = nonEmpty.joinToString("") { it.content }
            val first = nonEmpty.firstOrNull()?.sourceSpan
            val last = nonEmpty.lastOrNull()?.sourceSpan
            if (first == null || last == null) {
                return of(content, null)
            }
            val parts = mutableListOf<Part>()
            var beginIndex = 0
            for (line in nonEmpty.flatMap { it.joinedLines }) {
                parts.add(Part(beginIndex, line))
                beginIndex += line.content.length
            }
            val length = last.inputIndex + last.length - first.inputIndex
            return SourceLine(content, SourceSpan.of(first.lineIndex, first.columnIndex, first.inputIndex, length), parts)
        }
    }
}
