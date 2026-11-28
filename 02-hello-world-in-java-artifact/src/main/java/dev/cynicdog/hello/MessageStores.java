package dev.cynicdog.hello;

import java.net.URI;
import java.nio.file.Path;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** Builds the MessageStore named by {@code hello.store} from the configuration. */
public final class MessageStores {

    private MessageStores() {
    }

    public static MessageStore create(Config config) {
        String kind = config.get("hello.store");
        return switch (kind) {
            case "h2" -> new JdbcMessageStore(config.get("hello.h2.url"));
            case "file" -> new FileMessageStore(Path.of(config.get("hello.file.path")));
            case "s3" -> new S3MessageStore(s3Client(config), config.get("hello.s3.bucket"), config.get("hello.s3.key"));
            default -> throw new IllegalArgumentException("Unknown store '" + kind + "': use h2, file or s3");
        };
    }

    /**
     * One S3 client, pointed at whatever endpoint the configuration names. The same code
     * talks to RustFS or MinIO on your laptop and to AWS S3 in production; only the
     * endpoint and the credentials change.
     */
    static S3Client s3Client(Config config) {
        return S3Client.builder()
                .endpointOverride(URI.create(config.get("hello.s3.endpoint")))
                .region(Region.of(config.get("hello.s3.region")))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.get("hello.s3.access-key"), config.get("hello.s3.secret-key"))))
                // http://host:9000/bucket/key instead of http://bucket.host:9000/key,
                // which local object stores expect.
                .forcePathStyle(true)
                .build();
    }
}
