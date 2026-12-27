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
rootProject.name = "blood-kv-lib"
include(":kvlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")