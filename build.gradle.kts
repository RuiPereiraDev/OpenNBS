import java.time.Year

plugins {
    id("maven-publish")
    alias(libs.plugins.kotlin)
    alias(libs.plugins.dokka)
    alias(libs.plugins.kover)
}

group = "dev.ruipereira.opennbs"
version = "1.1.1-dev"

dependencies {
    testImplementation(kotlin("test"))
}

val javadocJar = tasks.register<Jar>("javadocJar") {
    group = BasePlugin.BUILD_GROUP
    description = "Assembles a jar archive containing the Dokka HTML documentation."
    archiveClassifier = "javadoc"
    from(tasks.dokkaGeneratePublicationHtml.flatMap { it.outputDirectory })
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            artifactId = "opennbs"
            from(components["java"])
            artifact(javadocJar)

            pom {
                name = "OpenNBS"
                description = "A Kotlin library for reading and writing Note Block Song (.nbs) files."
                url = "https://github.com/RuiPereiraDev/OpenNBS"
                inceptionYear = "2026"

                licenses {
                    license {
                        name = "MIT License"
                        url = "https://opensource.org/licenses/MIT"
                        distribution = "https://opensource.org/licenses/MIT"
                    }
                }

                developers {
                    developer {
                        name = "Rui Pereira"
                        email = "me@ruipereira.dev"
                    }
                }

                scm {
                    url = "https://github.com/RuiPereiraDev/OpenNBS"
                    connection = "scm:git:git://github.com/RuiPereiraDev/OpenNBS.git"
                    developerConnection = "scm:git:ssh://github.com:RuiPereiraDev/OpenNBS.git"
                }
            }
        }
    }
}

java {
    withSourcesJar()
}

kotlin {
    explicitApi()

    jvmToolchain(8)
}

dokka {
    val sourceLinkRef = version.toString().let { v ->
        if (v.endsWith("-dev") || v.endsWith("-SNAPSHOT")) "main" else "v$v"
    }

    dokkaSourceSets.main {
        jdkVersion = 8
        reportUndocumented = true
        includes.from("docs/module.md")

        sourceLink {
            localDirectory = layout.projectDirectory.dir("src/main/kotlin")
            remoteUrl("https://github.com/RuiPereiraDev/OpenNBS/blob/$sourceLinkRef/src/main/kotlin")
            remoteLineSuffix = "#L"
        }
    }

    dokkaPublications.html {
        failOnWarning = true
    }

    pluginsConfiguration.html {
        homepageLink = "https://github.com/RuiPereiraDev/OpenNBS"
        val currentYear = Year.now().value
        val copyrightYears = if (currentYear > 2026) "2026–$currentYear" else "2026"
        footerMessage = "© $copyrightYears Rui Pereira"
    }
}

tasks {
    jar {
        from(file("LICENSE"))
    }
}
