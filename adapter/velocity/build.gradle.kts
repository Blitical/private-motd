plugins {
    id("privatemotd.modern-java")
    alias(libs.plugins.shadow)
    id("xyz.jpenilla.run-velocity")
}

dependencies {
    // Velocity provides Adventure, netty, Gson and SnakeYAML, so this jar needs no relocation.
    implementation(projects.adapterNetty) {
        exclude(group = "net.kyori")
    }
    compileOnly(libs.velocity.api)
}

tasks {
    processResources {
        val pluginVersion = project.version.toString()
        inputs.property("version", pluginVersion)
        filesMatching("velocity-plugin.json") {
            expand("version" to pluginVersion)
        }
    }

    jar {
        archiveClassifier = "plain"
    }

    shadowJar {
        archiveBaseName = "PrivateMOTD-Velocity"
        archiveClassifier = ""
        destinationDirectory = rootProject.layout.buildDirectory.dir("libs")
        exclude("META-INF/maven/**", "META-INF/versions/**", "module-info.class")
    }

    assemble {
        dependsOn(shadowJar)
    }

    runVelocity {
        velocityVersion(libs.versions.velocity.get())
        runDirectory = rootProject.layout.projectDirectory.dir("run/velocity")
        javaLauncher = project.javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}
