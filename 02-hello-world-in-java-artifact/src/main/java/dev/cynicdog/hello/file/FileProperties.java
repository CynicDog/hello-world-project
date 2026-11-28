package dev.cynicdog.hello.file;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hello.file")
public record FileProperties(Path path) {
}
