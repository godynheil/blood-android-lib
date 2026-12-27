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
rootProject.name = "blood-runtime-lib"
include(":runtime-lib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
