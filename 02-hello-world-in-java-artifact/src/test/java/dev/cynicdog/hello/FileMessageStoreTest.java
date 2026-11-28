package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileMessageStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void messageIsAFile() throws Exception {
        Path file = tempDir.resolve("message.txt");
        Files.writeString(file, "Hello, World!\n");

        MessageStore store = new FileMessageStore(file);

        assertTrue(store.location().startsWith("file "));
        assertEquals("Hello, World!", store.read());

        Files.writeString(file, "Hello, Boss!\n");          // edit the file ...
        assertEquals("Hello, Boss!", store.read());          // ... and the next read sees it
    }
}
