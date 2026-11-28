package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JdbcMessageStoreTest {

    @Test
    void messageIsARowInTheDatabase() {
        MessageStore store = new JdbcMessageStore("jdbc:h2:mem:test;DB_CLOSE_DELAY=-1");

        assertTrue(store.location().contains("H2"));
        assertEquals("Hello, World!", store.read());
    }
}
