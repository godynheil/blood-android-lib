plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ph.quisto.bloodlib.checksum.sample"
    compileSdk = 35

    defaultConfig {
        applicationId = "ph.quisto.bloodlib.checksum.sample"
        minSdk = 28 // Blood's android-arm64 floor is API 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
