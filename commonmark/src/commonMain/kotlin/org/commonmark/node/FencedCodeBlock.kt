package org.commonmark.node

/**
 * A fenced code block, e.g.:
 * <pre>
 * ```
 * foo
 * bar
 * ```
</pre> *
 *
 *
 *
 * @see [CommonMark Spec](https://spec.commonmark.org/0.31.2/.fenced-code-blocks)
 */
class FencedCodeBlock : Block() {
    /**
     * @return the fence character that was used, e.g. `` ` `` or `~`, if available, or null otherwise
     */
    var fenceCharacter: String? = null
    private var openingLength: Int? = null
    var fenceIndent: Int = 0

    /**
     * @see [CommonMark spec](http://spec.commonmark.org/0.31.2/.info-string)
     */
    var info: String? = null
    var literal: String? = null

    override fun accept(visitor: Visitor) {
        visitor.visit(this)
    }

    /**
     * @return the length of the opening fence (how many of [fenceCharacter] were used to start the code
     * block) if available, or null otherwise
     */
    var openingFenceLength: Int?
        get() = openingLength
        set(value) {
            require(!(value != null && value < 3)) { "openingFenceLength needs to be >= 3" }
            checkFenceLengths(value, closingFenceLength)
            openingLength = value
        }

    /**
     * @return the length of the closing fence (how many of [fenceCharacter] were used to end the code
     * block) if available, or null otherwise
     */
    var closingFenceLength: Int? = null
        set(value) {
            require(!(value != null && value < 3)) { "closingFenceLength needs to be >= 3" }
            checkFenceLengths(openingFenceLength, value)
            field = value
        }

    @get:Deprecated("use fenceCharacter instead")
    @set:Deprecated("use fenceCharacter instead")
    var fenceChar: Char
        get() {
            val fenceCharacter = fenceCharacter
            return if (!fenceCharacter.isNullOrEmpty()) fenceCharacter.first() else '\u0000'
        }
        set(fenceChar) {
            this.fenceCharacter = if (fenceChar != '\u0000') fenceChar.toString() else null
        }

    @get:Deprecated("use openingFenceLength instead")
    @set:Deprecated("use openingFenceLength instead")
    var fenceLength: Int
        get() = openingFenceLength ?: 0
        set(fenceLength) {
            // Not checked, as in commonmark-java
            openingLength = if (fenceLength != 0) fenceLength else null
        }

    companion object {
        private fun checkFenceLengths(openingFenceLength: Int?, closingFenceLength: Int?) {
            if (openingFenceLength != null && closingFenceLength != null) {
                require(closingFenceLength >= openingFenceLength) { "fence lengths required to be: closingFenceLength >= openingFenceLength" }
            }
        }
    }
}
