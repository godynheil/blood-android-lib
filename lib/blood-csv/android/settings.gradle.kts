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
rootProject.name = "blood-csv-lib"
include(":csvlib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
