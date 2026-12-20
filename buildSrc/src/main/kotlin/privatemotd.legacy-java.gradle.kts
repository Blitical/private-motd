plugins {
    id("privatemotd.java-conventions")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = providers.gradleProperty("java.release.legacy").get().toInt()
}
