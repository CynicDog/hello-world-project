package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * The JDK's built-in HTTP server, three routes:
 *   GET /        -> asks greeter (every time) and returns what it said, or the fallback
 *   GET /where   -> where greeter is expected
 *   GET /health  -> {"status":"UP"}   (what Kubernetes probes)
 */
public final class HelloServer {

    private final HttpServer server;

    private HelloServer(HttpServer server) {
        this.server = server;
    }

    public static HelloServer start(int port, GreeterClient greeter) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            switch (exchange.getRequestURI().getPath()) {
                case "/" -> respond(exchange, 200, "text/plain", greeter.greeting());
                case "/where" -> respond(exchange, 200, "text/plain", "greeter is expected at " + greeter.greeterUrl());
                case "/health" -> respond(exchange, 200, "application/json", "{\"status\":\"UP\"}");
                default -> respond(exchange, 404, "text/plain", "Not found");
            }
        });
        server.start();
        return new HelloServer(server);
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
