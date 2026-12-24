plugins {
    id("multiplatform")
    id("publish")
}

kotlin {
    androidLibrary {
        namespace = "org.commonmark"

        enableCoreLibraryDesugaring = true
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                implementation(libs.okio)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}

mavenPublishing {
    coordinates(group.toString(), "commonmark", version.toString())
}

dependencies {
    coreLibraryDesugaring(libs.desugar)
    "jvmTestImplementation"(libs.commonmark.testUtil) {
        isTransitive = false
    }
}
