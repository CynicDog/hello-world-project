package dev.cynicdog.hello.s3;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "hello.s3")
public record S3Properties(URI endpoint, String region, String accessKey, String secretKey,
                           String bucket, String key) {
}
