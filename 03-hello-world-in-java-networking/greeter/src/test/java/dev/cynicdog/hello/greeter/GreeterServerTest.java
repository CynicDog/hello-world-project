package dev.cynicdog.hello.greeter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class GreeterServerTest {

    /** build.gradle.kts sets GREETER_MESSAGE for the test JVM; the YAML default would also be "Hello, World!". */
    @Test
    void servesTheMessageFromTheEnvironment() throws Exception {
        assertEquals("Hello, World!", System.getenv("GREETER_MESSAGE"));
        Config config = Config.load("application.yaml", System.getenv());
        GreeterServer server = GreeterServer.start(0, config.get("greeter.message"));   // 0 = any free port
        try (HttpClient client = HttpClient.newHttpClient()) {
            String base = "http://localhost:" + server.port();

            HttpResponse<String> greeting = client.send(HttpRequest.newBuilder(URI.create(base + "/greeting")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, greeting.statusCode());
            assertEquals("Hello, World!\n", greeting.body());

            HttpResponse<String> health = client.send(HttpRequest.newBuilder(URI.create(base + "/health")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, health.statusCode());
            assertEquals("{\"status\":\"UP\"}\n", health.body());
        } finally {
            server.stop();
        }
    }
}
