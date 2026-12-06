package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class GreeterTest {

    /** build.gradle sets GREETER_MESSAGE for the test JVM: environment -> application.yaml -> served over a real socket. */
    @Test
    void servesTheMessageFromTheEnvironment() throws Exception {
        assertEquals("Hello, World!", System.getenv("GREETER_MESSAGE"));
        HttpServer server = Greeter.serve(0, new Config("application.yaml", System.getenv()).get("greeter.message"));
        try (HttpClient client = HttpClient.newHttpClient()) {
            String base = "http://localhost:" + server.getAddress().getPort();
            assertEquals("Hello, World!\n", get(client, base + "/greeting"));
            assertEquals("{\"status\":\"UP\"}\n", get(client, base + "/health"));
        } finally {
            server.stop(0);
        }
    }

    private static String get(HttpClient client, String url) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString()).body();
    }
}
