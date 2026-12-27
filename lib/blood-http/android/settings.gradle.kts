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
rootProject.name = "blood-http-lib"
include(":httplib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")