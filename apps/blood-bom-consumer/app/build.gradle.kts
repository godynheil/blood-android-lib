plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ph.quisto.bloodlib.bom.consumer"
    compileSdk = 35

    defaultConfig {
        applicationId = "ph.quisto.bloodlib.bom.consumer"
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
    // Import the BOM for the Blood platform
    implementation(platform("ph.quisto.bloodlib:bom:0.1.0"))

    // Declare the dependencies for the Blood libraries you want to use.
    // For example, declare the dependencies for hello, parser, and checksum.
    // The BOM pins all three to 0.1.0, so no version is needed here.
    // No jniLibs/, no build.sh, no System.loadLibrary.
    // Deliberately not a dependency: ph.quisto.bloodlib:all:0.1.0, which
    // re-publishes the same three facades and would clash on classes.
    implementation("ph.quisto.bloodlib:hello")
    implementation("ph.quisto.bloodlib:parser")
    implementation("ph.quisto.bloodlib:checksum")
}
