package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** The upstream service: GET /greeting returns the message, GET /health returns UP (what Kubernetes probes). */
public final class Greeter {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        String message = config.get("greeter.message");
        HttpServer server = serve(config.getInt("server.port"), message);
        System.out.println("greeter: serving \"" + message + "\" on http://localhost:" + server.getAddress().getPort() + "/greeting  (Ctrl-C to stop)");
    }

    /** Starts the JDK's HttpServer on {@code port} (0 = any free port). */
    static HttpServer serve(int port, String message) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            String text = switch (exchange.getRequestURI().getPath()) {
                case "/greeting" -> message;
                case "/health" -> "{\"status\":\"UP\"}";
                default -> null;
            };
            byte[] body = ((text == null ? "Not found" : text) + "\n").getBytes();
            exchange.sendResponseHeaders(text == null ? 404 : 200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return server;
    }
}
