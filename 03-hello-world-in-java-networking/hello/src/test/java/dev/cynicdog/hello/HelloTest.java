package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class HelloTest {

    /** A stub greeter on a free port answers /greeting; hello relays what it says. */
    @Test
    void relaysWhatGreeterSays() throws Exception {
        HttpServer stub = HttpServer.create(new InetSocketAddress(0), 0);
        stub.createContext("/greeting", exchange -> {
            exchange.sendResponseHeaders(200, 14);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write("Hello, World!\n".getBytes());
            }
        });
        stub.start();
        HttpServer hello = Hello.serve(0, new GreeterClient("http://localhost:" + stub.getAddress().getPort(), Duration.ofSeconds(2)));
        try (HttpClient client = HttpClient.newHttpClient()) {
            URI uri = URI.create("http://localhost:" + hello.getAddress().getPort() + "/");
            assertEquals("Hello, World!\n", client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString()).body());
        } finally {
            hello.stop(0);
            stub.stop(0);
        }
    }

    /** Nobody listens on port 1: the call fails fast and the fallback is returned instead of an exception. */
    @Test
    void fallsBackWhenGreeterIsUnreachable() {
        assertEquals("Hello, nobody! (greeter unreachable at http://localhost:1)",
                new GreeterClient("http://localhost:1", Duration.ofSeconds(2)).greeting());
    }
}
