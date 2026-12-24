package org.commonmark.ext.front.matter

import org.commonmark.node.CustomNode

/**
 * The entire front matter as a string, see [org.commonmark.ext.front.matter.parser.RawContentParser].
 */
class YamlFrontMatterRawContent(var content: String) : CustomNode()
