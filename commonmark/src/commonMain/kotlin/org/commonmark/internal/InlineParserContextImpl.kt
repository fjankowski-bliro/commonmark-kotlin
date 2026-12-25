package org.commonmark.internal

import org.commonmark.node.LinkReferenceDefinition
import org.commonmark.parser.InlineParserContext
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.LinkProcessor
import org.commonmark.parser.delimiter.DelimiterProcessor
import kotlin.reflect.KClass

internal class InlineParserContextImpl(
    override val customInlineContentParserFactories: List<InlineContentParserFactory>,
    override val customDelimiterProcessors: List<DelimiterProcessor>,
    override val customLinkProcessors: List<LinkProcessor>,
    override val customLinkMarkers: Set<Char>,
    override val maxInlineNesting: Int,
    private val definitions: Definitions
) : InlineParserContext {

    @Deprecated("use {@link #getDefinition} with {@link LinkReferenceDefinition} instead")
    override fun getLinkReferenceDefinition(label: String): LinkReferenceDefinition? {
        return definitions.getDefinition(LinkReferenceDefinition::class, label)
    }

    override fun <D : Any> getDefinition(type: KClass<D>, label: String): D? {
        return definitions.getDefinition(type, label)
    }
}
