package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** Migrates the schema, prints the latest greeting, then serves it with the JDK's HttpServer. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        GreetingRepository greetings = new GreetingRepository(config);
        System.out.println("Flyway applied " + greetings.migrate() + " migration(s) to " + greetings.url());
        System.out.println(greetings.latest() + "   (latest row in PostgreSQL table GREETING)");

        HttpServer server = serve(config.getInt("server.port"), greetings);
        System.out.println("Serving on http://localhost:" + server.getAddress().getPort() + "/  /greetings  /health  (Ctrl-C to stop)");
    }

    /** GET / latest; GET /greetings one per line; POST / stores the body (201, or 400 if blank); GET /health queries the DB. */
    static HttpServer serve(int port, GreetingRepository greetings) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            try {
                switch (exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()) {
                    case "GET /" -> respond(exchange, 200, greetings.latest());
                    case "GET /greetings" -> respond(exchange, 200, String.join("\n", greetings.all()));
                    case "POST /" -> respond(exchange, 201, greetings.add(new String(exchange.getRequestBody().readAllBytes())));
                    case "GET /health" -> { greetings.latest(); respond(exchange, 200, "ok"); }
                    default -> respond(exchange, 404, "Not found");
                }
            } catch (IllegalArgumentException e) {            // blank greeting
                respond(exchange, 400, e.getMessage());
            } catch (RuntimeException e) {                    // database down, etc.
                respond(exchange, 503, "Database unavailable: " + e.getMessage());
            }
        });
        server.start();
        return server;
    }

    private static void respond(HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = (text + "\n").getBytes();
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
