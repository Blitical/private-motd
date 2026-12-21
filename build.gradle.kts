import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("privatemotd.legacy-java")
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
}

dependencies {
    implementation(projects.bootstrap)
}

val minecraftVersions = providers.gradleProperty("minecraft.versions").get().split(',').map(String::trim)

fun javaRuntimeFor(minecraftVersion: String): Int {
    val parts = minecraftVersion.split('.').map(String::toInt)
    val major = parts[0]
    val minor = parts.getOrElse(1) { 0 }
    val patch = parts.getOrElse(2) { 0 }
    return when {
        major >= 26 -> 25
        minor > 20 || (minor == 20 && patch >= 5) -> 21
        minor >= 18 -> 17
        minor == 17 -> 16
        else -> 8
    }
}

tasks {
    jar {
        archiveClassifier = "plain"
    }

    shadowJar {
        archiveClassifier = ""
        mergeServiceFiles()
        relocate("net.kyori", "dev.blitical.privateMOTD.libs.kyori")
        relocate("org.mariadb", "dev.blitical.privateMOTD.libs.mariadb")
        exclude("META-INF/maven/**", "META-INF/native-image/**", "META-INF/versions/**", "module-info.class")
    }

    assemble {
        dependsOn(shadowJar)
    }

    withType<RunServer>().configureEach {
        jvmArgs("-Xms2G", "-Xmx2G", "-Dcom.mojang.eula.agree=true")
        systemProperty("disable.watchdog", true)
        systemProperty("IReallyKnowWhatIAmDoingISwear", true)
    }

    runServer {
        val latest = minecraftVersions.last()
        minecraftVersion(latest)
        runDirectory = layout.projectDirectory.dir("run/$latest")
        javaLauncher = project.javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(javaRuntimeFor(latest))
        }
    }

    minecraftVersions.forEach { minecraftVersion ->
        register<RunServer>("runServer-$minecraftVersion") {
            group = "run paper"
            description = "Runs a Paper $minecraftVersion test server with this plugin."
            minecraftVersion(minecraftVersion)
            pluginJars(shadowJar.flatMap { it.archiveFile })
            runDirectory = layout.projectDirectory.dir("run/$minecraftVersion")
            javaLauncher = project.javaToolchains.launcherFor {
                languageVersion = JavaLanguageVersion.of(javaRuntimeFor(minecraftVersion))
            }
        }
    }
}
