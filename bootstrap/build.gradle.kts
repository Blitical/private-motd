plugins {
    id("privatemotd.legacy-java")
}

dependencies {
    implementation(projects.core)
    compileOnly(libs.spigot.api.legacy) {
        isTransitive = false
    }
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("plugin.yml") {
        expand("version" to pluginVersion)
    }
}
