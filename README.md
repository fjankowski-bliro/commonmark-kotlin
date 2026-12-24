# Commonmark-Kotlin

[![License](https://img.shields.io/badge/License-BSD%202--Clause-orange.svg)](https://opensource.org/licenses/BSD-2-Clause)
[![Kotlin](https://img.shields.io/badge/kotlin-multiplatform-blue.svg?logo=kotlin)]([http://kotlinlang.org](https://www.jetbrains.com/kotlin-multiplatform/))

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
- **commonmark-ext-gfm-strikethrough** - GitHub Flavored Markdown strikethrough
- **commonmark-ext-gfm-tables** - GitHub Flavored Markdown tables
- **commonmark-ext-heading-anchor** - Heading anchors
- **commonmark-ext-image-attributes** - Image attributes
- **commonmark-ext-ins** - Inserted text support
- **commonmark-ext-latex** - LaTeX math formulas
- **commonmark-ext-task-list-items** - Task list items
- **commonmark-ext-yaml-front-matter** - YAML front matter

## Installation

### Gradle (Kotlin DSL)

Add the following to your `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        mavenCentral() // or maven { url = uri("https://jitpack.io") }
    }
}
```

Then, add the dependencies in your `build.gradle.kts`:

### Android

```kotlin
dependencies {
    implementation("io.github.darriousliu:commonmark:0.26.0")
    // Optional extensions
    implementation("io.github.darriousliu:commonmark-ext-autolink:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-footnotes:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-gfm-strikethrough:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-gfm-tables:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-heading-anchor:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-image-attributes:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-ins:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-task-list-items:0.26.0")
    implementation("io.github.darriousliu:commonmark-ext-latex:0.26.0")
}
```

### Kotlin Multiplatform:

```kotlin 
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.darriousliu:commonmark:0.26.0")
            // Optional extensions
            implementation("io.github.darriousliu:commonmark-ext-autolink:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-footnotes:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-gfm-strikethrough:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-gfm-tables:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-heading-anchor:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-image-attributes:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-ins:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-task-list-items:0.26.0")
            implementation("io.github.darriousliu:commonmark-ext-latex:0.26.0")
        }
    }
}
```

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

### Examples

See the [examples](https://github.com/commonmark/commonmark-java#usage) in the commonmark-java project