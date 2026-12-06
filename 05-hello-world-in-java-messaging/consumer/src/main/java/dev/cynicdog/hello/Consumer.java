package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** Joins a consumer group, prints every greeting that arrives, and shows the latest one at GET /. It never knows who sent them. */
public final class Consumer {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        String topic = config.get("hello.topic");
        String group = config.get("hello.group");

        GreetingConsumer consumer = new GreetingConsumer(config.get("kafka.bootstrap-servers"), group, topic);
        Runtime.getRuntime().addShutdownHook(new Thread(consumer::close));
        consumer.start();
        System.out.println("Waiting for messages on topic \"" + topic + "\" as a member of group \"" + group
                + "\" (broker " + config.get("kafka.bootstrap-servers") + "; if it is down, the client keeps retrying)");

        HttpServer server = serve(config.getInt("server.port"), consumer);
        System.out.println("Listening on http://localhost:" + server.getAddress().getPort() + "/  (Ctrl-C to stop)");
    }

    /** GET / -> the last message (or "nothing yet"); GET /health -> UP. */
    static HttpServer serve(int port, GreetingConsumer consumer) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", exchange -> {
            String text = exchange.getRequestURI().getPath().equals("/health") ? "UP"
                    : consumer.lastMessage() == null ? "nothing yet" : consumer.lastMessage();
            byte[] body = (text + "\n").getBytes();
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
        });
        server.start();
        return server;
    }
}
