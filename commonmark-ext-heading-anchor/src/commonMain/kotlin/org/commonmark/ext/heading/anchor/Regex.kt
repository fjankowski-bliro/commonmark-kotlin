package org.commonmark.ext.heading.anchor

import org.commonmark.text.Characters

/** Removes everything that Java's `[\\w\\-_]` doesn't match with `Pattern.UNICODE_CHARACTER_CLASS`. */
internal expect fun keepAllowedCharacters(text: String): String

/**
 * For platforms without `Pattern.UNICODE_CHARACTER_CLASS`. Kotlin has no categories for characters above U+FFFF there,
 * so all of those are kept that aren't punctuation or symbols, such as emoji.
 */
internal fun keepAllowedCharactersByCategory(text: String): String = buildString {
    var index = 0
    while (index < text.length) {
        val codePoint = Characters.codePointAt(text, index)
        if (codePoint > 0xFFFF) {
            if (!Characters.isPunctuationCodePoint(codePoint)) {
                append(text, index, index + 2)
            }
            index += 2
        } else {
            if (isAllowed(text[index])) {
                append(text[index])
            }
            index++
        }
    }
}

private fun isAllowed(char: Char): Boolean = when (char.category) {
    CharCategory.UPPERCASE_LETTER,
    CharCategory.LOWERCASE_LETTER,
    CharCategory.TITLECASE_LETTER,
    CharCategory.MODIFIER_LETTER,
    CharCategory.OTHER_LETTER,
    CharCategory.LETTER_NUMBER,
    CharCategory.NON_SPACING_MARK,
    CharCategory.ENCLOSING_MARK,
    CharCategory.COMBINING_SPACING_MARK,
    CharCategory.DECIMAL_DIGIT_NUMBER,
    CharCategory.CONNECTOR_PUNCTUATION -> true

    // Circled letters are alphabetic, and the last two are join controls
    else -> char == '-' || char in '\u24B6'..'\u24E9' || char == '\u200C' || char == '\u200D'
}
