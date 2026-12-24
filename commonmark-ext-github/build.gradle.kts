plugins {
    id("multiplatform")
    id("publish")

}

kotlin {
    androidLibrary {
        namespace = "org.commonmark.ext.github"
    }

    sourceSets {
        commonMain {
            dependencies {
                api(project(":commonmark"))
                api(project(":commonmark-ext-autolink"))
                api(project(":commonmark-ext-footnotes"))
                api(project(":commonmark-ext-gfm-alerts"))
                api(project(":commonmark-ext-gfm-strikethrough"))
                api(project(":commonmark-ext-gfm-tables"))
                api(project(":commonmark-ext-task-list-items"))
                implementation(libs.kotlin.stdlib)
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
    coordinates(group.toString(), "commonmark-ext-github", version.toString())
}
