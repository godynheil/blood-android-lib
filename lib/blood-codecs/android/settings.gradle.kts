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
rootProject.name = "blood-codecs-lib"
include(":codecsLib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
