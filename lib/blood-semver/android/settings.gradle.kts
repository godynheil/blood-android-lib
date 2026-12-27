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
rootProject.name = "blood-semver-lib"
include(":semverlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
