plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.crystalplayz.ransom"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.crystalplayz.ransom"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Keep Java and Kotlin bytecode targets aligned.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // MediaPlayer uses AssetFileDescriptor.openFd(), which requires uncompressed MP3 assets.
    androidResources {
        noCompress += "mp3"
    }

    buildFeatures { buildConfig = true }
}
