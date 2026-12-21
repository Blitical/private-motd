plugins {
    id("privatemotd.legacy-java")
}

dependencies {
    api(projects.core)
    // Provided by every server; compiled against the oldest versions so the bytecode runs on all of them.
    compileOnly(libs.netty.legacy)
    compileOnly(libs.gson.legacy)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.netty.testing)
    testImplementation(libs.snakeyaml)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
