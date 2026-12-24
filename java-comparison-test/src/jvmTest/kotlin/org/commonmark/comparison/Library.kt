package org.commonmark.comparison

import java.io.File
import java.lang.reflect.InvocationTargetException
import java.net.URLClassLoader

/**
 * One of the two libraries, used through reflection because both have the same class names. With [options], low nesting
 * limits and the options of the extensions are set.
 */
class Library(private val classLoader: ClassLoader, extensionNames: List<String>, options: Boolean) {
    private val extensions = extensionNames.map { name ->
        when {
            options && name.endsWith("AlertsExtension") -> static("org.commonmark.ext.$name", "builder").let {
                set(it, "allowCustomTitles", true)
                set(it, "allowNestedAlerts", true)
                get(it, "build")!!
            }

            options && name.endsWith("YamlFrontMatterExtension") -> {
                val factory = classLoader.loadClass("org.commonmark.ext.front.matter.parser.FrontMatterParser\$Factory")
                val rawContent = "org.commonmark.ext.front.matter.parser.RawContentParser\$Factory"
                static(
                    "org.commonmark.ext.$name", "create", factory,
                    classLoader.loadClass(rawContent).getConstructor().newInstance()
                )
            }

            else -> static("org.commonmark.ext.$name", "create")
        }
    }
    private val parser = static("org.commonmark.parser.Parser", "builder").let { builder ->
        val option = classLoader.loadClass("org.commonmark.parser.IncludeSourceSpans")
        val value = option.enumConstants.single { it.toString() == "BLOCKS_AND_INLINES" }
        builder.javaClass.getMethod("includeSourceSpans", option).invoke(builder, value)
        if (options) {
            set(builder, "maxOpenBlockParsers", 3)
            set(builder, "maxInlineNesting", 2)
        }
        build(builder)
    }
    private val renderers = listOf("html.HtmlRenderer", "text.TextContentRenderer", "markdown.MarkdownRenderer")
        .associateWith { build(static("org.commonmark.renderer.$it", "builder")) } + textRenderers()

    private fun textRenderers(): Map<String, Any> {
        val option = classLoader.loadClass("org.commonmark.renderer.text.LineBreakRendering")
        return option.enumConstants.associate { value ->
            val builder = static("org.commonmark.renderer.text.TextContentRenderer", "builder")
            builder.javaClass.getMethod("lineBreakRendering", option).invoke(builder, value)
            "text.TextContentRenderer $value" to build(builder)
        }
    }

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
        when (node.javaClass.simpleName) {
            "YamlFrontMatterNode" -> append(" ${get(node, "getKey")}=${get(node, "getValues")}")
            "YamlFrontMatterRawContent" -> append(" ${get(node, "getContent")}")
        }
        append(" ${get(node, "getSourceSpans")}\n")
        var child = get(node, "getFirstChild")
        while (child != null) {
            appendTree(child, depth + 1)
            child = get(child, "getNext")
        }
    }

    private fun get(target: Any, getter: String): Any? = target.javaClass.getMethod(getter).invoke(target)

    private fun set(builder: Any, option: String, value: Any) {
        builder.javaClass.getMethod(option, value::class.javaPrimitiveType).invoke(builder, value)
    }

    private fun describe(e: InvocationTargetException) = "throws ${e.targetException.javaClass.simpleName}"

    private fun build(builder: Any): Any {
        builder.javaClass.getMethod("extensions", Iterable::class.java).invoke(builder, extensions)
        return get(builder, "build")!!
    }

    /** Calls a static method in Java, or the companion object's method in Kotlin. */
    private fun static(className: String, method: String): Any = invokeStatic(className) { type, target ->
        type.getMethod(method).invoke(target)
    }

    private fun static(className: String, method: String, parameter: Class<*>, value: Any): Any =
        invokeStatic(className) { type, target -> type.getMethod(method, parameter).invoke(target, value) }

    private fun invokeStatic(className: String, invoke: (Class<*>, Any?) -> Any): Any {
        val type = classLoader.loadClass(className)
        val companion = type.fields.find { it.name == "Companion" }?.get(null)
        return invoke(companion?.javaClass ?: type, companion)
    }

    companion object {
        fun kotlin(extensionNames: List<String>, options: Boolean) =
            Library(Library::class.java.classLoader, extensionNames, options)

        fun java(extensionNames: List<String>, options: Boolean): Library {
            val urls = System.getProperty("commonmarkJava.classpath").split(File.pathSeparator)
                .map { File(it).toURI().toURL() }
            val classLoader = URLClassLoader(urls.toTypedArray(), ClassLoader.getPlatformClassLoader())
            return Library(classLoader, extensionNames, options)
        }
    }
}
