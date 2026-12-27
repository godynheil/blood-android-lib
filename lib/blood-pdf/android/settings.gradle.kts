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
rootProject.name = "blood-pdf-lib"
include(":pdflib")
include(":corelib")
project(":corelib").projectDir = file("../../blood-core/android/corelib")
