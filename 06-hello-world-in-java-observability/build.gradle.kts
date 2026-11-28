plugins {
    java
    application
    // Builds one self-contained app.jar and MERGES META-INF/services files from all dependencies.
    // The OpenTelemetry exporter finds its HTTP sender through such a file, so a naive
    // "unzip everything into one jar" would silently break tracing.
    id("com.gradleup.shadow") version "8.3.9"
}

group = "dev.cynicdog"
version = "0.0.1"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
}

repositories { mavenCentral() }

dependencies {
    implementation("org.yaml:snakeyaml:2.7")                                   // application.yaml

    // Pillar 2, metrics: the official Prometheus client. We register a counter and a
    // histogram and render them as the Prometheus text format on GET /metrics.
    implementation("io.prometheus:prometheus-metrics-core:1.10.0")
    implementation("io.prometheus:prometheus-metrics-exposition-textformats:1.10.0")
    implementation("io.prometheus:prometheus-metrics-instrumentation-jvm:1.10.0")  // free JVM metrics

    // Pillar 3, traces: the vendor-neutral OpenTelemetry SDK, exporting spans over OTLP/HTTP.
    implementation(platform("io.opentelemetry:opentelemetry-bom:1.68.0"))
    implementation("io.opentelemetry:opentelemetry-sdk")
    implementation("io.opentelemetry:opentelemetry-exporter-otlp")

    // Pillar 1, logs: no library. JsonLog.java is 60 lines of hand-written JSON.

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "dev.cynicdog.hello.Hello"
}

tasks.shadowJar {
    archiveFileName = "app.jar"
    archiveClassifier = ""
    mergeServiceFiles()
}

tasks.test {
    useJUnitPlatform()
    environment("HELLO_MESSAGE", "Hello, World!")
}
