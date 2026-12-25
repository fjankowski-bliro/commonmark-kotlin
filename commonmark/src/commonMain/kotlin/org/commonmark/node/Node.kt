package org.commonmark.node

/**
 * The base class of all CommonMark AST nodes ([Block] and inlines).
 *
 *
 * A node can have multiple children, and a parent (except for the root node).
 */
abstract class Node {
    var parent: Node? = null
        private set
    var firstChild: Node? = null
        private set
    var lastChild: Node? = null
        private set
    var previous: Node? = null
        private set
    var next: Node? = null
        private set
    private var mutableSourceSpans: MutableList<SourceSpan>? = null

    /**
     * Only used while parsing inlines, to limit how deeply they nest: one more than the deepest of the inline nodes that
     * this node wraps, or 0 for nodes that don't wrap anything.
     */
    internal var inlineNestingDepth: Int = 0

    abstract fun accept(visitor: Visitor)

    protected open fun setParent(parent: Node?) {
        this.parent = parent
    }

    fun appendChild(child: Node) {
        child.unlink()
        child.setParent(this)
        val lastChild = this.lastChild
        if (lastChild != null) {
            lastChild.next = child
            child.previous = this.lastChild
        } else {
            this.firstChild = child
        }
        this.lastChild = child
    }

    fun prependChild(child: Node) {
        child.unlink()
        child.setParent(this)
        val firstChild = this.firstChild
        if (firstChild != null) {
            firstChild.previous = child
            child.next = this.firstChild
            this.firstChild = child
        } else {
            this.firstChild = child
            this.lastChild = child
        }
    }

    fun unlink() {
        val previous = this.previous
        val parent = this.parent
        if (previous != null) {
            previous.next = this.next
        } else if (parent != null) {
            parent.firstChild = this.next
        }
        val next = this.next
        val parent1 = this.parent
        if (next != null) {
            next.previous = this.previous
        } else if (parent1 != null) {
            parent1.lastChild = this.previous
        }
        this.parent = null
        this.next = null
        this.previous = null
    }

    /**
     * Inserts the `sibling` node after `this` node.
     */
    fun insertAfter(sibling: Node) {
        sibling.unlink()
        sibling.next = this.next
        val next = sibling.next
        if (next != null) {
            next.previous = sibling
        }
        sibling.previous = this
        this.next = sibling
        sibling.parent = this.parent
        if (sibling.next == null) {
            sibling.parent!!.lastChild = sibling
        }
    }

    /**
     * Inserts the `sibling` node before `this` node.
     */
    fun insertBefore(sibling: Node) {
        sibling.unlink()
        sibling.previous = this.previous
        val previous = sibling.previous
        if (previous != null) {
            previous.next = sibling
        }
        sibling.next = this
        this.previous = sibling
        sibling.parent = this.parent
        if (sibling.previous == null) {
            sibling.parent!!.firstChild = sibling
        }
    }

    /**
     * The source spans of this node if included by the parser, an empty list otherwise. Setting them stores a copy of
     * the list.
     *
     * @since 0.16.0
     */
    var sourceSpans: List<SourceSpan>
        get() = mutableSourceSpans ?: emptyList()
        set(value) {
            mutableSourceSpans = if (value.isEmpty()) null else ArrayList(value)
        }

    /**
     * Add a source span to the end of the list.
     *
     * @param sourceSpan the source span to add
     * @since 0.16.0
     */
    fun addSourceSpan(sourceSpan: SourceSpan) {
        val list = mutableSourceSpans ?: mutableListOf<SourceSpan>().also { mutableSourceSpans = it }
        list.add(sourceSpan)
    }

    override fun toString(): String {
        return this::class.simpleName + "{" + toStringAttributes() + "}"
    }

    protected open fun toStringAttributes(): String? {
        return ""
    }
}
