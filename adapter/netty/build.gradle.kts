plugins {
    id("privatemotd.legacy-java")
}

dependencies {
    api(projects.core)
    // Provided by every server; compiled against the oldest versions so the bytecode runs on all of them.
    compileOnly(libs.netty.legacy)
    compileOnly(libs.gson.legacy)
}
