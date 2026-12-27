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
rootProject.name = "blood-platform-lib"
include(":platform-lib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
include(":runtime-lib")
project(":runtime-lib").projectDir = file("../../blood-runtime/android/runtime-lib")
