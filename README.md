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

### Android

```kotlin
dependencies {
    implementation("io.github.fjankowski-bliro:commonmark:0.33.0")
    // Optional extensions
    implementation("io.github.fjankowski-bliro:commonmark-ext-autolink:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-footnotes:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-alerts:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-strikethrough:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-tables:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-github:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-heading-anchor:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-image-attributes:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-ins:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-task-list-items:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-latex:0.33.0")
    implementation("io.github.fjankowski-bliro:commonmark-ext-yaml-front-matter:0.33.0")
}
```

Android apps also need [core library desugaring](https://developer.android.com/studio/write/java8-support#library-desugaring):

```kotlin
android {
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
```

### Kotlin Multiplatform:

```kotlin 
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.fjankowski-bliro:commonmark:0.33.0")
            // Optional extensions
            implementation("io.github.fjankowski-bliro:commonmark-ext-autolink:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-footnotes:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-alerts:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-strikethrough:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-gfm-tables:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-github:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-heading-anchor:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-image-attributes:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-ins:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-task-list-items:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-latex:0.33.0")
            implementation("io.github.fjankowski-bliro:commonmark-ext-yaml-front-matter:0.33.0")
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

#### Writing YAML front matter back

By default, `YamlFrontMatterExtension` only understands a small part of YAML. Nested keys, comments and text after `>` or
`|-`, for example, are lost or changed when you render the document to Markdown. If you load and save documents, keep the
front matter as it is:

```kotlin
val extension = YamlFrontMatterExtension.create(RawContentParser.Factory())
```

`YamlFrontMatterVisitor.readRawContent(document)` returns it, for example to read it with a YAML library.

### Upgrading from 0.26

This version corresponds to commonmark-java 0.33.0. The changes that can affect existing code:

- `AutolinkExtension` also links addresses without a scheme, such as `www.example.com`. To turn that off, use
  `AutolinkExtension.builder().linkTypes(AutolinkType.URL, AutolinkType.EMAIL).build()`.
- To guard against malicious input, blocks and inline nodes that are nested more than 100 levels deep are parsed as text.
  Each level of a list counts twice, so nested lists are limited to 50 levels. Change it with `maxOpenBlockParsers` and
  `maxInlineNesting` on `Parser.builder()`.
- Parsing a table with more than 1,000,000 cells throws an `IllegalArgumentException`. Change it with
  `TablesExtension.builder().maxCells(...)`.
- Getters and setters such as `Node.parent()`, `setSourceSpans()` and `Scanner.position()` are properties now, and classes
  in `internal` packages are no longer public.
- Custom link processors have to pass their scanner to `LinkInfo.text(scanner)`, which had no parameter before.
- `literal` of `FencedCodeBlock` and `HtmlBlock`, and `destination` of `Link`, `Image` and `LinkReferenceDefinition`, can no
  longer be `null`.
- Nested lists are indented differently when rendered to text.

See the [changelog of commonmark-java](https://github.com/commonmark/commonmark-java/blob/main/CHANGELOG.md) for the
details.

### Examples

See the [examples](https://github.com/commonmark/commonmark-java#usage) in the commonmark-java project