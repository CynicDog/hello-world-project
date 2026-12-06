package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.time.Duration;

/** The user-facing service: asks greeter on every GET /, also serves GET /where and GET /health. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        GreeterClient greeter = new GreeterClient(config.get("hello.greeter.url"),
                Duration.ofSeconds(config.getInt("hello.greeter.timeout-seconds")));
        System.out.println(greeter.greeting() + "   (asked " + greeter.url + ")");

        HttpServer server = serve(config.getInt("server.port"), greeter);
        System.out.println("Serving it on http://localhost:" + server.getAddress().getPort() + "/  and /where  (Ctrl-C to stop)");
    }

    static HttpServer serve(int port, GreeterClient greeter) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            String text = switch (exchange.getRequestURI().getPath()) {
                case "/" -> greeter.greeting();
                case "/where" -> "greeter is expected at " + greeter.url;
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
