pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    // mavenLocal() first: the constraints in build.gradle.kts reference
    // ph.quisto.bloodlib:hello, :parser, and :checksum, which are published
    // to ~/.m2 by the AAR builds. Publish those three first, then run
    // ./gradlew.bat publishToMavenLocal here.
    repositories {
        mavenLocal()
        mavenCentral()
    }
}
rootProject.name = "bom"
