package org.commonmark.internal.util

import org.commonmark.ext.codePointToString
import org.commonmark.resource.ENTITIES

internal object Html5Entities {
    private val NAMED_CHARACTER_REFERENCES: Map<String, String> = readEntities()

    fun entityToString(input: String): String {
        if (!input.startsWith("&") || !input.endsWith(";")) {
            return input
        }

        var value = input.substring(1, input.length - 1)
        if (value.startsWith("#")) {
            value = value.substring(1)
            var base = 10
            if (value.startsWith("x") || value.startsWith("X")) {
                value = value.substring(1)
                base = 16
            }

            try {
                val codePoint = value.toInt(base)
                if (codePoint == 0 || codePoint in Char.MIN_SURROGATE.code..Char.MAX_SURROGATE.code) {
                    return "\uFFFD"
                }
                return codePointToString(codePoint)
            } catch (_: IllegalArgumentException) {
                return "\uFFFD"
            }
        } else {
            val s = NAMED_CHARACTER_REFERENCES[value]
            return s ?: input
        }
    }

    private fun readEntities(): Map<String, String> {
        val entities = hashMapOf<String, String>()
        val lines = ENTITIES.lines()
        lines.forEach { line ->
            if (line.isEmpty()) return@forEach
            val equal = line.indexOf("=")
            if (equal == -1) return@forEach // Skip malformed lines
            val key = line.substring(0, equal)
            val value = line.substring(equal + 1)
            entities[key] = value
        }
        entities["NewLine"] = "\n"
        return entities
    }
}
