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
rootProject.name = "blood-math-lib"
include(":mathlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
