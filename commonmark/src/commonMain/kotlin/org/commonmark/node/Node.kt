package org.commonmark.node

/**
 * The base class of all CommonMark AST nodes ([Block] and inlines).
 *
 *
 * A node can have multiple children, and a parent (except for the root node).
 */
abstract class Node {
    // Use this instead of `parent` when changing the tree: Block's `parent` throws if the parent isn't a block
    private var parentNode: Node? = null
    var firstChild: Node? = null
        private set
    var lastChild: Node? = null
        private set
    var previous: Node? = null
        private set
    var next: Node? = null
        private set
    private var mutableSourceSpans: MutableList<SourceSpan>? = null

    abstract fun accept(visitor: Visitor)

    open val parent: Node?
        get() = parentNode

    protected open fun setParent(parent: Node?) {
        parentNode = parent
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
        val parent = parentNode
        if (previous != null) {
            previous.next = this.next
        } else if (parent != null) {
            parent.firstChild = this.next
        }
        val next = this.next
        val parent1 = parentNode
        if (next != null) {
            next.previous = this.previous
        } else if (parent1 != null) {
            parent1.lastChild = this.previous
        }
        parentNode = null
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
        sibling.parentNode = parentNode
        if (sibling.next == null) {
            sibling.parentNode!!.lastChild = sibling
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
        sibling.parentNode = parentNode
        if (sibling.previous == null) {
            sibling.parentNode!!.firstChild = sibling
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
