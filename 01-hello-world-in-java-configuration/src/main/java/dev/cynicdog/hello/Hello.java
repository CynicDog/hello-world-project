package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** Reads the configuration, prints the message, then keeps serving it on GET / with the JDK's HttpServer. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        String message = config.get("hello.message");
        System.out.println(message);

        HttpServer server = serve(config.getInt("server.port"), message);
        System.out.println("Serving it on http://localhost:" + server.getAddress().getPort() + "/  (Ctrl-C to stop)");
    }

    /** Starts an HTTP server on {@code port} (0 = any free port) answering GET / with {@code message}. */
    static HttpServer serve(int port, String message) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            boolean root = exchange.getRequestURI().getPath().equals("/");
            byte[] body = ((root ? message : "Not found") + "\n").getBytes();
            exchange.sendResponseHeaders(root ? 200 : 404, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return server;
    }
}
