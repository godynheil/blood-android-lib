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
rootProject.name = "blood-sketch-lib"
include(":sketchlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
