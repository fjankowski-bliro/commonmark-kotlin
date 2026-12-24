package org.commonmark.ext.gfm.alerts

import org.commonmark.node.CustomBlock

/**
 * Alert block for highlighting important information using `[!TYPE]` syntax.
 *
 * @see AlertTitle
 */
class Alert(val type: String) : CustomBlock() {
    /**
     * @return whether this alert has any body content, not including the title. For example, `> [!NOTE] Custom title` on
     * its own has none.
     */
    fun hasBody(): Boolean {
        val first = firstChild
        return if (first is AlertTitle) first.next != null else first != null
    }
}
