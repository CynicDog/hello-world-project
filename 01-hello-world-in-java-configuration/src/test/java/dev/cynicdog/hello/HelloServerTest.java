package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class HelloServerTest {

    @Test
    void servesTheMessageOverHttp() throws Exception {
        HelloServer server = HelloServer.start(0, "Hello, World!");   // 0 = any free port
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + "/")).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertEquals(200, response.statusCode());
            assertEquals("Hello, World!\n", response.body());
        } finally {
            server.stop();
        }
    }
}
