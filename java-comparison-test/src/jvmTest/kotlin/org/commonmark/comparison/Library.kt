package org.commonmark.comparison

import java.io.File
import java.lang.reflect.InvocationTargetException
import java.net.URLClassLoader

/** One of the two libraries, used through reflection because both have the same class names. */
class Library(private val classLoader: ClassLoader, extensionNames: List<String>) {
    private val extensions = extensionNames.map { static("org.commonmark.ext.$it", "create") }
    private val parser = static("org.commonmark.parser.Parser", "builder").let { builder ->
        val option = classLoader.loadClass("org.commonmark.parser.IncludeSourceSpans")
        val value = option.enumConstants.single { it.toString() == "BLOCKS_AND_INLINES" }
        builder.javaClass.getMethod("includeSourceSpans", option).invoke(builder, value)
        build(builder)
    }
    private val renderers = listOf("html.HtmlRenderer", "text.TextContentRenderer", "markdown.MarkdownRenderer")
        .associateWith { build(static("org.commonmark.renderer.$it", "builder")) }

    /** The syntax tree and the output of each renderer, or the exception that was thrown instead. */
    fun process(text: String): Map<String, String> {
        val document = try {
            parser.javaClass.getMethod("parse", String::class.java).invoke(parser, text)
        } catch (e: InvocationTargetException) {
            return mapOf("parser" to describe(e))
        }
        val node = classLoader.loadClass("org.commonmark.node.Node")
        return mapOf("tree" to buildString { appendTree(document, 0) }) + renderers.mapValues { (_, renderer) ->
            try {
                renderer.javaClass.getMethod("render", node).invoke(renderer, document) as String
            } catch (e: InvocationTargetException) {
                describe(e)
            }
        }
    }

    private fun StringBuilder.appendTree(node: Any, depth: Int) {
        append("  ".repeat(depth)).append(node.javaClass.simpleName)
        if (node.javaClass.simpleName == "YamlFrontMatterNode") {
            append(" ${get(node, "getKey")}=${get(node, "getValues")}")
        }
        append(" ${get(node, "getSourceSpans")}\n")
        var child = get(node, "getFirstChild")
        while (child != null) {
            appendTree(child, depth + 1)
            child = get(child, "getNext")
        }
    }

    private fun get(target: Any, getter: String): Any? = target.javaClass.getMethod(getter).invoke(target)

    private fun describe(e: InvocationTargetException) = "throws ${e.targetException.javaClass.simpleName}"

    private fun build(builder: Any): Any {
        builder.javaClass.getMethod("extensions", Iterable::class.java).invoke(builder, extensions)
        return get(builder, "build")!!
    }

    /** Calls a static method in Java, or the companion object's method in Kotlin. */
    private fun static(className: String, method: String): Any {
        val type = classLoader.loadClass(className)
        val companion = type.fields.find { it.name == "Companion" }?.get(null)
        return (companion?.javaClass ?: type).getMethod(method).invoke(companion)
    }

    companion object {
        fun kotlin(extensionNames: List<String>) = Library(Library::class.java.classLoader, extensionNames)

        fun java(extensionNames: List<String>): Library {
            val urls = System.getProperty("commonmarkJava.classpath").split(File.pathSeparator)
                .map { File(it).toURI().toURL() }
            return Library(URLClassLoader(urls.toTypedArray(), ClassLoader.getPlatformClassLoader()), extensionNames)
        }
    }
}
