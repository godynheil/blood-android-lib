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
rootProject.name = "blood-lua-lib"
include(":lualib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
