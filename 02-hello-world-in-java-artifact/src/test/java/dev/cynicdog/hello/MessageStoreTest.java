package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MessageStoreTest {

    @Test
    void environmentSelectsTheStore() {
        assertInstanceOf(JdbcMessageStore.class, MessageStore.create(new Config("application.yaml", Map.of())));
        assertInstanceOf(FileMessageStore.class, MessageStore.create(new Config("application.yaml", Map.of("HELLO_STORE", "file"))));
        assertInstanceOf(S3MessageStore.class, MessageStore.create(new Config("application.yaml", Map.of("HELLO_STORE", "s3"))));
        assertThrows(IllegalArgumentException.class,
                () -> MessageStore.create(new Config("application.yaml", Map.of("HELLO_STORE", "floppy"))));
    }

    @Test
    void messageIsARowInTheDatabase() {
        assertEquals("Hello, World!", new JdbcMessageStore("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1").read());
    }

    @Test
    void messageIsAFile(@TempDir Path dir) throws Exception {
        Path file = Files.writeString(dir.resolve("message.txt"), "Hello, World!\n");
        MessageStore store = new FileMessageStore(file);
        assertEquals("Hello, World!", store.read());

        Files.writeString(file, "Hello, Boss!\n");        // edit the file ...
        assertEquals("Hello, Boss!", store.read());        // ... the next read sees it
    }
}
