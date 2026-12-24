package org.commonmark.ext.heading.anchor

import java.util.regex.Pattern

private val allowedCharacters: Regex = try {
    Pattern.compile("[\\w\\-_]+", Pattern.UNICODE_CHARACTER_CLASS).toRegex()
} catch (_: IllegalArgumentException) {
    // Android only supports the flag in API level 24. But it actually uses Unicode character classes by
    // default, so not specifying the flag is ok. See issue #71.
    Regex("[\\w\\-_]+")
}

internal actual fun keepAllowedCharacters(text: String): String =
    allowedCharacters.findAll(text).joinToString(separator = "") { it.value }
