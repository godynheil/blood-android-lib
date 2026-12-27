plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "ph.quisto.bloodlib.rational"
    compileSdk = 35

    defaultConfig {
        minSdk = 28 // Blood's android-arm64 floor is API 28
    }

    // build-aar.sh copies librational.so into src/main/jniLibs/arm64-v8a/.
    // Gradle packs it into the AAR as jni/arm64-v8a/librational.so, so the
    // consumer never sees the .so in its own source tree.
    sourceSets {
        getByName("main") {
            jni.srcDirs("src/main/jniLibs")
        }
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
    // BloodCore.loadNative is the one place System.loadLibrary is called.
    implementation(project(":corelib"))
}

publishing {
    publications {
        create<MavenPublication>("rationallib") {
            groupId = "ph.quisto.bloodlib"
            artifactId = "rational"
            version = "0.1.0"
            afterEvaluate { from(components["release"]) }
        }
    }
    repositories {
        maven {
            name = "local"
            url = uri("${projectDir}/../../../local-maven")
        }
    }
}
