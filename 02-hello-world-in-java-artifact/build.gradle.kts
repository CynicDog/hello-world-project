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
    implementation("org.yaml:snakeyaml:2.7")                       // application.yaml

    // Store 1: a relational database. H2 runs inside the JVM, nothing to install.
    // Only the driver is needed: the code uses plain JDBC from the JDK.
    runtimeOnly("com.h2database:h2:2.5.252")

    // Store 3: an S3-compatible object store (RustFS, MinIO, AWS S3 ... same API)
    implementation(platform("software.amazon.awssdk:bom:2.41.0"))
    implementation("software.amazon.awssdk:s3")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.20")                   // the SDK logs through SLF4J

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(platform("org.testcontainers:testcontainers-bom:2.0.5"))
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
}

application {
    mainClass = "dev.cynicdog.hello.Hello"
}

tasks.jar {
    manifest { attributes("Main-Class" to application.mainClass) }
    archiveFileName = "app.jar"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map { zipTree(it) })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}

tasks.test { useJUnitPlatform() }
