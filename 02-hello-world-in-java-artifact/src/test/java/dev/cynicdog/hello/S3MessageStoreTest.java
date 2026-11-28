package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Starts a real S3-compatible object store in Docker (Testcontainers), uploads the
 * message, then checks the store reads it back. Skipped where Docker is absent.
 */
@Testcontainers(disabledWithoutDocker = true)
class S3MessageStoreTest {

    @Container
    static GenericContainer<?> objectStore = new GenericContainer<>("rustfs/rustfs:1.0.7")
            .withEnv("RUSTFS_ACCESS_KEY", "rustfsadmin")
            .withEnv("RUSTFS_SECRET_KEY", "rustfsadmin")
            .withExposedPorts(9000);

    @Test
    void messageIsAnObjectInABucket() {
        Map<String, String> env = Map.of(
                "HELLO_STORE", "s3",
                "S3_ENDPOINT", "http://" + objectStore.getHost() + ":" + objectStore.getMappedPort(9000));
        Config config = Config.load("application.yaml", env);

        // Seed the store: create the bucket and upload message.txt, exactly like compose.yaml does.
        try (S3Client s3 = MessageStores.s3Client(config)) {
            s3.createBucket(b -> b.bucket("hello"));
            s3.putObject(b -> b.bucket("hello").key("message.txt"), RequestBody.fromString("Hello, World!\n"));
        }

        MessageStore store = MessageStores.create(config);

        assertTrue(store.location().startsWith("object s3://hello/message.txt"));
        assertEquals("Hello, World!", store.read());
    }
}
