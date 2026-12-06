package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** Picks the store, prints the message once, then serves GET / (message) and GET /where (which store). */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        MessageStore store = MessageStore.create(config);
        System.out.println(store.read() + "   (read from " + store.location() + ")");

        HttpServer server = serve(config.getInt("server.port"), store);
        System.out.println("Serving it on http://localhost:" + server.getAddress().getPort() + "/  and /where  (Ctrl-C to stop)");
    }

    /** Reads the store on every request, so a changed file or object shows up without a restart. */
    static HttpServer serve(int port, MessageStore store) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            String text = switch (exchange.getRequestURI().getPath()) {
                case "/" -> store.read();
                case "/where" -> store.location();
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
