// Settings shared by BOTH applications (producer/ and consumer/). Each module's own
// build.gradle.kts only names its main class. They never import each other: the only
// thing they share is the name of a Kafka topic.
subprojects {
    group = "dev.cynicdog"
    version = "0.0.1"

    repositories { mavenCentral() }

    plugins.withType<JavaPlugin> {
        extensions.configure<JavaPluginExtension> {
            toolchain { languageVersion = JavaLanguageVersion.of(21) }
        }

        dependencies {
            "implementation"("org.yaml:snakeyaml:2.7")                     // application.yaml
            "implementation"("org.apache.kafka:kafka-clients:4.4.0")       // THE Kafka library, used directly
            "runtimeOnly"("org.slf4j:slf4j-simple:2.0.20")                 // kafka-clients logs through SLF4J

            "testImplementation"(platform("org.junit:junit-bom:6.1.3"))
            "testImplementation"("org.junit.jupiter:junit-jupiter")
            "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
            // A real broker in Docker for the integration tests (skipped where Docker is absent).
            "testImplementation"(platform("org.testcontainers:testcontainers-bom:2.0.5"))
            "testImplementation"("org.testcontainers:testcontainers-junit-jupiter")
            "testImplementation"("org.testcontainers:testcontainers-kafka")
        }

        tasks.named<Test>("test") { useJUnitPlatform() }
    }

    plugins.withType<ApplicationPlugin> {
        val mainClass = extensions.getByType<JavaApplication>().mainClass
        // One self-contained jar per module: our classes plus every dependency, runnable with `java -jar`.
        tasks.named<Jar>("jar") {
            manifest { attributes("Main-Class" to mainClass) }
            archiveFileName = "app.jar"
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            from(configurations.getByName("runtimeClasspath").map { zipTree(it) })
            exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
        }
    }
}
