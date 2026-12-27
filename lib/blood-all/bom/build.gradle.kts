plugins {
    `java-platform`
    `maven-publish`
}

javaPlatform {
    allowDependencies()
}

publishing {
    publications {
        create<MavenPublication>("bom") {
            groupId = "ph.quisto.bloodlib"
            artifactId = "bom"
            version = "0.1.0"

            from(components["javaPlatform"])
        }
    }
}

dependencies {
    constraints {
        // Three artifacts only, not the whole SDK family: hello, parser,
        // and checksum, all at 0.1.0. Consumers add the artifacts without
        // a version and let the BOM pin them. The other 37 libs are not
        // managed here and need an explicit version.
        api("ph.quisto.bloodlib:hello:0.1.0")
        api("ph.quisto.bloodlib:parser:0.1.0")
        api("ph.quisto.bloodlib:checksum:0.1.0")
    }
}
