# Commonmark-Kotlin

[![License](https://img.shields.io/badge/License-BSD%202--Clause-orange.svg)](https://opensource.org/licenses/BSD-2-Clause)
[![Kotlin](https://img.shields.io/badge/kotlin-multiplatform-blue.svg?logo=kotlin)](https://www.jetbrains.com/kotlin-multiplatform/)

A Kotlin Multiplatform library for parsing CommonMark Markdown syntax, adapted from the
original [commonmark-java](https://github.com/commonmark/commonmark-java) project,
with all Java files converted to Kotlin.

Forked from [darriousliu/commonmark-kotlin](https://github.com/darriousliu/commonmark-kotlin).

This library aims to make `commonmark-java` usable in Kotlin Multiplatform, providing parsing and
rendering of CommonMark Markdown syntax.

## Features

- 🚀 **Kotlin Multiplatform**: Supports Android, JVM, Apple, Linux, Windows, JS, and Wasm targets
- 📝 **CommonMark Compliant**: Full support for the CommonMark specification
- 🔧 **Extensible**: Supports a variety of extensions
- 🎯 **Type Safe**: Written entirely in Kotlin with type safety

## Supported Platforms

- **Android** - Android applications (API 23 or later)
- **JVM** - Java Virtual Machine 11 or later (desktop applications, servers)
- **Apple** - iOS, macOS, watchOS, and tvOS
- **Linux** - x64 and arm64
- **Windows** - x64 (MinGW)
- **JS** - Browser and Node.js
- **Wasm** - wasmJs (Node.js)

## Extensions

This library includes several useful extensions:

- **commonmark-ext-autolink** - Automatic link detection
- **commonmark-ext-footnotes** - Footnote support
- **commonmark-ext-gfm-alerts** - GitHub Flavored Markdown alerts (`> [!NOTE]`)
- **commonmark-ext-gfm-strikethrough** - GitHub Flavored Markdown strikethrough
- **commonmark-ext-gfm-tables** - GitHub Flavored Markdown tables
- **commonmark-ext-github** - All extensions for GitHub's Markdown in one: autolink, footnotes, alerts, strikethrough,
  tables and task list items (`GitHubExtensions.create()`)
- **commonmark-ext-heading-anchor** - Heading anchors
- **commonmark-ext-image-attributes** - Image attributes
- **commonmark-ext-ins** - Inserted text support
- **commonmark-ext-latex** - LaTeX math formulas
- **commonmark-ext-task-list-items** - Task list items
- **commonmark-ext-yaml-front-matter** - YAML front matter

## Installation

### Gradle (Kotlin DSL)

The packages are published to GitHub Packages, which requires a login even for public packages. Create a
[classic personal access token](https://github.com/settings/tokens) with the `read:packages` scope and add it to
`~/.gradle/gradle.properties`, not to your project:

```properties
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_TOKEN
```

Add the repository to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.github.com/fjankowski-bliro/commonmark-kotlin") {
            credentials {
                username = providers.gradleProperty("gpr.user").get()
                password = providers.gradleProperty("gpr.key").get()
            }
            content { includeGroup("io.github.fjankowski-bliro") }
        }
    }
}
```

Then, add the dependencies in your `build.gradle.kts`:

```kotlin 
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.fjankowski-bliro:commonmark:0.33.0-1")
            // Optional extensions
            implementation("io.github.fjankowski-bliro:commonmark-ext-autolink:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-footnotes:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-alerts:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-strikethrough:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-tables:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-github:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-heading-anchor:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-image-attributes:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-ins:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-task-list-items:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-latex:0.33.0-1")
            implementation("io.github.fjankowski-bliro:commonmark-ext-yaml-front-matter:0.33.0-1")
        }
    }
}
```

In an Android or JVM project, put the same `implementation` lines in the top-level `dependencies` block.

## Usage

### Basic Usage

```kotlin
val parser = Parser.builder().build()
val document = parser.parse("This is _Sparta_")
val renderer = HtmlRenderer.builder().build()
val html = renderer.render(document) // "<p>This is <em>Sparta</em></p>\n"
```

### Using Extensions

```kotlin
val extensions = listOf(TablesExtension.create())
val parser = Parser.builder()
    .extensions(extensions)
    .build()
val renderer = HtmlRenderer.builder()
    .extensions(extensions)
    .build()

val markdown = """
| Feature | Support |
|---------|---------|
| Tables  | ✅      |
| Kotlin  | ✅      |
"""

val document = parser.parse(markdown)
val html = renderer.render(document)
```

#### Custom LaTeX rendering

`LatexExtension` writes formulas to HTML and Markdown with their delimiters. To render them differently, add your own
node renderer **before** the extensions, because the first renderer for a node type wins:

```kotlin
val renderer = HtmlRenderer.builder()
    .nodeRendererFactory(myLatexRendererFactory)
    .extensions(listOf(LatexExtension.create()))
    .build()
```

#### Writing YAML front matter back

By default, `YamlFrontMatterExtension` only understands a small part of YAML. Nested keys, comments and text after `>` or
`|-`, for example, are lost or changed when you render the document to Markdown. If you load and save documents, keep the
front matter as it is:

```kotlin
val extension = YamlFrontMatterExtension.create(RawContentParser.Factory())
```

`YamlFrontMatterVisitor.readRawContent(document)` returns it, for example to read it with a YAML library.

### Streaming

If a text arrives in chunks, e.g. from an LLM, use a stream instead of parsing the whole text again for every chunk:

```kotlin
val stream = parser.openStream()
val finished = mutableListOf<Node>()

chunks.collect { chunk ->
    val update = stream.append(chunk)
    finished += update.finished // top-level nodes that can't change any more, returned only once
    show(finished + update.tail) // the tail is replaced with every chunk
}
```

The finished nodes and the tail are the same as the top-level nodes of `parser.parse(textSoFar)`, with one exception:
finished nodes don't know link reference and footnote definitions that come after them, so `[foo]` stays text there. If your
texts can have definitions at the end, call `parser.parse(fullText)` once after the last chunk and show that result.

To render HTML, put all nodes into one document. If you render them one by one, footnotes are lost and heading IDs can
repeat:

```kotlin
val document = Document()
(finished + update.tail).forEach { document.appendChild(it) }
val html = renderer.render(document) // renders the whole text again, unlike the parsing
```

The time per chunk depends on the length of the tail. One very long list, table or code block is a single block, so it
gets slower while it grows.

### Upgrading from 0.26

This version corresponds to commonmark-java 0.33.0. A number after the dash, as in `0.33.0-1`, counts further releases of
this library for the same commonmark-java version. The changes that can affect existing code:

- `AutolinkExtension` also links addresses without a scheme, such as `www.example.com`. To turn that off, use
  `AutolinkExtension.builder().linkTypes(AutolinkType.URL, AutolinkType.EMAIL).build()`.
- The classes in `org.nibor.autolink` are gone. They were a copy of
  [autolink-java](https://github.com/robinst/autolink-java) and clashed with it. If you used them, add that library.
- To guard against malicious input, blocks and inline nodes that are nested more than 100 levels deep are parsed as text.
  Each level of a list counts twice, so nested lists are limited to 50 levels. Change it with `maxOpenBlockParsers` and
  `maxInlineNesting` on `Parser.builder()`.
- Parsing a table with more than 1,000,000 cells throws an `IllegalArgumentException`. Change it with
  `TablesExtension.builder().maxCells(...)`.
- Getters and setters such as `Node.parent()`, `setSourceSpans()` and `Scanner.position()` are properties now, and classes
  in `internal` packages are no longer public.
- Custom link processors have to pass their scanner to `LinkInfo.text(scanner)`, which had no parameter before.
- `literal` of `FencedCodeBlock` and `HtmlBlock`, and `destination` of `Link`, `Image` and `LinkReferenceDefinition`, can no
  longer be `null` (since 0.33.0-1).
- Nested lists are indented differently when rendered to text.

See the [changelog of commonmark-java](https://github.com/commonmark/commonmark-java/blob/main/CHANGELOG.md) for the
details.

### Examples

See the [examples](https://github.com/commonmark/commonmark-java#usage) in the commonmark-java project