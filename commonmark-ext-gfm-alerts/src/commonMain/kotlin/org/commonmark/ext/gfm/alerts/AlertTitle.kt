package org.commonmark.ext.gfm.alerts

import org.commonmark.node.CustomNode

/**
 * Inline content container for the optional custom title of an [Alert].
 *
 * When present, an `AlertTitle` is always the first child of an [Alert]. Its own children are the parsed inline nodes of
 * the title (i.e., the text after the `[!TYPE]` marker on the same line). For example, in
 *
 * ```
 * > [!NOTE] Custom _title_
 * > Body text
 * ```
 *
 * the `AlertTitle` contains a `Text` node (`"Custom "`) followed by an `Emphasis` node wrapping `"title"`.
 *
 * @see AlertsExtension.Builder.allowCustomTitles
 */
class AlertTitle : CustomNode()
