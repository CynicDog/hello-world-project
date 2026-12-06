package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Publishes "Hello, World!" once at startup, then every N seconds, and whatever is POSTed to /. It never knows who reads them. */
public final class Producer {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        String message = config.get("hello.message");
        int interval = config.getInt("hello.interval-seconds");
        GreetingProducer producer = new GreetingProducer(config.get("kafka.bootstrap-servers"), config.get("hello.topic"),
                InetAddress.getLocalHost().getHostName());
        Runtime.getRuntime().addShutdownHook(new Thread(producer::close));
        if (interval > 0) {
            Executors.newSingleThreadScheduledExecutor()
                    .scheduleAtFixedRate(() -> publish(producer, message), interval, interval, TimeUnit.SECONDS);
            System.out.println("Re-sending every " + interval + " s (HELLO_INTERVAL_SECONDS=0 to stop that)");
        }
        HttpServer server = serve(config.getInt("server.port"), producer);
        System.out.println("Listening on http://localhost:" + server.getAddress().getPort() + "/  (POST a message; Ctrl-C to stop)");
        publish(producer, message);           // the first "Hello, World!"
    }

    /** GET /health -> UP; POST / -> publishes the body (202), or 503 when the broker cannot be reached. */
    static HttpServer serve(int port, GreetingProducer producer) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", exchange -> respond(exchange, 200, "UP"));
        server.createContext("/", exchange -> {
            if (!exchange.getRequestMethod().equals("POST")) { respond(exchange, 200, "POST a text body here to publish it"); return; }
            String where = publish(producer, new String(exchange.getRequestBody().readAllBytes()).strip());
            respond(exchange, where == null ? 503 : 202, where == null ? "could not publish" : "sent -> " + where);
        });
        server.start();
        return server;
    }

    /** Sends and prints the record's address; on failure prints a warning and returns null, never crashes. */
    static String publish(GreetingProducer producer, String message) {
        try {
            String where = producer.send(message);
            System.out.println("sent \"" + message + "\" -> " + where);
            return where;
        } catch (Exception e) {
            Throwable cause = e;
            while (cause.getCause() != null) cause = cause.getCause();
            System.out.println("WARNING: could not publish \"" + message + "\": " + cause.getMessage() + " (is Kafka running? will retry)");
            return null;
        }
    }

    static void respond(HttpExchange exchange, int status, String text) throws IOException {
        byte[] body = (text + "\n").getBytes();
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) { out.write(body); }
    }
}
