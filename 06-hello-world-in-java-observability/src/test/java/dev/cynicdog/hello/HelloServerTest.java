package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Starts the real server on a free port, with trace export switched off. */
class HelloServerTest {

    static Tracing tracing;
    static HelloServer server;
    static HttpClient client;

    @BeforeAll
    static void start() throws Exception {
        Metrics metrics = new Metrics();
        tracing = Tracing.create("test", "http://localhost:1/v1/traces", false);
        Greeter greeter = new Greeter(System.getenv("HELLO_MESSAGE"), new JsonLog("test"), metrics, tracing.tracer());
        server = HelloServer.start(0, greeter, metrics, tracing.tracer());
        client = HttpClient.newHttpClient();
    }

    @AfterAll
    static void stop() {
        server.stop();
        tracing.close();
        client.close();
    }

    @Test
    void greetsCountsAndExposesMetrics() throws Exception {
        assertEquals("Hello, World!\n", get("/").body());
        assertEquals("Hello, World!\n", get("/slow").body());

        String metrics = get("/metrics").body();
        assertTrue(metrics.contains("hello_greetings_total 2.0"), metrics);
        assertTrue(metrics.contains("hello_greet_duration_seconds_count{slow=\"true\"} 1"), metrics);
        assertTrue(metrics.contains("hello_greet_duration_seconds_bucket{"), metrics);
        assertTrue(metrics.contains("jvm_memory_used_bytes"), metrics);
    }

    @Test
    void reportsHealth() throws Exception {
        HttpResponse<String> response = get("/health");
        assertEquals(200, response.statusCode());
        assertEquals("UP\n", response.body());
    }

    @Test
    void unknownPathsAre404() throws Exception {
        assertEquals(404, get("/nope").statusCode());
    }

    private static HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path)).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
