plugins {
    id("multiplatform")
    id("publish")
}

kotlin {
    androidLibrary {
        namespace = "com.commonmark.ext.autolink"
    }

    sourceSets {
        commonMain {
            dependencies {
                api(project(":commonmark"))
            }
        }
        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
    }
}
