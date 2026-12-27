plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose)
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())

    // Mobile and tablets are the reason this framework exists at all -- a desktop-only demo never
    // put a gesture, an Escort, or a felt refusal under an actual thumb. This target is what
    // conveyance-demo-android links against; nothing here is desktop-specific, so it costs nothing
    // to share.
    androidLibrary {
        namespace = "com.hereliesaz.conveyance.demo"
        // Compose 1.13 requires at least 37.1; 37.2 is the latest stable. A minor API level is not expressible as a bare integer.
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 }
        }
        minSdk = libs.versions.minSdk.get().toInt()
        // The photographs are Compose resources, which this plugin packages for Android only when
        // the target's own resource support is on; it is off by default. Without it the Android
        // launcher would have no pictures to show. The same switch convey's library sets.
        androidResources {
            enable = true
        }
    }
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(project(":conveyance-compose"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material)
            implementation(compose.ui)
            // The roll's photographs, read from common code on every target.
            implementation(compose.components.resources)
        }
        // No external design-system libraries: the demo is built from this repository's own
        // modules, so it resolves from this build alone and nothing it shows depends on a
        // third-party artifact that may not publish every target.
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(project(":conveyance-auditor"))
                // The auditor keeps Jackson internal, correctly; the harness serialises the bundle
                // itself and so needs its own.
                implementation(libs.jackson.kotlin)
            }
        }
    }
}

compose.resources {
    // A stable, demo-local package for the generated Res class, rather than one derived from the
    // Gradle project's group and name.
    packageOfResClass = "com.hereliesaz.conveyance.demo.resources"
    publicResClass = false
}

compose.desktop {
    application {
        mainClass = "com.hereliesaz.conveyance.demo.MainKt"
    }
}

tasks.withType<Test>().configureEach {
    // Rendering happens off-screen; there is no display in CI and none is needed.
    systemProperty("java.awt.headless", "true")
    // FULL puts each failure's assertion message in the CI log itself, so a failing film or audit
    // can be read without downloading the test-report artifact.
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    // RenderMotion holds every captured frame of a film in memory before writing it out --
    // several dozen full-resolution ARGB frames per test, several films per run. The default
    // heap is sized for ordinary unit tests and starts failing with OutOfMemoryError once enough
    // of them run in the same worker, which is a resource limit, not a defect in what the films
    // are testing.
    maxHeapSize = "2g"
}
