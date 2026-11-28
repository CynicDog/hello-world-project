package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * The JDK's built-in HTTP server, no framework.
 *
 *   GET  /           the latest greeting
 *   GET  /greetings  all greetings, one per line
 *   POST /           body = a new greeting (text/plain); 201 Created, or 400 if blank
 *   GET  /health     "ok" once the database answers (Kubernetes probes call this)
 */
public final class HelloServer {

    private final HttpServer server;

    private HelloServer(HttpServer server) {
        this.server = server;
    }

    public static HelloServer start(int port, GreetingRepository greetings) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            try {
                handle(exchange, greetings);
            } catch (IllegalArgumentException e) {           // thrown by Greetings.normalize
                respond(exchange, 400, e.getMessage());
            } catch (RuntimeException e) {                   // database down, etc.
                respond(exchange, 503, "Database unavailable: " + e.getMessage());
            }
        });
        server.start();
        return new HelloServer(server);
    }

    private static void handle(HttpExchange exchange, GreetingRepository greetings) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if (method.equals("GET") && path.equals("/")) {
            respond(exchange, 200, greetings.latest());
        } else if (method.equals("GET") && path.equals("/greetings")) {
            respond(exchange, 200, String.join("\n", greetings.all()));
        } else if (method.equals("POST") && path.equals("/")) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            respond(exchange, 201, greetings.add(body));
        } else if (method.equals("GET") && path.equals("/health")) {
            greetings.latest();                              // a real round trip to the database
            respond(exchange, 200, "ok");
        } else {
            respond(exchange, 404, "Not found");
        }
    }

    private static void respond(HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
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
