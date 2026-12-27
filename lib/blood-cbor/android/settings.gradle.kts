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
rootProject.name = "blood-cbor-lib"
include(":cborlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
