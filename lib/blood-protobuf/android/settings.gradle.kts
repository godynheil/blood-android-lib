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
rootProject.name = "blood-protobuf-lib"
include(":protolib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
