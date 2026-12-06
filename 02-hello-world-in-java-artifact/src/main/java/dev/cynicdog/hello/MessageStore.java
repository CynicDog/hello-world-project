package dev.cynicdog.hello;

import java.net.URI;
import java.nio.file.Path;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Where the message lives. One implementation is picked by HELLO_STORE (h2 | file | s3);
 * the rest of the program does not know, or care, which one it is talking to.
 */
public interface MessageStore {

    /** The current message, read fresh from the store. */
    String read();

    /** Where it was read from, for humans. */
    String location();

    static MessageStore create(Config config) {
        String kind = config.get("hello.store");
        return switch (kind) {
            case "h2" -> new JdbcMessageStore(config.get("hello.h2.url"));
            case "file" -> new FileMessageStore(Path.of(config.get("hello.file.path")));
            case "s3" -> new S3MessageStore(s3Client(config), config.get("hello.s3.bucket"), config.get("hello.s3.key"));
            default -> throw new IllegalArgumentException("Unknown store '" + kind + "': use h2, file or s3");
        };
    }

    /** The same client talks to RustFS or MinIO on a laptop and to AWS S3 in production. */
    static S3Client s3Client(Config config) {
        return S3Client.builder()
                .endpointOverride(URI.create(config.get("hello.s3.endpoint")))
                .region(Region.of(config.get("hello.s3.region")))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.get("hello.s3.access-key"), config.get("hello.s3.secret-key"))))
                .forcePathStyle(true)   // http://host:9000/bucket/key, as local object stores expect
                .build();
    }
}
