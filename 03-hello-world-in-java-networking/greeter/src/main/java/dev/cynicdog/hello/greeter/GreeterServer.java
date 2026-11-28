package dev.cynicdog.hello.greeter;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * The JDK's built-in HTTP server, two routes:
 *   GET /greeting  -> the message, as text/plain
 *   GET /health    -> {"status":"UP"}   (what Kubernetes probes)
 */
public final class GreeterServer {

    private final HttpServer server;

    private GreeterServer(HttpServer server) {
        this.server = server;
    }

    /** Starts listening on {@code port} (0 = any free port). */
    public static GreeterServer start(int port, String message) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            switch (exchange.getRequestURI().getPath()) {
                case "/greeting" -> respond(exchange, 200, "text/plain", message);
                case "/health" -> respond(exchange, 200, "application/json", "{\"status\":\"UP\"}");
                default -> respond(exchange, 404, "text/plain", "Not found");
            }
        });
        server.start();
        return new GreeterServer(server);
    }

    private static void respond(HttpExchange exchange, int status, String type, String text) throws IOException {
        byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", type + "; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }
}
