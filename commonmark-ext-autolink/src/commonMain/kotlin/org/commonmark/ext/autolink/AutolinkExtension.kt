package org.commonmark.ext.autolink

import org.commonmark.Extension
import org.commonmark.ext.autolink.internal.AutolinkPostProcessor
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer

/**
 * Extension for automatically turning plain URLs and email addresses into links.
 *
 *
 * Create it with [.create] and then configure it on the builders
 * ([Parser.Builder.extensions],
 * [HtmlRenderer.Builder.extensions]).
 *
 *
 *
 * The parsed links are turned into normal [org.commonmark.node.Link] nodes.
 *
 */
class AutolinkExtension private constructor(builder: Builder) : Parser.ParserExtension {
    private val linkTypes: Set<AutolinkType> = builder.linkTypes

    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.postProcessor(AutolinkPostProcessor(linkTypes))
    }

    class Builder {
        internal var linkTypes: Set<AutolinkType> = AutolinkType.entries.toSet()

        /**
         * @param linkTypes the link types that should be converted. By default, all [AutolinkType]s are converted.
         * @return `this`
         */
        fun linkTypes(vararg linkTypes: AutolinkType): Builder = linkTypes(linkTypes.toSet())

        /**
         * @param linkTypes the link types that should be converted. By default, all [AutolinkType]s are converted.
         * @return `this`
         */
        fun linkTypes(linkTypes: Set<AutolinkType>): Builder {
            require(linkTypes.isNotEmpty()) { "linkTypes must not be empty" }
            this.linkTypes = linkTypes.toSet()
            return this
        }

        /**
         * @return a configured extension
         */
        fun build(): Extension {
            return AutolinkExtension(this)
        }
    }

    companion object {
        /**
         * @return the extension with default options
         */
        fun create(): Extension {
            return builder().build()
        }

        /**
         * @return a builder to configure the behavior of the extension
         */
        fun builder(): Builder {
            return Builder()
        }
    }
}
