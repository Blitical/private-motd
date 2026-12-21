plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "PrivateMOTD"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    }
}

include("core", "bootstrap")

listOf("netty", "bukkit", "paper", "velocity").forEach { adapter ->
    include("adapter-$adapter")
    project(":adapter-$adapter").projectDir = file("adapter/$adapter")
}
