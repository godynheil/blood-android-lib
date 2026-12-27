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
rootProject.name = "blood-db-lib"
include(":dblib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")