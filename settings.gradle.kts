pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

plugins {
    // `jvmToolchain(21)` (see libs.versions.toml) needs a real JDK 21 to compile against. Without
    // this, Gradle only ever looks at whatever JDKs happen to already be installed on the machine
    // running the build -- fine on a dev machine with one set up, but JitPack's build image ships
    // JDK 8-13 and nothing newer, and has no toolchain download repository configured on its own.
    // This plugin is exactly that: it lets Gradle fetch a matching JDK itself when none of the
    // locally installed ones satisfy the toolchain request, the same way it already does for the
    // Gradle wrapper's own distribution.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "conveyance"

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // conveyance-demo only: the sibling repos (conveyance-h2g2/-expressive/-liquid/-bacterium/
        // -space, convey) publish through JitPack, at the tags libs.versions.toml names.
        maven("https://jitpack.io")
    }
}

include(":conveyance-core")
include(":conveyance-compose")
include(":conveyance-auditor")

// The demo depends on sibling repos that depend back on this repo's published artifacts, so
// including it in every build makes a plain `./gradlew build` need the network and the siblings'
// health. It is opt-in: -Pconveyance.includeDemo=true (or the same line in
// ~/.gradle/gradle.properties).
if (providers.gradleProperty("conveyance.includeDemo").map(String::toBoolean).getOrElse(false)) {
    include(":conveyance-demo")
    include(":conveyance-demo-android")
}
