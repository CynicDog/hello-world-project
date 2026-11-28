plugins {
    java
    application
}

group = "dev.cynicdog"
version = "0.0.1"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
}

repositories { mavenCentral() }

dependencies {
    // The only library: a YAML parser, so we can read application.yaml.
    implementation("org.yaml:snakeyaml:2.7")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "dev.cynicdog.hello.Hello"
}

// One self-contained jar: our classes plus every dependency, runnable with `java -jar`.
tasks.jar {
    manifest { attributes("Main-Class" to application.mainClass) }
    archiveFileName = "app.jar"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map { zipTree(it) })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}

tasks.test {
    useJUnitPlatform()
    // The test asserts that the message really arrives through the OS environment,
    // so we inject it here exactly like a shell, Docker or Kubernetes would.
    environment("HELLO_MESSAGE", "Hello, World!")
}
