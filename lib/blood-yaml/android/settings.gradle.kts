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
rootProject.name = "blood-yaml-lib"
include(":yamllib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
