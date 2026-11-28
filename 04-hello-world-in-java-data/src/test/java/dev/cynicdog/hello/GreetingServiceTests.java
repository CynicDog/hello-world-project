package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** Plain unit tests: no Spring context, no database, no Docker. */
class GreetingServiceTests {

    @Test
    void normalizeStripsWhitespace() {
        assertThat(GreetingService.normalize("  Hello, World!\n")).isEqualTo("Hello, World!");
    }

    @Test
    void normalizeRefusesBlank() {
        assertThatThrownBy(() -> GreetingService.normalize("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void seedMigrationInsertsHelloWorld() throws IOException {
        String sql = new ClassPathResource("db/migration/V2__seed_hello_world.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(sql).contains("INSERT INTO greeting").contains("'Hello, World!'");
    }
}
