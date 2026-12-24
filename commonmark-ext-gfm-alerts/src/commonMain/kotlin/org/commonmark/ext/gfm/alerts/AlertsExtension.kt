package org.commonmark.ext.gfm.alerts

import org.commonmark.Extension
import org.commonmark.ext.gfm.alerts.internal.AlertBlockParser
import org.commonmark.ext.gfm.alerts.internal.AlertHtmlNodeRenderer
import org.commonmark.ext.gfm.alerts.internal.AlertMarkdownNodeRenderer
import org.commonmark.ext.gfm.alerts.internal.AlertTextContentNodeRenderer
import org.commonmark.parser.Parser
import org.commonmark.renderer.NodeRenderer
import org.commonmark.renderer.html.HtmlNodeRendererContext
import org.commonmark.renderer.html.HtmlNodeRendererFactory
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.renderer.markdown.MarkdownNodeRendererContext
import org.commonmark.renderer.markdown.MarkdownNodeRendererFactory
import org.commonmark.renderer.markdown.MarkdownRenderer
import org.commonmark.renderer.text.TextContentNodeRendererContext
import org.commonmark.renderer.text.TextContentNodeRendererFactory
import org.commonmark.renderer.text.TextContentRenderer

/**
 * Extension for GFM alerts using `[!TYPE]` syntax (GitHub Flavored Markdown).
 *
 * Create with [create] or [builder] and configure on builders ([Parser.Builder.extensions],
 * [HtmlRenderer.Builder.extensions]). Parsed alerts become [Alert] blocks. If custom alert titles are allowed via
 * [Builder.allowCustomTitles], the inline formatting of those titles will be parsed into [AlertTitle] nodes.
 *
 * The default configuration of this extension will match GFM exactly, with the following exceptions:
 *
 *  * Alert markers take precedence over
 *    [shortcut reference links](https://spec.commonmark.org/current/#shortcut-reference-link).
 *  * Alerts with no content are allowed, e.g. only `> [!NOTE]`.
 *  * Lazy continuation is not allowed between the marker and the body text: a line without `>` directly after
 *    `> [!NOTE]` will be parsed as a new paragraph.
 */
class AlertsExtension private constructor(builder: Builder) : Parser.ParserExtension,
    HtmlRenderer.HtmlRendererExtension, TextContentRenderer.TextContentRendererExtension,
    MarkdownRenderer.MarkdownRendererExtension {
    /**
     * A map of alert marker (`[!TYPE]`) to the default title for that marker.
     */
    private val allowedTypes: Map<String, String> = builder.allowedTypes.toMap()
    private val customTitlesAllowed = builder.customTitlesAllowed
    private val nestedAlertsAllowed = builder.nestedAlertsAllowed

    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customBlockParserFactory(
            AlertBlockParser.Factory(allowedTypes.keys, customTitlesAllowed, nestedAlertsAllowed)
        )
    }

    override fun extend(rendererBuilder: HtmlRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : HtmlNodeRendererFactory {
            override fun create(context: HtmlNodeRendererContext): NodeRenderer {
                return AlertHtmlNodeRenderer(context, allowedTypes)
            }
        })
    }

    override fun extend(rendererBuilder: TextContentRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : TextContentNodeRendererFactory {
            override fun create(context: TextContentNodeRendererContext): NodeRenderer {
                return AlertTextContentNodeRenderer(context, allowedTypes)
            }
        })
    }

    override fun extend(rendererBuilder: MarkdownRenderer.Builder) {
        rendererBuilder.nodeRendererFactory(object : MarkdownNodeRendererFactory {
            override fun create(context: MarkdownNodeRendererContext): NodeRenderer {
                return AlertMarkdownNodeRenderer(context)
            }

            override val specialCharacters: Set<Char>
                get() = emptySet()
        })
    }

    /**
     * Builder for configuring the alerts extension.
     */
    class Builder {
        internal var allowedTypes: MutableMap<String, String> = STANDARD_TYPES.toMutableMap()
        internal var customTitlesAllowed = false
        internal var nestedAlertsAllowed = false

        /**
         * Sets which alert types will be recognized and parsed into [Alert] blocks, completely overwriting any previous
         * configuration.
         *
         * By default, [STANDARD_TYPES] are used.
         *
         * @param allowedTypes A map of alert type to the default title for that type. The map and its keys and values must
         * not be empty. Additionally, all alert types must be uppercase.
         * @return `this`
         * @see addCustomType
         */
        fun setAllowedTypes(allowedTypes: Map<String, String>): Builder {
            require(allowedTypes.isNotEmpty()) { "allowedTypes must not be empty" }
            for ((type, title) in allowedTypes) {
                validateTypeAndTitle(type, title)
            }
            this.allowedTypes = allowedTypes.toMutableMap()
            return this
        }

        /**
         * Adds a custom alert type with a default title.
         *
         * This can also be used to override the default title of standard GFM types (e.g., for localization).
         *
         * @param type the alert type (must be uppercase)
         * @param title the default title for this alert type
         * @return `this`
         * @see setAllowedTypes
         */
        fun addCustomType(type: String, title: String): Builder {
            validateTypeAndTitle(type, title)
            allowedTypes[type] = title
            return this
        }

        /**
         * Allows or disallows custom titles on alerts. Inline formatting is supported within these titles.
         *
         * @param allow whether to allow custom titles on alerts, `false` by default
         * @return `this`
         * @see AlertTitle
         */
        fun allowCustomTitles(allow: Boolean): Builder {
            customTitlesAllowed = allow
            return this
        }

        /**
         * Allows or disallows parsing alerts within non-root blocks.
         *
         * When disallowed, if an alert appears within another block, it will be parsed as a regular block quote.
         *
         * Note that even when this is allowed, [Parser.Builder.maxOpenBlockParsers] will be respected.
         *
         * @param allow whether to allow parsing alerts within non-root blocks, `false` by default
         * @return `this`
         */
        fun allowNestedAlerts(allow: Boolean): Builder {
            nestedAlertsAllowed = allow
            return this
        }

        /**
         * @return a configured extension
         */
        fun build(): Extension {
            return AlertsExtension(this)
        }

        private fun validateTypeAndTitle(type: String, title: String) {
            require(type.isNotEmpty()) { "Type must not be empty" }
            require(type == type.uppercase()) { "Type must be uppercase: $type" }
            require(title.isNotEmpty()) { "Default title must not be empty: $type" }
        }
    }

    companion object {
        /**
         * The standard GitHub Flavored Markdown (GFM) types that the extension enables by default, with their default
         * titles. These can be overwritten with [Builder.setAllowedTypes].
         */
        val STANDARD_TYPES: Map<String, String> = mapOf(
            "NOTE" to "Note",
            "TIP" to "Tip",
            "IMPORTANT" to "Important",
            "WARNING" to "Warning",
            "CAUTION" to "Caution"
        )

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
