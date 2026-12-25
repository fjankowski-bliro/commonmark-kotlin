package org.commonmark.ext.autolink.internal

import org.commonmark.ext.autolink.AutolinkType

/**
 * Finds links in text. This and the scanners are ported from https://github.com/robinst/autolink-java, see LICENSE.txt.
 */
internal class LinkExtractor(linkTypes: Set<AutolinkType>) {
    private val urlScanner = if (AutolinkType.URL in linkTypes) UrlScanner() else null
    private val wwwScanner = if (AutolinkType.WWW in linkTypes) WwwScanner() else null
    private val emailScanner = if (AutolinkType.EMAIL in linkTypes) EmailScanner() else null

    /**
     * @return the links and the plain text between them, which together are the whole input
     */
    fun extractSpans(input: CharSequence): List<Span> {
        val spans = mutableListOf<Span>()
        var textStart = 0
        var index = 0
        while (index < input.length) {
            val link = trigger(input[index])?.scan(input, index, textStart)
            if (link == null) {
                index++
                continue
            }
            if (textStart < link.beginIndex) {
                spans.add(Span(textStart, link.beginIndex))
            }
            spans.add(link)
            index = link.endIndex
            textStart = index
        }
        if (textStart < input.length) {
            spans.add(Span(textStart, input.length))
        }
        return spans
    }

    private fun trigger(c: Char): Scanner? {
        return when (c) {
            ':' -> urlScanner
            '@' -> emailScanner
            'w' -> wwwScanner
            else -> null
        }
    }
}
