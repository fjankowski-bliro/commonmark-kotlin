plugins {
    id("multiplatform")
    id("publish")

}

kotlin {
    androidLibrary {
        namespace = "org.commonmark.ext.latex"
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":commonmark"))
            }
        }
    }
}
