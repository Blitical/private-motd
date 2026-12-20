plugins {
    id("privatemotd.modern-java")
}

dependencies {
    api(projects.adapterBukkit)
    compileOnly(libs.paper.api.modern)
}
