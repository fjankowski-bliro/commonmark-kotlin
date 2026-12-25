package org.commonmark.internal

import org.commonmark.internal.inline.AsteriskDelimiterProcessor
import org.commonmark.internal.inline.AutolinkInlineParser
import org.commonmark.internal.inline.BackslashInlineParser
import org.commonmark.internal.inline.BackticksInlineParser
import org.commonmark.internal.inline.CoreLinkProcessor
import org.commonmark.internal.inline.EntityInlineParser
import org.commonmark.internal.inline.HtmlInlineParser
import org.commonmark.internal.inline.LinkResultImpl
import org.commonmark.internal.inline.ParsedInlineImpl
import org.commonmark.internal.inline.UnderscoreDelimiterProcessor
import org.commonmark.internal.util.Escaping
import org.commonmark.internal.util.LinkScanner
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Node
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text
import org.commonmark.parser.InlineParser
import org.commonmark.parser.InlineParserContext
import org.commonmark.parser.SourceLines
import org.commonmark.parser.beta.InlineContentParser
import org.commonmark.parser.beta.InlineContentParserFactory
import org.commonmark.parser.beta.InlineParserState
import org.commonmark.parser.beta.LinkInfo
import org.commonmark.parser.beta.LinkProcessor
import org.commonmark.parser.beta.Position
import org.commonmark.parser.beta.Scanner
import org.commonmark.parser.delimiter.DelimiterProcessor
import org.commonmark.text.Characters
import org.commonmark.type.BitSetWrapper
import kotlin.math.max

internal class InlineParserImpl(
    private val context: InlineParserContext
) : InlineParser, InlineParserState {
    private val inlineContentParserFactories: List<InlineContentParserFactory>
    private val delimiterProcessors: Map<Char, DelimiterProcessor?>
    private val linkProcessors: List<LinkProcessor>
    private val specialCharacters: BitSetWrapper
    private val linkMarkers: BitSetWrapper
    private val maxInlineNesting = context.maxInlineNesting

    /** For each trigger character, the indexes of its factories (and of their parsers in [inlineParsers]). */
    private val inlineParserIndexes: Map<Char, List<Int>>

    // Parsers can have state for the current block, so they are created again for each one, but only when needed
    private val inlineParsers: Array<InlineContentParser?>
    private lateinit var scanner: Scanner
    private var includeSourceSpans = false
    private var trailingSpaces = 0

    /**
     * Top delimiter (emphasis, strong emphasis or custom emphasis). (Brackets are on a separate stack, different
     * from the algorithm described in the spec.)
     */
    private var lastDelimiter: Delimiter? = null

    /**
     * Top opening bracket (`[` or `![)`).
     */
    private var lastBracket: Bracket? = null

    init {
        this.inlineContentParserFactories =
            calculateInlineContentParserFactories(context.customInlineContentParserFactories)
        this.inlineParserIndexes = calculateInlineParserIndexes()
        this.inlineParsers = arrayOfNulls(inlineContentParserFactories.size)
        this.delimiterProcessors = calculateDelimiterProcessors(context.customDelimiterProcessors)
        this.linkProcessors = calculateLinkProcessors(context.customLinkProcessors)
        this.linkMarkers = calculateLinkMarkers(context.customLinkMarkers)
        this.specialCharacters = calculateSpecialCharacters(
            linkMarkers,
            this.delimiterProcessors.keys,
            this.inlineContentParserFactories
        )
    }

    private fun calculateInlineContentParserFactories(customFactories: List<InlineContentParserFactory>): List<InlineContentParserFactory> {
        // Custom parsers can override built-in parsers if they want, so make sure they are tried first
        val list = buildList {
            addAll(customFactories)
            add(BackslashInlineParser.Factory())
            add(BackticksInlineParser.Factory())
            add(EntityInlineParser.Factory())
            add(AutolinkInlineParser.Factory())
            add(HtmlInlineParser.Factory())
        }
        return list
    }

    private fun calculateLinkProcessors(linkProcessors: List<LinkProcessor>): List<LinkProcessor> {
        // Custom link processors can override the built-in behavior, so make sure they are tried first
        val list = buildList {
            addAll(linkProcessors)
            add(CoreLinkProcessor())
        }
        return list
    }

    private fun calculateInlineParserIndexes(): Map<Char, List<Int>> {
        val map = hashMapOf<Char, MutableList<Int>>()
        inlineContentParserFactories.forEachIndexed { index, factory ->
            for (c in factory.triggerCharacters) {
                map.getOrPut(c) { ArrayList() }.add(index)
            }
        }
        return map
    }

    override fun scanner(): Scanner {
        return scanner
    }

    /**
     * Parse content in the block into inline children, appending them to the block node.
     */
    override fun parse(lines: SourceLines, block: Node) {
        // Short table rows are filled up with empty cells, so there can be many of them
        if (lines.lines.singleOrNull()?.content?.isEmpty() == true) {
            return
        }
        reset(lines)

        @Suppress("ControlFlowWithEmptyBody")
        while (parseInline(block));

        processDelimiters(null)
        mergeChildTextNodes(block)
    }

    fun reset(lines: SourceLines) {
        this.scanner = Scanner.of(lines)
        this.includeSourceSpans = !lines.sourceSpans.isEmpty()
        this.trailingSpaces = 0
        this.lastDelimiter = null
        this.lastBracket = null
        this.inlineParsers.fill(null)
    }

    private fun text(sourceLines: SourceLines): Text {
        val parts = sourceLines.lines.singleOrNull()?.takeIf { it.isJoined }?.joinedLines.orEmpty()
        if (parts.size > 1) {
            val texts = parts.map { text(SourceLines.of(it)) }
            return texts[0].also { it.append(texts.drop(1), includeSourceSpans) }
        }
        val text = Text(sourceLines.content)
        if (includeSourceSpans) {
            text.sourceSpans = sourceLines.sourceSpans
        }
        return text
    }

    /**
     * Parse the next inline element in the subject, advancing our position, and append it to the block.
     *
     * @return false at the end of the input
     */
    private fun parseInline(block: Node): Boolean {
        val c = scanner.peek()

        when (c) {
            '[' -> {
                block.appendChild(parseOpenBracket())
                return true
            }
            ']' -> {
                block.appendChild(parseCloseBracket())
                return true
            }
            '\n' -> {
                block.appendChild(parseLineBreak())
                return true
            }
            Scanner.END -> return false
        }

        if (linkMarkers[c.code]) {
            val markerPosition = scanner.position
            if (parseLinkMarker(block)) {
                return true
            }
            // Reset and try other things (e.g., inline parsers below)
            scanner.position = markerPosition
        }

        // No inline parser, delimiter or another special handling.
        if (!specialCharacters[c.code]) {
            block.appendChild(parseText())
            return true
        }

        val parserIndexes = inlineParserIndexes[c]
        if (parserIndexes != null) {
            val position = scanner.position
            for (i in parserIndexes) {
                val inlineParser = inlineParsers[i]
                    ?: inlineContentParserFactories[i].create().also { inlineParsers[i] = it }
                val parsedInline = inlineParser.tryParse(this)
                if (parsedInline is ParsedInlineImpl) {
                    val parsedInlineImpl = parsedInline
                    val node = parsedInlineImpl.node
                    scanner.position = parsedInlineImpl.position
                    if (includeSourceSpans && node.sourceSpans.isEmpty()) {
                        node.sourceSpans = scanner.getSource(
                                position,
                                scanner.position
                            ).sourceSpans
                    }
                    block.appendChild(node)
                    return true
                } else {
                    // Reset position
                    scanner.position = position
                }
            }
        }

        val delimiterProcessor = delimiterProcessors[c]
        if (delimiterProcessor != null) {
            val nodes = parseDelimiters(delimiterProcessor, c)
            if (nodes != null) {
                nodes.forEach { block.appendChild(it) }
                return true
            }
        }

        // If we get here, even for a special/delimiter character, we will just treat it as text.
        block.appendChild(parseText())
        return true
    }

    /**
     * Attempt to parse delimiters like emphasis, strong emphasis or custom delimiters.
     */
    private fun parseDelimiters(
        delimiterProcessor: DelimiterProcessor,
        delimiterChar: Char
    ): List<Node>? {
        val res = scanDelimiters(delimiterProcessor, delimiterChar)
        if (res == null) {
            return null
        }

        val characters = res.characters

        // Add entry to stack for this opener
        val lastDelimiter =
            Delimiter(characters, delimiterChar, res.canOpen, res.canClose, lastDelimiter)
                .also { lastDelimiter = it }
        val previous = lastDelimiter.previous
        if (previous != null) {
            previous.next = lastDelimiter
        }

        return characters
    }

    /**
     * Add open bracket to delimiter stack and add a text node to block's children.
     */
    private fun parseOpenBracket(): Node {
        val start = scanner.position
        scanner.next()
        val contentPosition = scanner.position

        val node: Text = text(scanner.getSource(start, contentPosition))

        // Add entry to stack for this opener
        addBracket(Bracket.link(node, start, contentPosition, lastBracket, lastDelimiter))

        return node
    }

    /**
     * If next character is `[`, add a bracket to the stack.
     * Otherwise, return false.
     */
    private fun parseLinkMarker(block: Node): Boolean {
        val markerPosition = scanner.position
        scanner.next()
        val bracketPosition = scanner.position
        if (scanner.next('[')) {
            val contentPosition = scanner.position
            val bangNode = text(scanner.getSource(markerPosition, bracketPosition))
            val bracketNode = text(scanner.getSource(bracketPosition, contentPosition))

            // Add entry to stack for this opener
            addBracket(
                Bracket.withMarker(
                    bangNode,
                    markerPosition,
                    bracketNode,
                    bracketPosition,
                    contentPosition,
                    lastBracket,
                    lastDelimiter
                )
            )
            block.appendChild(bangNode)
            block.appendChild(bracketNode)
            return true
        } else {
            return false
        }
    }

    /**
     * Try to match close bracket against an opening in the delimiter stack. Return either a link or image, or a
     * plain [ character. If there is a matching delimiter, remove it from the delimiter stack.
     */
    private fun parseCloseBracket(): Node {
        val beforeClose = scanner.position
        scanner.next()
        val afterClose = scanner.position

        // Get previous `[` or `![`
        val opener = lastBracket
        if (opener == null) {
            // No matching opener, return a literal.
            return text(scanner.getSource(beforeClose, afterClose))
        }

        if (!opener.allowed) {
            // Matching opener, but it's not allowed, just return a literal.
            removeLastBracket()
            return text(scanner.getSource(beforeClose, afterClose))
        }

        val linkOrImage = parseLinkOrImage(opener, beforeClose)
        if (linkOrImage != null) {
            return linkOrImage
        }
        scanner.position = afterClose

        // Nothing parsed, just parse the bracket as text and continue
        removeLastBracket()
        return text(scanner.getSource(beforeClose, afterClose))
    }

    private fun parseLinkOrImage(opener: Bracket, beforeClose: Position): Node? {
        val linkInfo = parseLinkInfo(opener, beforeClose)
        if (linkInfo == null) {
            return null
        }
        val processorStartPosition = scanner.position

        for (linkProcessor in linkProcessors) {
            val linkResult = linkProcessor.process(linkInfo, scanner, context)
            if (linkResult !is LinkResultImpl) {
                // Reset position in case the processor used the scanner, and it didn't work out.
                scanner.position = processorStartPosition
                continue
            }

            val result = linkResult
            val node = result.node
            val position = result.position
            val includeMarker = result.isIncludeMarker

            when (result.type) {
                LinkResultImpl.Type.WRAP -> {
                    scanner.position = position
                    return wrapBracket(opener, node, includeMarker)
                }

                LinkResultImpl.Type.REPLACE -> {
                    scanner.position = position
                    return replaceBracket(opener, node, includeMarker)
                }
            }
        }

        return null
    }

    private fun parseLinkInfo(opener: Bracket, beforeClose: Position): LinkInfo? {
        // Check to see if we have a link (or image, with a ! in front). The different types:
        // - Inline:       `[foo](/uri)` or with optional title `[foo](/uri "title")`
        // - Reference links
        //   - Full:      `[foo][bar]` (foo is the text and bar is the label that needs to match a reference)
        //   - Collapsed: `[foo][]`    (foo is both the text and label)
        //   - Shortcut:  `[foo]`      (foo is both the text and label)

        // Starting position is after the closing `]`
        val afterClose = scanner.position

        // Maybe an inline link/image
        val destinationTitle = parseInlineDestinationTitle(scanner)
        if (destinationTitle != null) {
            return LinkInfoImpl(
                opener.markerNode,
                opener.bracketNode,
                opener.contentPosition,
                beforeClose,
                null,
                destinationTitle.destination,
                destinationTitle.title,
                afterClose
            )
        }
        // Not an inline link/image, rewind back to after `]`.
        scanner.position = afterClose

        // Maybe a reference link/image like `[foo][bar]`, `[foo][]` or `[foo]`.
        // Note that even `[foo](` could be a valid link if foo is a reference, which is why we try this even if the `(`
        // failed to be parsed as an inline link/image before.

        // See if there's a link label like `[bar]` or `[]`
        val label = parseLinkLabel(scanner)
        if (label == null) {
            // No label, rewind back
            scanner.position = afterClose
        }
        val textIsReference = label == null || label.isEmpty()
        if (opener.bracketAfter && textIsReference &&
            (opener.markerNode == null || opener.markerNode.literal == "!")
        ) {
            // In case of shortcut or collapsed links, the text is used as the reference. But the reference is not allowed to
            // contain an unescaped bracket, so if that's the case, we don't need to continue. This is an optimization.
            return null
        }

        return LinkInfoImpl(
            opener.markerNode,
            opener.bracketNode,
            opener.contentPosition,
            beforeClose,
            label,
            null,
            null,
            afterClose
        )
    }

    private fun wrapBracket(opener: Bracket, wrapperNode: Node, includeMarker: Boolean): Node? {
        // Wrapping this content would nest it one level deeper. Images can contain images, so without a limit input like
        // "![".repeat(n) + "x" + "](u)".repeat(n) nests arbitrarily deep, same as for delimiters. Bail out before changing
        // anything; the caller then treats the brackets as plain text.
        //
        // Note that this can under-count by whatever nesting the processDelimiters call below adds to the content
        // afterwards (e.g. "[*a*](u)" with a limit of 1 still wraps, resulting in depth 2). That's bounded: the depth
        // recorded at the end of this method is exact by then, so anything wrapping the result sees the true depth, and
        // the tree can exceed the limit by at most one level.
        if (opener.contentNestingDepth >= maxInlineNesting) {
            return null
        }

        // Add all nodes between the opening bracket and now (closing bracket) as child nodes of the link
        var n = opener.bracketNode?.next
        while (n != null) {
            val next = n.next
            wrapperNode.appendChild(n)
            n = next
        }

        if (includeSourceSpans) {
            val startPosition =
                if (includeMarker && opener.markerPosition != null) opener.markerPosition else opener.bracketPosition
            wrapperNode.sourceSpans = scanner.getSource(
                    startPosition,
                    scanner.position
                ).sourceSpans
        }

        // Process delimiters such as emphasis inside a link / image
        processDelimiters(opener.previousDelimiter)
        mergeChildTextNodes(wrapperNode)
        // We don't need the corresponding text node anymore, we turned it into a link/image node
        if (includeMarker && opener.markerNode != null) {
            opener.markerNode.unlink()
        }
        opener.bracketNode?.unlink()
        removeLastBracket()

        // Record the depth after removing the bracket, so that it counts towards the content of the enclosing bracket (if
        // any) instead of this one. Note that processDelimiters above may have nested the content further, which
        // contentNestingDepth includes by now.
        recordNestingDepth(wrapperNode, opener.contentNestingDepth + 1)

        // Links within links are not allowed. We found this link, so there can be no other link around it.
        if (opener.markerNode == null) {
            disallowPreviousLinks()
        }

        return wrapperNode
    }

    private fun replaceBracket(opener: Bracket, node: Node, includeMarker: Boolean): Node {
        // Remove delimiters (but keep text nodes)
        while (lastDelimiter != null && lastDelimiter !== opener.previousDelimiter) {
            removeDelimiterKeepNode(lastDelimiter!!)
        }

        if (includeSourceSpans) {
            val startPosition =
                if (includeMarker && opener.markerPosition != null) opener.markerPosition else opener.bracketPosition
            node.sourceSpans = scanner.getSource(startPosition, scanner.position).sourceSpans
        }

        removeLastBracket()

        // Remove nodes that we've added since the opener, because we're replacing them
        var n: Node? =
            if (includeMarker && opener.markerNode != null) opener.markerNode else opener.bracketNode
        while (n != null) {
            val next = n.next
            n.unlink()
            n = next
        }

        recordNestingDepth(node, nestingDepthOfSiblings(node.firstChild, null) + 1)

        // Links within links are not allowed. We found this link, so there can be no other link around it.
        // This makes any syntax like `[foo]` behave the same as built-in links, e.g. footnotes.
        if (opener.markerNode == null || !includeMarker) {
            disallowPreviousLinks()
        }

        return node
    }

    private fun disallowPreviousLinks() {
        var bracket = lastBracket
        // Stop at brackets seen by an earlier link. Without that, each link would walk through all the brackets before it.
        while (bracket != null && !bracket.linkInside) {
            bracket.linkInside = true
            if (bracket.markerNode == null) {
                // Disallow link opener. It will still get matched, but will not result in a link.
                bracket.allowed = false
            }
            bracket = bracket.previous
        }
    }

    private fun addBracket(bracket: Bracket?) {
        val lastBracket = lastBracket
        if (lastBracket != null) {
            lastBracket.bracketAfter = true
        }
        this.lastBracket = bracket
    }

    private fun removeLastBracket() {
        val bracket = lastBracket!!
        val previous = bracket.previous
        lastBracket = previous
        // The content of the bracket is now part of the content of the enclosing one
        if (previous != null) {
            previous.contentNestingDepth = max(previous.contentNestingDepth, bracket.contentNestingDepth)
        }
    }

    private fun parseLineBreak(): Node {
        scanner.next()

        val hard = trailingSpaces >= 2
        trailingSpaces = 0
        return if (hard) {
            HardLineBreak()
        } else {
            SoftLineBreak()
        }
    }

    /**
     * Parse the next character as plain text, and possibly more if the following characters are non-special.
     */
    private fun parseText(): Node {
        val start = scanner.position
        scanner.next()
        var c: Char
        while (true) {
            c = scanner.peek()
            if (c == Scanner.END || specialCharacters[c.code]) {
                break
            }
            scanner.next()
        }

        val text = text(scanner.getSource(start, scanner.position))
        val content = text.literal

        if (c == '\n') {
            // We parsed until the end of the line. Trim any trailing spaces and remember them (for hard line breaks).
            val end = Characters.skipBackwards(' ', content, content.length - 1, 0) + 1
            trailingSpaces = content.length - end
            text.trimEnd(end)
        } else if (c == Scanner.END) {
            // For the last line, both tabs and spaces are trimmed for some reason (checked with commonmark.js).
            val end = Characters.skipSpaceTabBackwards(content, content.length - 1, 0) + 1
            text.trimEnd(end)
        }
        return text
    }

    /**
     * Scan a sequence of characters with code delimiterChar and return information about the number of delimiters
     * and whether they are positioned such that they can open and/or close emphasis or strong emphasis.
     *
     * @return information about delimiter run, or `null`
     */
    private fun scanDelimiters(
        delimiterProcessor: DelimiterProcessor,
        delimiterChar: Char
    ): DelimiterData? {
        val before = scanner.peekPreviousCodePoint()
        val start = scanner.position

        // Quick check to see if we have enough delimiters.
        val delimiterCount: Int = scanner.matchMultiple(delimiterChar)
        if (delimiterCount < delimiterProcessor.minLength) {
            scanner.position = start
            return null
        }

        // We do have enough, extract a text node for each delimiter character.
        val delimiters = mutableListOf<Text>()
        scanner.position = start
        var positionBefore = start
        while (scanner.next(delimiterChar)) {
            delimiters.add(text(scanner.getSource(positionBefore, scanner.position)))
            positionBefore = scanner.position
        }

        val after: Int = scanner.peekCodePoint()

        // We could be more lazy here, in most cases we don't need to do every match case.
        val beforeIsPunctuation =
            before == Scanner.END.code || Characters.isPunctuationCodePoint(before)
        val beforeIsWhitespace =
            before == Scanner.END.code || Characters.isWhitespaceCodePoint(before)
        val afterIsPunctuation =
            after == Scanner.END.code || Characters.isPunctuationCodePoint(after)
        val afterIsWhitespace = after == Scanner.END.code || Characters.isWhitespaceCodePoint(after)

        val leftFlanking =
            !afterIsWhitespace && (!afterIsPunctuation || beforeIsWhitespace || beforeIsPunctuation)
        val rightFlanking =
            !beforeIsWhitespace && (!beforeIsPunctuation || afterIsWhitespace || afterIsPunctuation)
        val canOpen: Boolean
        val canClose: Boolean
        if (delimiterChar == '_') {
            canOpen = leftFlanking && (!rightFlanking || beforeIsPunctuation)
            canClose = rightFlanking && (!leftFlanking || afterIsPunctuation)
        } else {
            canOpen = leftFlanking && delimiterChar == delimiterProcessor.openingCharacter
            canClose = rightFlanking && delimiterChar == delimiterProcessor.closingCharacter
        }

        return DelimiterData(delimiters, canOpen, canClose)
    }

    private fun processDelimiters(stackBottom: Delimiter?) {
        if (lastDelimiter === stackBottom) {
            // Nothing to process. Without this, each link would walk through all the delimiters before it.
            return
        }

        // Keep track of the bottom of each kind of opener to have a lower bound on search. This is the order of the
        // delimiter and not the delimiter itself, because that can be removed and then the search wouldn't stop at it.
        val openerBottoms = hashMapOf<DelimiterSearchKey, Int>()

        // Some delimiter processors only consume part of a run per call (e.g. 2 characters for StrongEmphasis), so a run
        // can be matched over and over, each time nesting the node just created one level deeper inside a new one. Input
        // like "*".repeat(n) + "x" + "*".repeat(n) therefore nests as deep as the input is long, which would overflow the
        // stack of any recursive consumer of the tree (e.g. a renderer).
        //
        // To limit that, a match is only allowed if the node it creates would be nested at most maxInlineNesting levels
        // deep, which is one more than the deepest of the nodes it wraps (see Node.inlineNestingDepth). Measuring the
        // content this way rather than tracking the delimiters themselves also covers nesting that builds up without any
        // delimiter being reused, e.g. "*a ".repeat(n) + " b*".repeat(n), where each level uses a different pair of runs.
        //
        // Delimiters that can't be matched are left as plain text by the cleanup at the end of this method.

        // find first closer above stackBottom:
        var closer = lastDelimiter
        while (closer != null && closer.previous !== stackBottom) {
            closer = closer.previous
        }
        // move forward, looking for closers and handling each
        while (closer != null) {
            val delimiterProcessor = delimiterProcessors[closer.delimiterChar]
            if (!closer.canClose() || delimiterProcessor == null) {
                closer = closer.next
                continue
            }

            // Also distinguish by length of run and whether closer can open. commonmark-java uses the length modulo 3, which
            // is only enough for emphasis: for strikethrough, `~~~~` has no opener in `~a b~~~~ c~`, but the last `~` does.
            // Longer runs still share a key, because a search for each length would be slow for runs of many lengths.
            val length = closer.originalLength()
            val lengthKey = if (length < 3) length else 3 + length % 3
            val searchKey = DelimiterSearchKey(closer.delimiterChar, lengthKey, closer.canOpen())
            val openerBottom = openerBottoms[searchKey] ?: -1
            val openingDelimiterChar = delimiterProcessor.openingCharacter

            // Found delimiter closer. Now look back for the first matching opener.
            var usedDelims = 0
            var openerFound = false
            var createdNode: Node? = null
            var opener = closer.previous
            // The content only grows as opener moves further back, so extend a running maximum instead of looking at the
            // whole content again for every candidate, which would be quadratic
            var contentEnd: Node = closer.closer
            var contentDepth = 0
            while (opener != null && opener !== stackBottom && opener.order > openerBottom) {
                contentDepth = max(contentDepth, nestingDepthOfSiblings(opener.opener.next, contentEnd))
                contentEnd = opener.opener
                if (contentDepth >= maxInlineNesting) {
                    // Because the depth only grows as we move further back, no opener can match anymore
                    break
                }

                if (opener.canOpen() && opener.delimiterChar == openingDelimiterChar) {
                    usedDelims = delimiterProcessor.process(opener, closer)
                    if (usedDelims > 0) {
                        openerFound = true
                        // The node process() just created is conventionally inserted right after the opener's innermost
                        // remaining character (all built-in and extension DelimiterProcessors follow this); grab it now,
                        // before the character removal below unlinks that very character.
                        createdNode = opener.opener.next
                        break
                    }
                }
                opener = opener.previous
            }

            if (!openerFound) {
                // Set lower bound for future searches for openers
                openerBottoms[searchKey] = closer.previous?.order ?: -1
                if (!closer.canOpen()) {
                    // We can remove a closer that can't be an opener,
                    // once we've seen there's no matching opener:
                    removeDelimiterKeepNode(closer)
                }
                closer = closer.next
                continue
            }

            // Remove the number of used delimiters nodes.
            repeat(usedDelims) {
                val delimiter = opener!!.characters.removeAt(opener.characters.size - 1)
                delimiter.unlink()
            }
            repeat(usedDelims) {
                val delimiter = closer.characters.removeAt(0)
                delimiter.unlink()
            }

            removeDelimitersBetween(opener, closer)

            if (createdNode != null) {
                recordNestingDepth(createdNode, contentDepth + 1)
            }

            // No delimiter characters left to process, so we can remove the delimiter and the now empty node.
            if (opener!!.length() == 0) {
                removeDelimiterAndNodes(opener)
            }

            if (closer.length() == 0) {
                val next = closer.next
                removeDelimiterAndNodes(closer)
                closer = next
            }
        }

        // remove all delimiters
        while (lastDelimiter != null && lastDelimiter !== stackBottom) {
            removeDelimiterKeepNode(lastDelimiter!!)
        }
    }

    /**
     * Remember how deeply nested a node we just created is, so that anything wrapping it later sees the depth it
     * contributes: an enclosing delimiter pair looks it up via [nestingDepthOfSiblings], an enclosing bracket via the
     * running maximum in [Bracket.contentNestingDepth].
     */
    private fun recordNestingDepth(node: Node, depth: Int) {
        node.inlineNestingDepth = depth
        lastBracket?.let { it.contentNestingDepth = max(it.contentNestingDepth, depth) }
    }

    /**
     * The deepest recorded nesting depth among the siblings starting at [first], up to (excluding) [end] (or to the last
     * sibling if [end] is null). Their descendants don't need to be inspected, each depth already accounts for those.
     */
    private fun nestingDepthOfSiblings(first: Node?, end: Node?): Int {
        var depth = 0
        var node = first
        while (node != null && node !== end) {
            depth = max(depth, node.inlineNestingDepth)
            node = node.next
        }
        return depth
    }

    private fun removeDelimitersBetween(opener: Delimiter?, closer: Delimiter) {
        var delimiter = closer.previous
        while (delimiter != null && delimiter !== opener) {
            val previousDelimiter = delimiter.previous
            removeDelimiterKeepNode(delimiter)
            delimiter = previousDelimiter
        }
    }

    /**
     * Remove the delimiter and the corresponding text node. For used delimiters, e.g. `*` in `*foo*`.
     */
    private fun removeDelimiterAndNodes(delim: Delimiter) {
        removeDelimiter(delim)
    }

    /**
     * Remove the delimiter but keep the corresponding node as text. For unused delimiters such as `_` in `foo_bar`.
     */
    private fun removeDelimiterKeepNode(delim: Delimiter) {
        removeDelimiter(delim)
    }

    private fun removeDelimiter(delim: Delimiter) {
        val previous = delim.previous
        if (previous != null) {
            previous.next = delim.next
        }
        val next = delim.next
        if (next == null) {
            // top of stack
            lastDelimiter = delim.previous
        } else {
            delim.next!!.previous = delim.previous
        }
    }

    private fun mergeChildTextNodes(node: Node) {
        // No children, no need for merging
        if (node.firstChild == null) {
            return
        }

        // Merge adjacent text nodes among the children of the node and all its descendants. This is not recursive so that
        // deeply nested content can't overflow the stack.
        val parents = ArrayDeque<Node>()
        parents.addLast(node)
        while (!parents.isEmpty()) {
            mergeTextNodes(parents.removeLast(), parents)
        }
    }

    /**
     * Merge the adjacent text nodes among the children of [parent], and add the children that have children to [parents].
     */
    private fun mergeTextNodes(parent: Node, parents: ArrayDeque<Node>) {
        var first: Text? = null
        var last: Text? = null

        var node = parent.firstChild
        while (node != null) {
            if (node is Text) {
                val text = node
                if (first == null) {
                    first = text
                }
                last = text
            } else {
                mergeIfNeeded(first, last)
                first = null
                last = null

                if (node.firstChild != null) {
                    parents.addLast(node)
                }
            }
            node = node.next
        }

        mergeIfNeeded(first, last)
    }

    private fun mergeIfNeeded(first: Text?, last: Text?) {
        if (first != null && last != null && first !== last) {
            val others = mutableListOf<Text>()
            var node = first.next
            val stop = last.next
            while (node !== stop) {
                others.add(node as Text)
                node = node.next
            }
            others.forEach { it.unlink() }
            first.append(others, includeSourceSpans)
        }
    }

    private data class DelimiterSearchKey(val delimiterChar: Char, val lengthKey: Int, val canOpen: Boolean)

    private class DelimiterData(
        val characters: MutableList<Text>,
        val canOpen: Boolean, val
        canClose: Boolean
    )

    /**
     * A destination and optional title for a link or image.
     */
    private class DestinationTitle(val destination: String?, val title: String?)

    private class LinkInfoImpl(
        private val marker: Text?,
        private val openingBracket: Text?,
        private val textStart: Position,
        private val textEnd: Position,
        private val label: String?,
        private val destination: String?,
        private val title: String?,
        private val afterTextBracket: Position
    ) : LinkInfo {
        // Only extracted when needed, because doing that for every bracket would be quadratic for nested brackets
        private var text: String? = null

        override fun marker(): Text? {
            return marker
        }

        override fun openingBracket(): Text? {
            return openingBracket
        }

        override fun text(scanner: Scanner): String {
            return text ?: scanner.getSource(textStart, textEnd).content.also { text = it }
        }

        override fun label(): String? {
            return label
        }

        override fun destination(): String? {
            return destination
        }

        override fun title(): String? {
            return title
        }

        override fun afterTextBracket(): Position {
            return afterTextBracket
        }
    }

    companion object {
        private fun calculateDelimiterProcessors(delimiterProcessors: List<DelimiterProcessor>): Map<Char, DelimiterProcessor> {
            val map = hashMapOf<Char, DelimiterProcessor>()
            addDelimiterProcessors(
                listOf(
                    AsteriskDelimiterProcessor(),
                    UnderscoreDelimiterProcessor()
                ), map
            )
            addDelimiterProcessors(delimiterProcessors, map)
            return map
        }

        private fun addDelimiterProcessors(
            delimiterProcessors: Iterable<DelimiterProcessor>,
            map: MutableMap<Char, DelimiterProcessor>
        ) {
            for (delimiterProcessor in delimiterProcessors) {
                val opening = delimiterProcessor.openingCharacter
                val closing = delimiterProcessor.closingCharacter
                if (opening == closing) {
                    val old = map[opening]
                    if (old != null && old.openingCharacter == old.closingCharacter) {
                        val s: StaggeredDelimiterProcessor?
                        if (old is StaggeredDelimiterProcessor) {
                            s = old
                        } else {
                            s = StaggeredDelimiterProcessor(opening)
                            s.add(old)
                        }
                        s.add(delimiterProcessor)
                        map.put(opening, s)
                    } else {
                        addDelimiterProcessorForChar(
                            opening,
                            delimiterProcessor,
                            map
                        )
                    }
                } else {
                    addDelimiterProcessorForChar(
                        opening,
                        delimiterProcessor,
                        map
                    )
                    addDelimiterProcessorForChar(
                        closing,
                        delimiterProcessor,
                        map
                    )
                }
            }
        }

        private fun addDelimiterProcessorForChar(
            delimiterChar: Char,
            toAdd: DelimiterProcessor,
            delimiterProcessors: MutableMap<Char, DelimiterProcessor>
        ) {
            val existing = delimiterProcessors.put(delimiterChar, toAdd)
            require(existing == null) { "Delimiter processor conflict with delimiter char '$delimiterChar'" }
        }

        private fun calculateLinkMarkers(linkMarkers: Set<Char>): BitSetWrapper {
            val bitSet = BitSetWrapper()
            for (c in linkMarkers) {
                bitSet.set(c.code)
            }
            bitSet.set('!'.code)
            return bitSet
        }

        private fun calculateSpecialCharacters(
            linkMarkers: BitSetWrapper,
            delimiterCharacters: Set<Char>,
            inlineContentParserFactories: List<InlineContentParserFactory>
        ): BitSetWrapper {
            val bitSet = linkMarkers.clone()
            for (c in delimiterCharacters) {
                bitSet.set(c.code)
            }
            for (factory in inlineContentParserFactories) {
                for (c in factory.triggerCharacters) {
                    bitSet.set(c.code)
                }
            }
            bitSet.set('['.code)
            bitSet.set(']'.code)
            bitSet.set('!'.code)
            bitSet.set('\n'.code)
            return bitSet
        }

        /**
         * Try to parse the destination and an optional title for an inline link/image.
         */
        private fun parseInlineDestinationTitle(scanner: Scanner): DestinationTitle? {
            if (!scanner.next('(')) {
                return null
            }

            scanner.whitespace()
            val dest = parseLinkDestination(scanner)
            if (dest == null) {
                return null
            }

            var title: String? = null
            val whitespace = scanner.whitespace()
            // title needs whitespace before
            if (whitespace >= 1) {
                title = parseLinkTitle(scanner)
                scanner.whitespace()
            }
            if (!scanner.next(')')) {
                // Don't have a closing `)`, so it's not a destination and title.
                // Note that something like `[foo](` could still be valid later, `(` will just be text.
                return null
            }
            return DestinationTitle(dest, title)
        }

        /**
         * Attempt to parse link destination, returning the string or null if no match.
         */
        private fun parseLinkDestination(scanner: Scanner): String? {
            val delimiter = scanner.peek()
            val start = scanner.position
            if (!LinkScanner.scanLinkDestination(scanner)) {
                return null
            }

            val dest: String?
            if (delimiter == '<') {
                // chop off surrounding <..>:
                val rawDestination: String = scanner.getSource(start, scanner.position).content
                dest = rawDestination.substring(1, rawDestination.length - 1)
            } else {
                dest = scanner.getSource(start, scanner.position).content
            }

            return Escaping.unescapeString(dest)
        }

        /**
         * Attempt to parse link title (sans quotes), returning the string or null if no match.
         */
        private fun parseLinkTitle(scanner: Scanner): String? {
            val start = scanner.position
            if (!LinkScanner.scanLinkTitle(scanner)) {
                return null
            }

            // chop off ', " or parens
            val rawTitle: String = scanner.getSource(start, scanner.position).content
            val title = rawTitle.substring(1, rawTitle.length - 1)
            return Escaping.unescapeString(title)
        }

        /**
         * Attempt to parse a link label, returning the label between the brackets or null.
         */
        fun parseLinkLabel(scanner: Scanner): String? {
            if (!scanner.next('[')) {
                return null
            }

            val start = scanner.position
            if (!LinkScanner.scanLinkLabelContent(scanner)) {
                return null
            }
            val end = scanner.position

            if (!scanner.next(']')) {
                return null
            }

            val content: String = scanner.getSource(start, end).content
            // spec: A link label can have at most 999 characters inside the square brackets.
            if (content.length > 999) {
                return null
            }

            return content
        }
    }
}
