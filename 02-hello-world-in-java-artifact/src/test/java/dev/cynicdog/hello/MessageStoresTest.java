package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** HELLO_STORE in the environment decides which implementation is built. */
class MessageStoresTest {

    @Test
    void environmentSelectsTheStore() {
        assertInstanceOf(JdbcMessageStore.class, MessageStores.create(Config.load("application.yaml", Map.of())));
        assertInstanceOf(FileMessageStore.class, MessageStores.create(Config.load("application.yaml", Map.of("HELLO_STORE", "file"))));
        assertInstanceOf(S3MessageStore.class, MessageStores.create(Config.load("application.yaml", Map.of("HELLO_STORE", "s3"))));
        assertThrows(IllegalArgumentException.class,
                () -> MessageStores.create(Config.load("application.yaml", Map.of("HELLO_STORE", "floppy"))));
    }
}
