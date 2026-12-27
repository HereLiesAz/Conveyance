import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose)
    `maven-publish`
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())

    androidLibrary {
        namespace = "com.hereliesaz.conveyance.compose"
        // Compose 1.13 requires at least 37.1; 37.2 is the latest stable. A minor API level is not expressible as a bare integer.
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 }
        }
        minSdk = libs.versions.minSdk.get().toInt()
    }
    jvm("desktop")
    js {
        browser()
        binaries.executable()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":conveyance-core"))
            api(project(":conveyance-score"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
        }
        // The platform's own Back and its reduce-motion setting are the two things common code
        // cannot read; Platform.android.kt is where they are read.
        // compileOnly: the host app already ships activity-compose, and its version, not this
        // library's, is the one that should run.
        androidMain.dependencies {
            compileOnly(libs.androidx.activity.compose)
        }
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    testLogging { events("passed", "failed", "skipped") }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("Conveyance Compose")
            description.set(
                "The multiplatform Compose binding: the Escort, the Migration, the Ghost, Enter " +
                    "and Return, rendered as motion the framework draws rather than the application.",
            )
        }
    }
}
