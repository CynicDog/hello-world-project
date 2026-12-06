package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HelloTest {

    /** build.gradle sets HELLO_MESSAGE for the test JVM: environment -> application.yaml -> Config. */
    @Test
    void messageComesFromTheEnvironment() {
        assertEquals("Hello, World!", System.getenv("HELLO_MESSAGE"));
        assertEquals("Hello, World!", new Config("application.yaml", System.getenv()).get("hello.message"));
    }

    @Test
    void fallsBackToTheDefaultWhenTheVariableIsMissing() {
        Config config = new Config("application.yaml", Map.of());   // an empty environment
        assertTrue(config.get("hello.message").startsWith("Hello, nobody!"));
        assertEquals(8080, config.getInt("server.port"));
    }

    @Test
    void servesTheMessageOverHttp() throws Exception {
        HttpServer server = Hello.serve(0, "Hello, World!");
        try (HttpClient client = HttpClient.newHttpClient()) {
            URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + "/");
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
            assertEquals("Hello, World!\n", response.body());
        } finally {
            server.stop(0);
        }
    }
}
