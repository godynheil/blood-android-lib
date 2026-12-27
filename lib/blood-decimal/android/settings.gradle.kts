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
rootProject.name = "blood-decimal-lib"
include(":decimallib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
