pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        // The SDK artifacts are published to the local Maven repository
        // with `gradle :bloodlib:publishToMavenLocal`. In a published
        // form this is a remote Maven repository and the app code does
        // not change.
        mavenLocal()
        google()
        mavenCentral()
    }
}
rootProject.name = "blood-hello-consumer"
include(":app")
