package dev.cynicdog.hello;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Type-safe view of the {@code hello.*} block in application.yaml.
 * Spring Boot fills it from (in order of priority) OS environment variables,
 * JVM system properties, command-line arguments and finally application.yaml.
 */
@ConfigurationProperties(prefix = "hello")
public record HelloProperties(String message) {
}
