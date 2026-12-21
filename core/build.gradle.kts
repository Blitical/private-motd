plugins {
    id("privatemotd.legacy-java")
}

dependencies {
    // Shaded and relocated into the plugin jar; text leaves the core as plain strings, so it never meets the
    // server's own Adventure classes.
    api(platform(libs.adventure.bom))
    api(libs.adventure.api) {
        exclude(group = "org.jetbrains")
    }
    api(libs.adventure.minimessage) {
        exclude(group = "org.jetbrains")
    }
    api(libs.adventure.serializer.legacy) {
        exclude(group = "org.jetbrains")
    }

    // Shaded and relocated too; proxies and old servers bundle no driver for MariaDB.
    implementation(libs.mariadb.client)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.snakeyaml)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
