// A plain Android application, deliberately not a Kotlin Multiplatform module -- AGP 9 does not
// allow com.android.application and the KMP library plugin in the same module, and this module's
// only job is to be the launcher: an Activity, a manifest, and a dependency on conveyance-demo's
// shared commonMain, where Gallery actually lives.
// AGP 9's application plugin carries its own built-in Kotlin support; applying
// org.jetbrains.kotlin.android alongside it is now a hard error rather than a no-op.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose)
}

// The launcher takes its version from the same version.properties every published module does,
// so there is no second number to forget. versionCode packs major.minor.patch as MMmmpp.
val releaseParts = project.version.toString().substringBefore('-').split('.').map { it.toInt() }

android {
    namespace = "com.hereliesaz.conveyance.demo.android"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.hereliesaz.conveyance.demo.android"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.compileSdk.get().toInt()
        versionCode = releaseParts[0] * 10_000 + releaseParts[1] * 100 + releaseParts[2]
        versionName = project.version.toString()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(libs.versions.jvmToolchain.get().toInt())
}

dependencies {
    implementation(project(":conveyance-demo"))
    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.material)
    implementation(compose.ui)
    implementation(libs.androidx.activity.compose)
}
