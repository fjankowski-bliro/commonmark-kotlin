plugins {
    id("multiplatform")
    id("publish")

}

kotlin {
    androidLibrary {
        namespace = "org.commonmark.ext.gfm.tables"
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":commonmark"))
            }
        }
    }
}
