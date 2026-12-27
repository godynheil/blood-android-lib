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
rootProject.name = "blood-archive-lib"
include(":archivelib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
