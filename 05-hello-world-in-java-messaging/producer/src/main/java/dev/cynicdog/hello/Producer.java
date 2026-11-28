package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Entry point of the producer: publish "Hello, World!" once at startup, then every
 * N seconds, and accept new messages over HTTP (POST /). It never knows who reads them.
 */
public final class Producer {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        String message = config.get("hello.message");
        int intervalSeconds = config.getInt("hello.interval-seconds");
        String key = hostname();

        GreetingProducer producer = new GreetingProducer(config.get("kafka.bootstrap-servers"), config.get("hello.topic"), key);
        Runtime.getRuntime().addShutdownHook(new Thread(producer::close));

        if (intervalSeconds > 0) {
            ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor();
            heartbeat.scheduleAtFixedRate(() -> publish(producer, message), intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
            System.out.println("Re-sending every " + intervalSeconds + " s (HELLO_INTERVAL_SECONDS=0 to stop that)");
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getInt("server.port")), 0);
        server.createContext("/health", exchange -> respond(exchange, 200, "UP"));
        server.createContext("/", exchange -> {
            if (!exchange.getRequestMethod().equals("POST")) {
                respond(exchange, 200, "POST a text body here to publish it to topic " + config.get("hello.topic"));
                return;
            }
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).strip();
            String result = publish(producer, body);
            respond(exchange, result == null ? 503 : 202, result == null ? "could not publish" : "sent -> " + result);
        });
        server.start();
        System.out.println("Listening on http://localhost:" + server.getAddress().getPort() + "/  (POST a message; Ctrl-C to stop)");

        publish(producer, message);           // the first "Hello, World!"
    }

    /** Sends and prints the record's address; on failure prints a warning and returns null, never crashes. */
    private static String publish(GreetingProducer producer, String message) {
        try {
            String where = GreetingProducer.describe(producer.send(message));
            System.out.println("sent \"" + message + "\" -> " + where);
            return where;
        } catch (Exception e) {
            System.out.println("WARNING: could not publish \"" + message + "\": " + rootCause(e) + " (is Kafka running? will retry)");
            return null;
        }
    }

    private static String rootCause(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage();
    }

    private static String hostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (IOException e) {
            return "unknown-host";
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = (text + "\n").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
