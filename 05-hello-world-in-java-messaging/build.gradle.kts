plugins {
    java
    id("org.springframework.boot") version "4.2.0" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
}

// Everything below is applied to BOTH subprojects (producer and consumer).
subprojects {
    apply(plugin = "java")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")

    group = "dev.cynicdog"
    version = "0.0.1"

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion = JavaLanguageVersion.of(21) }
    }

    repositories { mavenCentral() }

    dependencies {
        "implementation"("org.springframework.boot:spring-boot-starter-web")
        "implementation"("org.springframework.boot:spring-boot-starter-kafka")
        "testImplementation"("org.springframework.boot:spring-boot-starter-test")
        // @EmbeddedKafka: a real Kafka broker (KRaft) started inside the test JVM. No Docker needed.
        "testImplementation"("org.springframework.boot:spring-boot-starter-kafka-test")
        "testImplementation"("org.awaitility:awaitility")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
        archiveFileName = "app.jar"
    }

    tasks.named<Test>("test") { useJUnitPlatform() }
}
