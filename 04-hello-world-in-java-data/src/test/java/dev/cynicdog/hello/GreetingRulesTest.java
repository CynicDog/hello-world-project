package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import org.junit.jupiter.api.Test;

/** Checks that need no database: input rules and the seed migration. */
class GreetingRulesTest {

    @Test
    void addRefusesBlankAndOverLongTextBeforeTouchingTheDatabase() {
        GreetingRepository unreachable = new GreetingRepository("jdbc:postgresql://localhost:1/none", "x", "x");
        assertThrows(IllegalArgumentException.class, () -> unreachable.add("   "));
        assertThrows(IllegalArgumentException.class, () -> unreachable.add(null));
        assertThrows(IllegalArgumentException.class, () -> unreachable.add("x".repeat(256)));
    }

    @Test
    void seedMigrationInsertsHelloWorld() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db/migration/V2__seed_hello_world.sql")) {
            assertTrue(new String(in.readAllBytes()).contains("'Hello, World!'"));
        }
    }
}
