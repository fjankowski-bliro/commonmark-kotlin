package org.commonmark.ext.latex.block

enum class LatexBlockType(val openingDelimiter: String, val closingDelimiter: String) {
    BACKSLASH_BRACKET("\\[", "\\]"),
    DOUBLE_DOLLAR("$$", "$$")
}
