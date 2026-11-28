// Everything the two services have in common is configured once, here.
subprojects {
    apply(plugin = "java")
    apply(plugin = "application")

    group = "dev.cynicdog"
    version = "0.0.1"

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion = JavaLanguageVersion.of(21) }
    }

    repositories { mavenCentral() }

    dependencies {
        "implementation"("org.yaml:snakeyaml:2.7")                      // application.yaml
        "testImplementation"(platform("org.junit:junit-bom:6.1.3"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    // One self-contained jar per service: its classes plus the YAML parser, runnable with `java -jar`.
    tasks.withType<Jar> {
        archiveFileName = "app.jar"
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        from(configurations.getByName("runtimeClasspath").map { zipTree(it) })
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }

    tasks.withType<Test> { useJUnitPlatform() }
}

// Each service names its own entry point.
project(":greeter") {
    extensions.configure<JavaApplication> { mainClass = "dev.cynicdog.hello.greeter.Greeter" }
    tasks.withType<Jar> { manifest { attributes("Main-Class" to "dev.cynicdog.hello.greeter.Greeter") } }
    // The greeter test asserts the message arrives through the OS environment, like project 01.
    tasks.withType<Test> { environment("GREETER_MESSAGE", "Hello, World!") }
}

project(":hello") {
    extensions.configure<JavaApplication> { mainClass = "dev.cynicdog.hello.Hello" }
    tasks.withType<Jar> { manifest { attributes("Main-Class" to "dev.cynicdog.hello.Hello") } }
}
