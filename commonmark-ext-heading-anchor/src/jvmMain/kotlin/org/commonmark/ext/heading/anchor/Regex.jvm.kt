package org.commonmark.ext.heading.anchor

import java.util.regex.Pattern

private val allowedCharacters: Regex = Pattern.compile("[\\w\\-_]+", Pattern.UNICODE_CHARACTER_CLASS).toRegex()

internal actual fun keepAllowedCharacters(text: String): String =
    allowedCharacters.findAll(text).joinToString(separator = "") { it.value }
