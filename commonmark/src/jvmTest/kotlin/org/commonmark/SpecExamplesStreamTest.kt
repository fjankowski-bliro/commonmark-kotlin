package org.commonmark

import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser
import org.commonmark.parser.checkStream
import org.commonmark.parser.randomChunks
import org.commonmark.testutil.TestResources
import org.commonmark.testutil.example.ExampleReader
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class SpecExamplesStreamTest {
    @Test
    fun allSpecExamples() {
        val parser = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()
        val random = Random(1)
        val leftOut = ExampleReader.readExamples(TestResources.getSpec()).filterNot { example ->
            checkStream(parser, example.source.randomChunks(random, maxLength = 20))
            checkStream(parser, example.source.map { it.toString() })
        }
        // They use a definition before it is defined, see MarkdownStream
        assertEquals(55, leftOut.size)
    }
}
