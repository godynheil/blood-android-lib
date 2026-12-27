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
rootProject.name = "blood-json-lib"
include(":jsonlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
