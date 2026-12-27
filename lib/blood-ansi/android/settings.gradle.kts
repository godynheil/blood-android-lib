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
rootProject.name = "blood-ansi-lib"
include(":ansilib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
