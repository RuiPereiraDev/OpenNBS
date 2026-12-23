import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.SourcesJar
import java.time.Year

plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.dokka)
    alias(libs.plugins.kover)
    alias(libs.plugins.vanniktech.maven.publish)
}

group = "dev.ruipereira.opennbs"
version = "1.1.1-dev"

dependencies {
    testImplementation(kotlin("test"))
}

kotlin {
    explicitApi()

    jvmToolchain(8)
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)

    val isPublishingToMavenCentral = gradle.startParameter.taskNames.any {
        it.contains("MavenCentral", ignoreCase = true)
    }
    val hasSigningCredentials = providers.gradleProperty("signingInMemoryKey").isPresent ||
        providers.gradleProperty("signing.keyId").isPresent
    if (isPublishingToMavenCentral || hasSigningCredentials) {
        signAllPublications()
    }

    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources(),
        )
    )

    coordinates(group.toString(), "opennbs", version.toString())

    pom {
        name = "OpenNBS"
        description = "A Kotlin library for reading and writing Note Block Song (.nbs) files."
        url = "https://github.com/RuiPereiraDev/OpenNBS"
        inceptionYear = "2026"

        licenses {
            license {
                name = "MIT License"
                url = "https://opensource.org/licenses/MIT"
                distribution = "repo"
            }
        }

        developers {
            developer {
                id = "RuiPereiraDev"
                name = "Rui Pereira"
                email = "me@ruipereira.dev"
                url = "https://ruipereira.dev"
            }
        }

        scm {
            url = "https://github.com/RuiPereiraDev/OpenNBS"
            connection = "scm:git:git://github.com/RuiPereiraDev/OpenNBS.git"
            developerConnection = "scm:git:ssh://github.com:RuiPereiraDev/OpenNBS.git"
        }
    }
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
