package org.commonmark.ext.github

import org.commonmark.Extension
import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.footnotes.FootnotesExtension
import org.commonmark.ext.gfm.alerts.AlertsExtension
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemsExtension

/**
 * A preset for tables, strikethrough, autolinks, task lists, alerts and footnotes.
 */
object GitHubExtensions {
    /**
     * Creates the extensions with their default settings. Use the same list when building the parser and renderer.
     */
    fun create(): List<Extension> = listOf(
        AutolinkExtension.create(),
        FootnotesExtension.create(),
        AlertsExtension.create(),
        StrikethroughExtension.create(),
        TablesExtension.create(),
        TaskListItemsExtension.create()
    )
}
