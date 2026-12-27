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
rootProject.name = "blood-msgpack-lib"
include(":msgpacklib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
