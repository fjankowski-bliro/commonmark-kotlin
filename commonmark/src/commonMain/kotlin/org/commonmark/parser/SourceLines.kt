package org.commonmark.parser

import org.commonmark.node.SourceSpan

/**
 * A set of lines ([SourceLine]) from the input source.
 *
 * @since 0.16.0
 */
class SourceLines private constructor(private val mutableLines: MutableList<SourceLine>) {
    constructor() : this(ArrayList())

    val lines: List<SourceLine>
        get() = mutableLines

    fun addLine(sourceLine: SourceLine) {
        mutableLines.add(sourceLine)
    }

    val isEmpty: Boolean
        get() = lines.isEmpty()

    val content: String
        get() {
            if (lines.size == 1) {
                return lines[0].content.toString()
            }
            val sb = StringBuilder()
            for (i in 0..<lines.size) {
                if (i != 0) {
                    sb.append('\n')
                }
                sb.append(lines[i].content)
            }
            return sb.toString()
        }

    val sourceSpans: List<SourceSpan>
        get() {
            val sourceSpans = mutableListOf<SourceSpan>()
            for (line in lines) {
                val sourceSpan = line.sourceSpan
                if (sourceSpan != null) {
                    sourceSpans.add(sourceSpan)
                }
            }
            return sourceSpans
        }

    companion object {
        fun empty(): SourceLines {
            return SourceLines()
        }

        fun of(sourceLine: SourceLine): SourceLines {
            return SourceLines(ArrayList<SourceLine>(1).apply { add(sourceLine) })
        }

        fun of(sourceLines: List<SourceLine>): SourceLines {
            val result = SourceLines()
            result.mutableLines.addAll(sourceLines)
            return result
        }
    }
}
