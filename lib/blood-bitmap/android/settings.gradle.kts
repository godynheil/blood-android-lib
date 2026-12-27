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
rootProject.name = "blood-bitmap-lib"
include(":bitmaplib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
