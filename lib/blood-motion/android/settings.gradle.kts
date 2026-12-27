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
rootProject.name = "blood-motion-lib"
include(":motionlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
