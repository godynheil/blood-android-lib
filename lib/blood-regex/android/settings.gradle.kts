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
rootProject.name = "blood-regex-lib"
include(":regexlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
