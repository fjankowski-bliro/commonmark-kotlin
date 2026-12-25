package org.commonmark.ext.autolink.internal

import org.commonmark.ext.autolink.AutolinkType

/**
 * A piece of the input text from [beginIndex] (inclusive) to [endIndex] (exclusive), either a link (see [LinkSpan]) or
 * plain text.
 */
internal open class Span(val beginIndex: Int, val endIndex: Int)

internal class LinkSpan(val type: AutolinkType, beginIndex: Int, endIndex: Int) : Span(beginIndex, endIndex)
