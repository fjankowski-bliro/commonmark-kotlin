plugins {
    id("com.vanniktech.maven.publish")
}

group = "io.github.fjankowski-bliro"
version = findProperty("version")?.toString().orEmpty()

val commonPom = Action<MavenPom> {
    name.set("Commonmark-Kotlin")
    description.set("A multiplatform library for parsing CommonMark Markdown syntax in Kotlin")
    url.set("https://github.com/fjankowski-bliro/commonmark-kotlin")

    licenses {
        license {
            name.set("BSD 2-Clause License")
            url.set("https://opensource.org/licenses/BSD-2-Clause")
        }
    }
    developers {
        developer {
            id.set("darriousliu")
            name.set("Darrious Liu")
        }
    }
    scm {
        url.set("https://github.com/fjankowski-bliro/commonmark-kotlin")
        connection.set("scm:git:git://github.com/fjankowski-bliro/commonmark-kotlin.git")
        developerConnection.set("scm:git:git://github.com/fjankowski-bliro/commonmark-kotlin.git")
    }
}

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/fjankowski-bliro/commonmark-kotlin")
            credentials(PasswordCredentials::class)
        }
    }
    publications {
        publications.withType<MavenPublication> {
            groupId = project.group.toString()
            version = project.version.toString()

            pom(commonPom)
        }
    }
}

mavenPublishing {
    publishToMavenCentral()

    // Maven Central requires signatures, GitHub Packages does not
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()

    pom(commonPom)
}