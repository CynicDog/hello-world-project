package dev.cynicdog.hello;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hello")
public record HelloProperties(String message, String topic, Duration interval) {
}
