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
rootProject.name = "blood-image-lib"
include(":imagelib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
