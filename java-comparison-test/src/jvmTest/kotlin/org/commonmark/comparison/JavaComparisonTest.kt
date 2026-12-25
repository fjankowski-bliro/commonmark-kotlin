package org.commonmark.comparison

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.fail

/**
 * Compares this library with the version of commonmark-java that it was ported from, on random texts. The version is
 * `commonmark-java` in `gradle/libs.versions.toml`.
 */
class JavaComparisonTest {
    @Test
    fun withoutExtensions() = compare(emptyList())

    @Test
    fun withExtensions() = compare(EXTENSIONS)

    /** With low nesting limits and the options of the extensions. */
    @Test
    fun withOptions() = compare(EXTENSIONS, options = true)

    private fun compare(extensions: List<String>, options: Boolean = false) {
        val kotlin = Library.kotlin(extensions, options)
        val java = Library.java(extensions, options)
        val random = Random(SEED)

        val texts = List(TEXTS) { randomText(random) }.distinct()
        val different = texts.parallelStream()
            .filter { differs(it, java.process(it), kotlin.process(it), extensions.isNotEmpty()) }.toList()
        if (different.isNotEmpty()) {
            // The shortest ones are the easiest to understand
            val examples = different.sortedBy { it.length }.take(10).joinToString("\n\n") { text ->
                val expected = java.process(text)
                val actual = kotlin.process(text)
                val outputs = (expected.keys + actual.keys).filter { expected[it] != actual[it] }
                "Text: ${show(text)}\n" + outputs.joinToString("\n") {
                    "  $it\n    Java:   ${show(expected[it])}\n    Kotlin: ${show(actual[it])}"
                }
            }
            fail("${different.size} of ${texts.size} texts differ from commonmark-java, for example:\n\n$examples")
        }
    }

    private fun differs(
        text: String,
        javaOutputs: Map<String, String>,
        kotlinOutputs: Map<String, String>,
        hasExtensions: Boolean
    ): Boolean {
        val (java, kotlin) = withoutFixedMarkdown(text, javaOutputs, kotlinOutputs)
        // commonmark-java can't parse front matter with a single quote character as the value, this library can
        if (java["parser"] == "throws StringIndexOutOfBoundsException") {
            return "parser" in kotlin
        }
        // With extensions, commonmark-java's source spans of links and texts are wrong after an entity, an escape or the
        // checkbox of a task
        val tree = java["tree"].orEmpty()
        // The ones of everything inside a table cell are wrong after an escaped pipe
        if (kotlin != java && "\\|" in text && "TableCell" in tree) {
            return withoutSpans(kotlin, "(?!Table)\\w+") != withoutSpans(java, "(?!Table)\\w+")
        }
        if (hasExtensions && kotlin != java && ("&amp;" in text || "\\" in text || "TaskListItemMarker" in tree)) {
            return withoutSpans(kotlin, "Text|Link") != withoutSpans(java, "Text|Link")
        }
        return kotlin != java
    }

    /** Removes what this library writes to Markdown correctly and commonmark-java 0.33.0 doesn't. */
    private fun withoutFixedMarkdown(
        text: String,
        java: Map<String, String>,
        kotlin: Map<String, String>
    ): List<Map<String, String>> {
        val tree = java["tree"].orEmpty()
        // commonmark-java loses the text if front matter has no ending separator
        val isUnclosed = "YamlFrontMatterBlock" in tree &&
                text.lines().dropWhile { it.isBlank() }.drop(1).none { it.matches(Regex("(---|\\.\\.\\.)(\\s.*)?")) }
        if (isUnclosed) {
            return listOf(java, kotlin).map { it - "tree" - MARKDOWN }
        }
        // It also loses the attributes of images, and the quotes and lists with one item in front matter
        if ("ImageAttributes" in tree || "YamlFrontMatterNode" in tree) {
            return listOf(java, kotlin).map { it - MARKDOWN }
        }
        // It doesn't escape `+` and `~~~` at the start of a line, and `{` after an image, and doesn't separate a backslash
        // from the end of a table cell
        return listOf(java, kotlin).map { outputs ->
            outputs.mapValues { (name, output) ->
                if (name == MARKDOWN) output.replace(Regex("\\\\([+~{])"), "$1").replace("\\ |", "\\|") else output
            }
        }
    }

    private fun withoutSpans(outputs: Map<String, String>, nodes: String) =
        outputs + ("tree" to outputs["tree"].orEmpty().replace(Regex("(?m)^( *(?:$nodes)) \\[.*]$"), "$1"))

    private fun randomText(random: Random) = buildString {
        if (random.nextInt(10) == 0) {
            append("---\n")
            repeat(random.nextInt(4)) { append(FRONT_MATTER.random(random)) }
        }
        repeat(random.nextInt(1, 10)) { append(FRAGMENTS.random(random)) }
    }

    private fun show(text: String?) = text?.replace("\n", "⏎")?.replace("\t", "→")

    private companion object {
        const val SEED = 1
        const val MARKDOWN = "markdown.MarkdownRenderer"
        const val TEXTS = 30_000

        val EXTENSIONS = listOf(
            "autolink.AutolinkExtension",
            "footnotes.FootnotesExtension",
            "front.matter.YamlFrontMatterExtension",
            "gfm.alerts.AlertsExtension",
            "gfm.strikethrough.StrikethroughExtension",
            "gfm.tables.TablesExtension",
            "heading.anchor.HeadingAnchorExtension",
            "image.attributes.ImageAttributesExtension",
            "ins.InsExtension",
            "task.list.items.TaskListItemsExtension",
        )

        val FRAGMENTS = listOf(
            "*", "**", "_", "__", "`", "``", "[", "]", "(", ")", "![", "](", "[a](b)", "<", ">", "<b>", "</b>",
            "<!--", "-->", "<div>", "</div>", "\\", "&amp;", "&", "!", "#", "# ", "- ", "+ ", "1. ", "2) ", "> ",
            "\n", "\n", "\n\n", "\n  - ", "\n> - ", "\r\n", "    ", "  \n", "\t", "a", "b", "foo", "bar ", " ",
            "---", "===", "```", "~~~",
            "~", "~~", "|", "|---|", "a|b\n---|---\n", "[a]: /u 't'\n", "[a]", "[^1]", "[^1]: x\n", "é", "中", "😀",
            "\u00A0", "\"", "'", "http://x.io", "www.x.io", "{", "}", "width=1", "++", "$", "1", "3", ":", "/u",
            "<a@b.co>", "> [!NOTE]", "> [!tip]\n", "[!NOTE]", "<http://a.b>", "script", "[ ] ", "[x] ", "\\*", "\\[",
        )

        val FRONT_MATTER = listOf("a: b\n", "c:\n", "  - d\n", "e: |\n", "  f\n", "g: 'h'\n", "i: \"\n", "\n", "---\n")
    }
}
