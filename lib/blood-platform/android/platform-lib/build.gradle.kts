plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "ph.quisto.bloodlib.platform"
    compileSdk = 35

    defaultConfig {
        minSdk = 28 // Blood's android-arm64 floor is API 28
    }

    // Kotlin only: no native libraries.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Capability detection and native loading live in blood-core; thread
    // entry/exit lives in blood-runtime. This module is policy on top.
    implementation(project(":corelib"))
    implementation(project(":runtime-lib"))
}

publishing {
    publications {
        create<MavenPublication>("platform-lib") {
            groupId = "ph.quisto.bloodlib"
            artifactId = "platform"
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
