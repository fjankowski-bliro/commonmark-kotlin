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
                implementation(libs.kotlin.test)
            }
        }
    }
}

dependencies {
    "jvmTestImplementation"(libs.commonmark.testUtil) {
        isTransitive = false
    }
}
