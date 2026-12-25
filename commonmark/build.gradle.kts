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
                implementation(libs.okio)
            }
        }
    }
}

dependencies {
    "jvmTestImplementation"(libs.commonmark.testUtil) {
        isTransitive = false
    }
}
