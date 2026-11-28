package dev.cynicdog.hello;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hello.greeter")
public record GreeterProperties(String url) {
}
