plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.belajaryuk.android"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "app.belajaryuk.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // The account server. Debug talks to a local one (adb reverse tcp:8080 tcp:8080); release has none, which hides
    // the account feature, unless -PbelajarYuk.serverUrl gives an https address.
    val serverUrl = providers.gradleProperty("belajarYuk.serverUrl").orNull
    buildTypes {
        debug {
            buildConfigField("String", "SERVER_URL", "\"${serverUrl ?: "http://localhost:8080"}\"")
        }
        release {
            // An http address (meant for debug) leaves release without a server rather than sending in the clear.
            val url = serverUrl?.takeIf { it.startsWith("https://") }.orEmpty()
            buildConfigField("String", "SERVER_URL", "\"$url\"")
        }
    }

    lint {
        error += "MissingTranslation"
    }

    // The language is chosen inside the app, so an app bundle must ship both languages to every phone.
    bundle {
        language {
            enableSplit = false
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.media3.exoplayer)
    // Equations on the note canvas, drawn natively (no WebView, so the lock gains no way out).
    implementation(libs.jlatexmath.android)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.compose)
    testImplementation(libs.kotlin.test.junit)
    // Unit tests only: Android ships its own org.json.
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
