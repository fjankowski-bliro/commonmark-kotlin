package org.commonmark.ext.front.matter

import org.commonmark.node.CustomBlock

class YamlFrontMatterBlock : CustomBlock() {
    /** False if the ending separator is missing, so that rendering to Markdown doesn't add one. */
    internal var hasEndingSeparator = true
}
