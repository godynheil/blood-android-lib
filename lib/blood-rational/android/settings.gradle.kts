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
rootProject.name = "blood-rational-lib"
include(":rationallib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
