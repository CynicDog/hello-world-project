package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class GreeterClientTest {

    /** A stand-in for greeter: a tiny server on a free port that answers /greeting. */
    @Test
    void relaysWhatGreeterSays() throws Exception {
        HttpServer stub = HttpServer.create(new InetSocketAddress(0), 0);
        stub.createContext("/greeting", exchange -> {
            byte[] body = "Hello, World!\n".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        stub.start();
        try {
            GreeterClient client = new GreeterClient("http://localhost:" + stub.getAddress().getPort(), Duration.ofSeconds(2));

            assertEquals("Hello, World!", client.greeting());
        } finally {
            stub.stop(0);
        }
    }

    /** Nobody listens on port 1: the call fails fast and the fallback is returned instead of an exception. */
    @Test
    void fallsBackWhenGreeterIsUnreachable() {
        GreeterClient client = new GreeterClient("http://localhost:1", Duration.ofSeconds(2));

        assertEquals("Hello, nobody! (greeter unreachable at http://localhost:1)", client.greeting());
    }
}
