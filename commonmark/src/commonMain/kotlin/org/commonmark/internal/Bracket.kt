package org.commonmark.internal

import org.commonmark.node.Text
import org.commonmark.parser.beta.Position

/**
 * Opening bracket for links (`[`), images (`![`), or links with other markers.
 */
internal class Bracket private constructor(
    /**
     * The node of a marker such as `!` if present, null otherwise.
     */
    val markerNode: Text?,
    /**
     * The position of the marker if present, null otherwise.
     */
    val markerPosition: Position?,
    /**
     * The node of `[`.
     */
    val bracketNode: Text?,
    /**
     * The position of `[`.
     */
    val bracketPosition: Position,
    /**
     * The position of the content (after the opening bracket)
     */
    val contentPosition: Position,
    /**
     * Previous bracket.
     */
    val previous: Bracket?,
    /**
     * Previous delimiter (emphasis, etc) before this bracket.
     */
    val previousDelimiter: Delimiter?
) {
    /**
     * Whether this bracket is allowed to form a link/image (also known as "active").
     */
    var allowed: Boolean = true

    /**
     * Whether a link was found within this bracket, so that link openers from here on back are already disallowed.
     */
    var linkInside: Boolean = false

    /**
     * Whether there is an unescaped bracket (opening or closing) after this opening bracket in the text parsed so far.
     */
    var bracketAfter: Boolean = false

    /**
     * How deeply nested the most deeply nested node in the content of this bracket is, updated as nodes are added. Used
     * to limit nesting when this bracket forms a link/image, without having to look at the content nodes (of which there
     * can be many).
     */
    var contentNestingDepth: Int = 0

    companion object {
        fun link(
            bracketNode: Text,
            bracketPosition: Position,
            contentPosition: Position,
            previous: Bracket?,
            previousDelimiter: Delimiter?
        ): Bracket {
            return Bracket(
                null,
                null,
                bracketNode,
                bracketPosition,
                contentPosition,
                previous,
                previousDelimiter
            )
        }

        fun withMarker(
            markerNode: Text?,
            markerPosition: Position?,
            bracketNode: Text,
            bracketPosition: Position,
            contentPosition: Position,
            previous: Bracket?,
            previousDelimiter: Delimiter?
        ): Bracket {
            return Bracket(
                markerNode,
                markerPosition,
                bracketNode,
                bracketPosition,
                contentPosition,
                previous,
                previousDelimiter
            )
        }
    }
}
