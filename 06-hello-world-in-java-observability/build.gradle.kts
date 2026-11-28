plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "dev.cynicdog"
version = "0.0.1"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
}

repositories { mavenCentral() }

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")

    // Pillar 2, metrics: Actuator exposes /actuator/prometheus, Micrometer collects the numbers.
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-micrometer-metrics")
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    // Pillar 3, traces: Micrometer Observation -> OpenTelemetry spans -> OTLP export.
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")

    // Pillar 1, logs: structured JSON logging is built into Spring Boot (see application.yaml).

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.bootJar { archiveFileName = "app.jar" }

tasks.test {
    useJUnitPlatform()
    environment("HELLO_MESSAGE", "Hello, World!")
}
