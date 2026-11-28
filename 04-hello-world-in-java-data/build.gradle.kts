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
    implementation("org.yaml:snakeyaml:2.7")                        // application.yaml

    // The database driver. The code itself uses plain JDBC (java.sql) from the JDK.
    runtimeOnly("org.postgresql:postgresql:42.7.14")

    // Flyway as a plain library: versioned SQL files, applied once, recorded in the database.
    implementation("org.flywaydb:flyway-core:12.11.0")
    runtimeOnly("org.flywaydb:flyway-database-postgresql:12.11.0")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.20")                    // Flyway logs through SLF4J

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(platform("org.testcontainers:testcontainers-bom:2.0.5"))
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
}

application {
    mainClass = "dev.cynicdog.hello.Hello"
}

// Flyway discovers its PostgreSQL support through META-INF/services files (Java's
// ServiceLoader), and flyway-core and flyway-database-postgresql ship a file with the SAME
// name. Unzipping every dependency into one jar would keep only one of them, so this task
// concatenates them first. (Plugins such as Shadow do the same thing; here it is 15 lines.)
val mergeServiceFiles by tasks.registering {
    val runtime = configurations.runtimeClasspath
    val outDir = layout.buildDirectory.dir("merged-services")
    inputs.files(runtime)
    outputs.dir(outDir)
    doLast {
        val merged = linkedMapOf<String, LinkedHashSet<String>>()
        runtime.get().files.forEach { jar ->
            zipTree(jar).matching { include("META-INF/services/*") }.visit {
                if (!isDirectory) {
                    merged.getOrPut(relativePath.pathString) { linkedSetOf() }
                        .addAll(file.readLines().filter { it.isNotBlank() })
                }
            }
        }
        val dir = outDir.get().asFile
        dir.deleteRecursively()
        merged.forEach { (path, lines) ->
            File(dir, path).apply { parentFile.mkdirs(); writeText(lines.joinToString("\n", postfix = "\n")) }
        }
    }
}

// One self-contained jar: our classes plus every dependency, runnable with `java -jar`.
tasks.jar {
    dependsOn(mergeServiceFiles)
    manifest { attributes("Main-Class" to application.mainClass) }
    archiveFileName = "app.jar"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(configurations.runtimeClasspath.get().map { zipTree(it) }) { exclude("META-INF/services/**") }
    from(mergeServiceFiles)
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
}

tasks.test { useJUnitPlatform() }
