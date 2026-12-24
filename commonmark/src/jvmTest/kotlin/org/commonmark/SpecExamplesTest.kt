package org.commonmark

import org.commonmark.parser.Parser
import org.commonmark.renderer.html.HtmlRenderer
import org.commonmark.testutil.TestResources
import org.commonmark.testutil.example.ExampleReader
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

class SpecExamplesTest {
    @Test
    fun allSpecExamples() {
        val examples = ExampleReader.readExamples(TestResources.getSpec())
        assertTrue(examples.size >= 650, "Only read ${examples.size} spec examples")

        val parser = Parser.builder().build()
        // The spec says URL-escaping is optional, but the examples assume that it's enabled.
        val renderer = HtmlRenderer.builder().percentEncodeUrls(true).build()

        val failures = examples.mapIndexedNotNull { index, example ->
            val actual = renderer.render(parser.parse(example.source))
            if (actual.showTabs() == example.html.showTabs()) {
                null
            } else {
                "Example ${index + 1} (${example.section})\n" +
                    "source:\n${example.source}expected:\n${example.html}actual:\n$actual"
            }
        }
        if (failures.isNotEmpty()) {
            fail("${failures.size} of ${examples.size} spec examples failed:\n\n${failures.joinToString("\n")}")
        }
    }

    // The expected HTML writes some tabs as "→", as in the spec.
    private fun String.showTabs() = replace('\t', '→')
}
