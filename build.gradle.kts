import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

// Every plugin is resolved once here, so a subproject's `alias(...)` only applies it.
// Declaring a version in two places is how a build starts needing a manual.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
}

// One API reference across the publishable modules: `./gradlew dokkaGenerate` writes it to
// build/dokka/html. The demo modules are applications, not API surface, so they are not listed.
dependencies {
    dokka(project(":conveyance-core"))
    dokka(project(":conveyance-compose"))
    dokka(project(":conveyance-score"))
    dokka(project(":conveyance-auditor"))
}

// Coordinates every publishable module shares. The version lives in version.properties and
// nowhere else: a release changes that one line and the release tags that commit with the same
// value (docs/PUBLISHING.md); CI refuses a tag that disagrees. `-PpublicationVersion=` overrides it
// for a publish run; JitPack replaces group and version with the git tag it builds.
val conveyanceVersion: String = java.util.Properties().run {
    rootProject.file("version.properties").inputStream().use { load(it) }
    getProperty("version").trim()
}

allprojects {
    group = "com.hereliesaz.conveyance"
    version = providers.gradleProperty("publicationVersion").orElse(conveyanceVersion).get()
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")

    // The demo is an application built to prove the framework, not a piece of the framework's
    // API surface -- there is nothing there a consumer needs a reference for. Its Android launcher
    // is even less of one: an Activity and a manifest, nothing else.
    if (name != "conveyance-demo" && name != "conveyance-demo-android") {
        apply(plugin = "org.jetbrains.dokka")
    }

    // The library is built with a current compiler but speaks an older language and API level, so a
    // consumer on an older Kotlin is not forced up to this build's. Toolchain pins describe how the
    // library is built, not what a consumer must run.
    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
            compilerOptions {
                languageVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_3)
                apiVersion.set(org.jetbrains.kotlin.gradle.dsl.KotlinVersion.KOTLIN_2_3)
            }
        }
    }

    extensions.configure<DetektExtension> {
        parallel = true
        buildUponDefaultConfig = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
        // Kotlin Multiplatform keeps its code in src/commonMain, src/desktopMain and so on;
        // detekt's default source list (src/main/kotlin and friends) would skip all of it.
        source.setFrom(layout.projectDirectory.dir("src"))
        // A module's accepted findings live in config/detekt/baseline-<module>.xml, so new
        // findings are what a run reports.
        val baselineFile = rootProject.file("config/detekt/baseline-$name.xml")
        if (baselineFile.exists()) baseline = baselineFile
        // A rule violation is a report, not a broken build. The Conscience is the layer that
        // blocks, and it blocks on the framework's own laws rather than on style.
        // -PdetektStrict turns the report into a failure.
        ignoreFailures = !providers.gradleProperty("detektStrict").isPresent
        basePath = rootProject.projectDir.absolutePath
    }

    // The POM metadata every publishable module shares. A module opts in by applying
    // maven-publish and registering its own publication(s); what that publication says about the
    // project as a whole -- source repository, who to credit -- is answered once, here, rather
    // than by four build files that each had to remember to say the same thing.
    // License matches the LICENSE file at the repo root (Apache 2.0, same as convey/convey-web).
    pluginManager.withPlugin("maven-publish") {
        extensions.configure<PublishingExtension> {
            if (providers.gradleProperty("publicationVersion").isPresent) {
                repositories {
                    maven {
                        name = "GitHubPackages"
                        url = uri("https://maven.pkg.github.com/HereLiesAz/Conveyance")
                        credentials {
                            username = System.getenv("GITHUB_ACTOR")
                            password = System.getenv("GITHUB_TOKEN")
                        }
                    }
                }
            }
            publications.withType<MavenPublication>().configureEach {
                pom {
                    url.set("https://github.com/HereLiesAz/Conveyance")
                    licenses {
                        license {
                            name.set("Apache License 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0")
                        }
                    }
                    developers {
                        developer {
                            id.set("HereLiesAz")
                            name.set("HereLiesAz")
                            url.set("https://github.com/HereLiesAz")
                        }
                    }
                    scm {
                        url.set("https://github.com/HereLiesAz/Conveyance")
                        connection.set("scm:git:https://github.com/HereLiesAz/Conveyance.git")
                        developerConnection.set("scm:git:ssh://git@github.com/HereLiesAz/Conveyance.git")
                    }
                }
            }
        }
    }
}
