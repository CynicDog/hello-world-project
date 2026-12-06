package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs the migrations and the HTTP round trip against a real PostgreSQL 18 in Docker (Testcontainers). Skipped without Docker. */
@Testcontainers(disabledWithoutDocker = true)
class GreetingRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:18");

    @Test
    void migratesOnceThenReadsAndWritesOverHttp() throws Exception {
        GreetingRepository greetings = new GreetingRepository(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        assertEquals(2, greetings.migrate(), "V1 (table) and V2 (seed) run on a fresh database");
        assertEquals(0, greetings.migrate(), "running again applies nothing: migrations are recorded");
        assertEquals("Hello, World!", greetings.latest());

        HttpServer server = Hello.serve(0, greetings);
        try (HttpClient client = HttpClient.newHttpClient()) {
            URI base = URI.create("http://localhost:" + server.getAddress().getPort());
            assertEquals(200, client.send(HttpRequest.newBuilder(base.resolve("/health")).build(), BodyHandlers.ofString()).statusCode());
            assertEquals(201, post(client, base, "Hello, Boss!\n").statusCode());
            assertEquals(400, post(client, base, "   ").statusCode());
            assertEquals("Hello, Boss!\n", client.send(HttpRequest.newBuilder(base).build(), BodyHandlers.ofString()).body());
            assertEquals(List.of("Hello, World!", "Hello, Boss!"), greetings.all());
        } finally {
            server.stop(0);
        }
    }

    private static HttpResponse<String> post(HttpClient client, URI base, String body) throws Exception {
        return client.send(HttpRequest.newBuilder(base).POST(BodyPublishers.ofString(body)).build(), BodyHandlers.ofString());
    }
}
