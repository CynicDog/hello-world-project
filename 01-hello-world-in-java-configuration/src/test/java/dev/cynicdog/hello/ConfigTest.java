package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfigTest {

    /**
     * build.gradle.kts sets the OS variable HELLO_MESSAGE for the test JVM,
     * so this proves the whole chain: environment -> application.yaml -> Config.
     */
    @Test
    void messageComesFromTheEnvironment() {
        assertEquals("Hello, World!", System.getenv("HELLO_MESSAGE"));

        Config config = Config.load("application.yaml", System.getenv());

        assertEquals("Hello, World!", config.get("hello.message"));
    }

    @Test
    void fallsBackToTheDefaultWhenTheVariableIsMissing() {
        Config config = Config.load("application.yaml", Map.of());   // an empty environment

        assertTrue(config.get("hello.message").startsWith("Hello, nobody!"));
        assertEquals(8080, config.getInt("server.port"));
    }

    @Test
    void resolvesPlaceholders() {
        assertEquals("x", Config.resolve("${A:x}", Map.of()));
        assertEquals("set", Config.resolve("${A:x}", Map.of("A", "set")));
        assertEquals("a-b", Config.resolve("${A}-${B:b}", Map.of("A", "a")));
        assertEquals("plain", Config.resolve("plain", Map.of()));
        assertThrows(IllegalStateException.class, () -> Config.resolve("${MISSING}", Map.of()));
    }
}
