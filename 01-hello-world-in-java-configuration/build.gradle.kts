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
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// The jar gets a stable name so the Dockerfile and the docs can refer to it.
tasks.bootJar { archiveFileName = "app.jar" }

tasks.test {
    useJUnitPlatform()
    // The test asserts that the message really arrives through the OS environment,
    // so we inject it here exactly like a shell, Docker or Kubernetes would.
    environment("HELLO_MESSAGE", "Hello, World!")
}
