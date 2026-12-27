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
rootProject.name = "blood-binfmt-lib"
include(":binfmtlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
