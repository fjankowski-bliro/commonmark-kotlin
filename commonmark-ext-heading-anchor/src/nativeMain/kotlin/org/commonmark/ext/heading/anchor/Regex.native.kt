package org.commonmark.ext.heading.anchor

internal actual fun keepAllowedCharacters(text: String): String = keepAllowedCharactersByCategory(text)
