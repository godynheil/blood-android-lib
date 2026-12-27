plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ph.quisto.bloodlib.rational.consumer"
    compileSdk = 35

    defaultConfig {
        applicationId = "ph.quisto.bloodlib.rational.consumer"
        minSdk = 28 // Inherited from the Blood library's android-arm64 floor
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

dependencies {
    // Only the SDK. No jniLibs/, no build.sh, no System.loadLibrary in this app.
    implementation("ph.quisto.bloodlib:rational:0.1.0")
}
