package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

/** Starts a real S3-compatible store in Docker (Testcontainers), uploads the message, reads it back. Skipped without Docker. */
@Testcontainers(disabledWithoutDocker = true)
class S3MessageStoreTest {

    @Container
    static GenericContainer<?> objectStore = new GenericContainer<>("rustfs/rustfs:1.0.7")
            .withEnv("RUSTFS_ACCESS_KEY", "rustfsadmin")
            .withEnv("RUSTFS_SECRET_KEY", "rustfsadmin")
            .withExposedPorts(9000);

    @Test
    void messageIsAnObjectInABucket() {
        Config config = new Config("application.yaml", Map.of("HELLO_STORE", "s3",
                "S3_ENDPOINT", "http://" + objectStore.getHost() + ":" + objectStore.getMappedPort(9000)));

        try (S3Client s3 = MessageStore.s3Client(config)) {       // seed it, like compose.yaml's init job does
            s3.createBucket(b -> b.bucket("hello"));
            s3.putObject(b -> b.bucket("hello").key("message.txt"), RequestBody.fromString("Hello, World!\n"));
        }

        assertEquals("Hello, World!", MessageStore.create(config).read());
    }
}
