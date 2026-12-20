plugins {
    id("privatemotd.legacy-java")
}

dependencies {
    api(projects.adapterNetty)
    // The oldest API we compile against defines the binary floor; newer servers stay compatible.
    compileOnly(libs.spigot.api.legacy) {
        isTransitive = false
    }
}
