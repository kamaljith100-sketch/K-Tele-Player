plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val tgApiIdInput = System.getenv("TG_API_ID").orEmpty().trim()
val tgApiId = if (tgApiIdInput.isEmpty()) 0 else requireNotNull(tgApiIdInput.toIntOrNull()) {
    "TG_API_ID must be a positive integer."
}
require(tgApiIdInput.isEmpty() || tgApiId > 0) { "TG_API_ID must be a positive integer." }
val tgApiHash = System.getenv("TG_API_HASH").orEmpty().trim()
require(tgApiHash.isEmpty() || tgApiHash.matches(Regex("[a-fA-F0-9]{32}"))) {
    "TG_API_HASH must contain 32 hexadecimal characters."
}

android {
    namespace = "com.ktele.player"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ktele.player"
        minSdk = 26
        targetSdk = 35
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        versionCode = 100
        versionName = "1.1.89"

        buildConfigField("int", "TG_API_ID", tgApiId.toString())
        buildConfigField("String", "TG_API_HASH", "\"$tgApiHash\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")

    implementation("androidx.compose.ui:ui:1.7.6")
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.6")

    implementation("io.github.tdlib-android:core:0.1.1")

    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.8.0")
    implementation("androidx.media3:media3-ui:1.8.0")
    implementation("androidx.media3:media3-session:1.8.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("com.github.TorrentStream:TorrentStream-Android:3.0.0")
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("org.videolan.android:libvlc-all:3.6.0")
}
