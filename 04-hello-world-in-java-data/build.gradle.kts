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
    implementation("org.springframework.boot:spring-boot-starter-actuator")

    // JPA/Hibernate maps the Greeting class to the greeting table ...
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    // ... but Flyway owns the schema: it runs the SQL in src/main/resources/db/migration.
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    // Boot 4 splits web testing out: this brings TestRestTemplate for the HTTP round-trip test.
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    // Testcontainers starts a real PostgreSQL in Docker for the integration test.
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.bootJar { archiveFileName = "app.jar" }

tasks.test { useJUnitPlatform() }
