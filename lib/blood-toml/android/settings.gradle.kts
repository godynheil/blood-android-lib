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
rootProject.name = "blood-toml-lib"
include(":tomllib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")

