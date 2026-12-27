import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    `maven-publish`
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())

    androidLibrary {
        namespace = "com.hereliesaz.conveyance.core"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 }
        }
        minSdk = libs.versions.minSdk.get().toInt()
    }
    jvm("desktop")
    js { browser() }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }
    // convey (Compose Multiplatform) targets iOS and depends on this module, so the model has to
    // compile there too. Kotlin/Native's iOS toolchain needs a macOS host; elsewhere
    // kotlin.native.ignoreDisabledTargets (gradle.properties) skips these quietly.
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        // The core carries no UI toolkit, no platform, and no runtime dependency of any kind.
        // If a production dependency ever appears below, the model has stopped being portable.
        allWarningsAsErrors.set(true)
    }

    sourceSets {
        commonMain {
            // Preserve the existing source path while the formerly-JVM module becomes KMP.
            kotlin.srcDir("src/main/kotlin")
        }
        commonTest {
            // The tests are plain common Kotlin, so every target that can run tests compiles them:
            // a platform-specific API slipping into the model fails here, not in a consumer.
            // desktopTest is the CI gate and runs anywhere; jsBrowserTest and wasmJsBrowserTest
            // additionally need a Chrome binary (set CHROME_BIN), and the Android target has no
            // host test configured.
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        val desktopTest by getting {
            dependencies {
                implementation(libs.junit.platform.launcher)
            }
        }
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("Conveyance Core")
            description.set(
                "The multiplatform type system: acts, consequences, gates, places and the rules " +
                    "that make an illegal interface state unrepresentable, with no UI toolkit dependency.",
            )
        }
    }
}
