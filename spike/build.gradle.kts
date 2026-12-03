// Throwaway spike (plan Task 3 and 4). :app must never depend on this module.
plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "app.belajaryuk.spike"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "app.belajaryuk.spike"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
}

kotlin {
    jvmToolchain(17)
}
