package org.commonmark.ext.heading.anchor

/** Removes everything that Java's `[\\w\\-_]` doesn't match with `Pattern.UNICODE_CHARACTER_CLASS`. */
internal expect fun keepAllowedCharacters(text: String): String

/**
 * For platforms without `Pattern.UNICODE_CHARACTER_CLASS`. Unlike in Java, characters outside the Basic Multilingual
 * Plane are always removed, because Kotlin has no categories for them.
 */
internal fun keepAllowedCharactersByCategory(text: String): String = text.filter { char ->
    when (char.category) {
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
}
