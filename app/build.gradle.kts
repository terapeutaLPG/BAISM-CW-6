plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "pl.fabiszak.baism6"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "pl.fabiszak.baism6"
        minSdk { version = release(26) }
        targetSdk { version = release(37) }
        versionCode = 1
        versionName = "1.0"

        // schemat redirect uri: myapp://oauth2redirect/callback
        addManifestPlaceholders(mapOf("lokksmithRedirectScheme" to "myapp"))
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("dev.lokksmith:lokksmith-compose:2.6.0")

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.compose.ui:ui:1.12.1")
    implementation("androidx.compose.foundation:foundation:1.12.1")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}
