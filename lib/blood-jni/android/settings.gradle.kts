pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "blood-jni-lib"
include(":jnilib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
