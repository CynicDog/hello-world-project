package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The real server on a free port, with trace export switched off. */
class HelloTest {

    static Telemetry telemetry = new Telemetry("test", "http://localhost:1/v1/traces", false);
    static HttpServer server;
    static HttpClient client = HttpClient.newHttpClient();

    @BeforeAll
    static void start() throws Exception {
        server = Hello.serve(0, System.getenv("HELLO_MESSAGE"), telemetry);
    }

    @AfterAll
    static void stop() {
        server.stop(0);
        telemetry.close();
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
    void healthAndUnknownPaths() throws Exception {
        assertEquals("UP\n", get("/health").body());
        assertEquals(404, get("/nope").statusCode());
    }

    @Test
    void logsOneJsonObjectPerLineWithEscaping() {
        assertEquals("say \\\"hi\\\" back\\\\ line\\nbreak\\ttab bell\\u0007 héllo", Telemetry.escape("say \"hi\" back\\ line\nbreak\ttab bell\u0007 héllo"));
        String line = telemetry.line("INFO", "Greeted \"you\"");
        assertTrue(line.startsWith("{\"@timestamp\":\"") && line.endsWith("}"), line);
        assertTrue(line.contains("\"level\":\"INFO\",\"service\":\"test\",\"message\":\"Greeted \\\"you\\\"\""), line);
        assertFalse(line.contains("trace_id"), "no span is active here, so no trace id");
    }

    private static HttpResponse<String> get(String path) throws Exception {
        URI uri = URI.create("http://localhost:" + server.getAddress().getPort() + path);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }
}
