import com.diffplug.spotless.LineEnding

plugins {
    `java-library`
    id("com.diffplug.spotless")
}

val catalog = versionCatalogs.named("libs")

java {
    toolchain.languageVersion = JavaLanguageVersion.of(providers.gradleProperty("java.toolchain").get().toInt())
    // Tiers deliberately mix bytecode levels inside one jar; runtime detection keeps them apart.
    disableAutoTargetJvm()
}

spotless {
    // The repository stores LF; matching it keeps Windows checkouts from rewriting every file to CRLF.
    lineEndings = LineEnding.UNIX
    java {
        licenseHeader(
            """
            /*
             * Copyright (c) ${'$'}YEAR Blitical
             * Licensed under the MIT License
             *
             * This file is part of PrivateMOTD:
             * https://github.com/Blitical/private-motd
             *
             * License details can be found at:
             * https://github.com/Blitical/private-motd/blob/HEAD/LICENSE
             */
            """.trimIndent() + "\n\n"
        )
    }
}

dependencies {
    compileOnly(catalog.findLibrary("jetbrains-annotations").get())
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = Charsets.UTF_8.name()
        // JDK 21+ warns that release 8 is obsolete; that is the point of this tier.
        options.compilerArgs.add("-Xlint:-options")
    }

    // Keeps `clean runServer` / `clean build` correct under parallel execution.
    matching { it.name != "clean" }.configureEach {
        mustRunAfter(named("clean"))
    }
}
