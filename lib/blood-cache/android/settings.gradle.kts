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
rootProject.name = "blood-cache-lib"
include(":cachelib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
