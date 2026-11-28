package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * The JDK's built-in HTTP server. GET / answers with the message, GET /where says
 * which store it came from. Both read the store on every request, so changes show up live.
 */
public final class HelloServer {

    private final HttpServer server;

    private HelloServer(HttpServer server) {
        this.server = server;
    }

    public static HelloServer start(int port, MessageStore store) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            int status = 200;
            String text;
            switch (path) {
                case "/" -> text = store.read();
                case "/where" -> text = store.location();
                default -> { status = 404; text = "Not found"; }
            }
            byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        return new HelloServer(server);
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }
}
