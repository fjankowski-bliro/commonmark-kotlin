package org.commonmark.internal

internal class BlockContent {
    private val sb = StringBuilder()

    private var lineCount = 0

    fun add(line: CharSequence?) {
        if (lineCount != 0) {
            sb.append('\n')
        }
        sb.append(line)
        lineCount++
    }

    val string: String
        get() = sb.toString()
}
