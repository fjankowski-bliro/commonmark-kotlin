package org.commonmark.internal.inline

internal class AsteriskDelimiterProcessor(
    override val openingCharacter: Char = '*'
) : EmphasisDelimiterProcessor(openingCharacter)
