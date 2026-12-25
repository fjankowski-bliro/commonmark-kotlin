plugins {
    id("multiplatform")
    id("publish")
}

kotlin {
    androidLibrary {
        namespace = "org.commonmark.ext.gfm.strikethrough"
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
