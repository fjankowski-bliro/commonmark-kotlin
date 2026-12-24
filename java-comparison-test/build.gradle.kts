plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

val extensionModules = listOf(
    "commonmark-ext-autolink",
    "commonmark-ext-footnotes",
    "commonmark-ext-gfm-alerts",
    "commonmark-ext-gfm-strikethrough",
    "commonmark-ext-gfm-tables",
    "commonmark-ext-heading-anchor",
    "commonmark-ext-image-attributes",
    "commonmark-ext-ins",
    "commonmark-ext-task-list-items",
    "commonmark-ext-yaml-front-matter",
)

// Not on the test's own classpath, because the classes have the same names as the ones in this repository
val commonmarkJava = configurations.create("commonmarkJava")

kotlin {
    jvm()

    sourceSets {
        jvmTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(project(":commonmark"))
                extensionModules.forEach { implementation(project(":$it")) }
            }
        }
    }
}

dependencies {
    (extensionModules + "commonmark").forEach {
        commonmarkJava("org.commonmark:$it:${libs.versions.commonmark.java.get()}")
    }
}

class CommonmarkJavaClasspath(@get:Classpath val files: FileCollection) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-DcommonmarkJava.classpath=${files.asPath}")
}

tasks.named<Test>("jvmTest") {
    jvmArgumentProviders.add(CommonmarkJavaClasspath(commonmarkJava))
}
