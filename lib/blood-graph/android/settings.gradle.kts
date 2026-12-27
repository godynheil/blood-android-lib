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
rootProject.name = "blood-graph-lib"
include(":graphlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
