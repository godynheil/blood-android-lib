plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ph.quisto.bloodlib.demo"
    compileSdk = 35

    defaultConfig {
        applicationId = "ph.quisto.bloodlib.demo"
        minSdk = 28 // Inherited from the Blood libraries' android-arm64 floor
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
    implementation("ph.quisto.bloodlib:hello:0.1.0")
    implementation("ph.quisto.bloodlib:parser:0.1.0")
    implementation("ph.quisto.bloodlib:checksum:0.1.0")
}
