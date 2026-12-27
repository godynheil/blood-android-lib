plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "ph.quisto.bloodlib.all"
    compileSdk = 35

    defaultConfig {
        minSdk = 28 // Blood's android-arm64 floor is API 28
    }

    // build-all-aar.sh stages libhello_jni.so, libparser_jni.so, and
    // libshared_core.so into src/main/jniLibs/arm64-v8a/. Gradle packs
    // them into the AAR as jni/arm64-v8a/, so the consumer never sees the
    // .so files in its own source tree.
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
}

publishing {
    publications {
        create<MavenPublication>("alllib") {
            groupId = "ph.quisto.bloodlib"
            artifactId = "all"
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
