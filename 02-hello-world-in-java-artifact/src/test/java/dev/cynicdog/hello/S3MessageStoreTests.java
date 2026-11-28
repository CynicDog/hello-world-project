package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Starts a real S3-compatible object store in Docker (Testcontainers), uploads the
 * message, then checks the application reads it back. Skipped where Docker is absent.
 */
@SpringBootTest
@ActiveProfiles("s3")
@Testcontainers(disabledWithoutDocker = true)
class S3MessageStoreTests {

    @Container
    static GenericContainer<?> objectStore = new GenericContainer<>("rustfs/rustfs:1.0.7")
            .withEnv("RUSTFS_ACCESS_KEY", "rustfsadmin")
            .withEnv("RUSTFS_SECRET_KEY", "rustfsadmin")
            .withExposedPorts(9000);

    static String endpoint() {
        return "http://" + objectStore.getHost() + ":" + objectStore.getMappedPort(9000);
    }

    @DynamicPropertySource
    static void s3Location(DynamicPropertyRegistry registry) {
        registry.add("hello.s3.endpoint", S3MessageStoreTests::endpoint);
    }

    /** Seed the store: create the bucket and upload message.txt, exactly like compose.yaml does. */
    @BeforeAll
    static void uploadMessage() {
        try (S3Client s3 = S3Client.builder()
                .endpointOverride(java.net.URI.create(endpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("rustfsadmin", "rustfsadmin")))
                .forcePathStyle(true)
                .build()) {
            s3.createBucket(b -> b.bucket("hello"));
            s3.putObject(b -> b.bucket("hello").key("message.txt"), RequestBody.fromString("Hello, World!\n"));
        }
    }

    @Autowired
    MessageStore store;

    @Test
    void messageIsAnObjectInABucket() {
        assertThat(store.location()).startsWith("object s3://hello/message.txt");
        assertThat(store.read()).isEqualTo("Hello, World!");
    }
}
