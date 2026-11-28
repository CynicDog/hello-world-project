package dev.cynicdog.hello.greeter;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "greeter")
public record GreeterProperties(String message) {
}
