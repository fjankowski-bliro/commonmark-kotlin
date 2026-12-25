plugins {
    id("multiplatform")
    id("publish")
}

kotlin {
    androidLibrary {
        namespace = "org.commonmark"
    }

    sourceSets {
        commonMain {
            dependencies {
                api(libs.okio)
            }
        }
        commonTest {
            dependencies {
                // For MarkdownStreamTest, which has to work with every extension
                implementation(project(":commonmark-ext-github"))
                implementation(project(":commonmark-ext-image-attributes"))
                implementation(project(":commonmark-ext-ins"))
                implementation(project(":commonmark-ext-latex"))
                implementation(project(":commonmark-ext-yaml-front-matter"))
            }
        }
    }
}

dependencies {
    "jvmTestImplementation"(libs.commonmark.testUtil) {
        isTransitive = false
    }
}
