package org.commonmark.renderer

import org.commonmark.renderer.html.DefaultUrlSanitizer
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultUrlSanitizerTest {
    private val sanitizer = DefaultUrlSanitizer()

    @Test
    fun htmlSpacesAroundTheUrlAreIgnored() {
        assertEquals("", sanitizer.sanitizeLinkUrl(" \t\n\u000C\rjavascript:alert(1) "))
        assertEquals("https://a.b/ c", sanitizer.sanitizeLinkUrl(" \t\n\u000C\rhttps://a.b/ c\r\u000C\n\t "))
        assertEquals("", sanitizer.sanitizeLinkUrl(" \t\n\u000C\r"))
    }

    @Test
    fun otherSpacesAreKept() {
        assertEquals("\u00A0/a\u00A0", sanitizer.sanitizeLinkUrl("\u00A0/a\u00A0"))
        assertEquals("", sanitizer.sanitizeLinkUrl("\u00A0https://a.b"))
    }
}
