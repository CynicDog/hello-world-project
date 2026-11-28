package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Rules and migration files, checked without any database. */
class GreetingsTest {

    @Test
    void normalizeTrimsAndRefusesBlank() {
        assertEquals("Hello, World!", Greetings.normalize("  Hello, World!\n"));
        assertThrows(IllegalArgumentException.class, () -> Greetings.normalize("   "));
        assertThrows(IllegalArgumentException.class, () -> Greetings.normalize(null));
        assertThrows(IllegalArgumentException.class, () -> Greetings.normalize("x".repeat(256)));
    }

    @Test
    void seedMigrationInsertsHelloWorld() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db/migration/V2__seed_hello_world.sql")) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(sql.contains("INSERT INTO greeting"));
            assertTrue(sql.contains("'Hello, World!'"));
        }
    }
}
