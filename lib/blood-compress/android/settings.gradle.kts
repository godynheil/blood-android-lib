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
rootProject.name = "blood-compress-lib"
include(":compresslib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
