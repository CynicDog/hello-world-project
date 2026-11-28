package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Entry point of the consumer: join a consumer group, print every greeting that arrives,
 * and show the latest one at GET /. It never knows who sent them.
 */
public final class Consumer {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        String topic = config.get("hello.topic");
        String group = config.get("hello.group");

        GreetingConsumer consumer = new GreetingConsumer(config.get("kafka.bootstrap-servers"), group, topic);
        Runtime.getRuntime().addShutdownHook(new Thread(consumer::close));
        consumer.start();
        System.out.println("Waiting for messages on topic \"" + topic + "\" as a member of group \"" + group
                + "\" (broker " + config.get("kafka.bootstrap-servers") + "; if it is down, the client keeps retrying)");

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getInt("server.port")), 0);
        server.createContext("/health", exchange -> respond(exchange, "UP"));
        server.createContext("/", exchange -> {
            String last = consumer.lastMessage();
            respond(exchange, last == null ? "nothing yet" : last);
        });
        server.start();
        System.out.println("Listening on http://localhost:" + server.getAddress().getPort() + "/  (Ctrl-C to stop)");
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, String text) throws IOException {
        byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
