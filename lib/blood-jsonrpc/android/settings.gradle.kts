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
rootProject.name = "blood-jsonrpc-lib"
include(":jsonrpclib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
