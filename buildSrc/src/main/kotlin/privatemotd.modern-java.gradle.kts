plugins {
    id("privatemotd.java-conventions")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = providers.gradleProperty("java.release.modern").get().toInt()
}
