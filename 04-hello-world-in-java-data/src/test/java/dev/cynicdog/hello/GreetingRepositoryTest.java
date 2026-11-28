package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Starts a real PostgreSQL 18 in Docker (Testcontainers), runs the migrations against it and
 * exercises the repository and the HTTP server. Skipped where Docker is absent.
 */
@Testcontainers(disabledWithoutDocker = true)
class GreetingRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:18");

    static Database database;

    @BeforeAll
    static void migrate() {
        database = new Database(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        assertEquals(2, database.migrate(), "V1 (table) and V2 (seed) should both run on a fresh database");
        assertEquals(0, database.migrate(), "running again applies nothing: migrations are recorded");
    }

    @Test
    void seedRowIsThereAndNewRowsBecomeLatest() {
        GreetingRepository greetings = new GreetingRepository(database);

        assertEquals("Hello, World!", greetings.latest());

        greetings.add("Hello, Boss!\n");
        assertEquals("Hello, Boss!", greetings.latest());
        assertEquals(List.of("Hello, World!", "Hello, Boss!"), greetings.all());

        assertThrows(IllegalArgumentException.class, () -> greetings.add("  "));
    }

    @Test
    void httpRoundTrip() throws Exception {
        HelloServer server = HelloServer.start(0, new GreetingRepository(database));
        try (HttpClient client = HttpClient.newHttpClient()) {
            URI base = URI.create("http://localhost:" + server.port());

            HttpResponse<String> health = client.send(HttpRequest.newBuilder(base.resolve("/health")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, health.statusCode());

            HttpResponse<String> posted = client.send(HttpRequest.newBuilder(base.resolve("/"))
                    .POST(HttpRequest.BodyPublishers.ofString("Hello, HTTP!")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(201, posted.statusCode());

            HttpResponse<String> blank = client.send(HttpRequest.newBuilder(base.resolve("/"))
                    .POST(HttpRequest.BodyPublishers.ofString("   ")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(400, blank.statusCode());

            HttpResponse<String> latest = client.send(HttpRequest.newBuilder(base.resolve("/")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals("Hello, HTTP!\n", latest.body());
        } finally {
            server.stop();
        }
    }
}
