package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("file")
class FileMessageStoreTests {

    @TempDir
    static Path tempDir;

    /** Write the file before the application starts, then point hello.file.path at it. */
    @BeforeAll
    static void writeMessageFile() throws IOException {
        Files.writeString(tempDir.resolve("message.txt"), "Hello, World!\n");
    }

    @DynamicPropertySource
    static void fileLocation(DynamicPropertyRegistry registry) {
        registry.add("hello.file.path", () -> tempDir.resolve("message.txt").toString());
    }

    @Autowired
    MessageStore store;

    @Test
    void messageIsAFile() {
        assertThat(store.location()).startsWith("file ");
        assertThat(store.read()).isEqualTo("Hello, World!");
    }
}
