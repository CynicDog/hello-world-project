package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Scope;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Serves "Hello, World!" observably with the JDK's HttpServer:
 *   GET /  and  GET /slow (100-500 ms)   the message, inside a SERVER span with a child span "hello.greet"
 *   GET /metrics                         the Prometheus text page      GET /health   "UP"
 */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = new Config("application.yaml", System.getenv());
        boolean export = Boolean.parseBoolean(config.get("otlp.traces.enabled"));
        Telemetry telemetry = new Telemetry(config.get("service.name"), config.get("otlp.traces.endpoint"), export);
        HttpServer server = serve(config.getInt("server.port"), config.get("hello.message"), telemetry);

        telemetry.log("INFO", config.get("hello.message"));
        telemetry.log("INFO", "Serving on http://localhost:" + server.getAddress().getPort() + "/  /slow  /metrics  /health"
                + (export ? ", exporting traces to " + config.get("otlp.traces.endpoint") : ""));
        // Ctrl-C (or Kubernetes' SIGTERM): stop taking requests, then flush the last spans.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { server.stop(0); telemetry.close(); }));
    }

    static HttpServer serve(int port, String message, Telemetry t) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/metrics", x -> respond(x, 200, t.contentType(), t.scrape()));
        server.createContext("/health", x -> respond(x, 200, "text/plain", "UP\n"));
        server.createContext("/", x -> {
            String path = x.getRequestURI().getPath();
            if (!path.equals("/") && !path.equals("/slow")) {
                respond(x, 404, "text/plain", "Not found\n");
                return;
            }
            // One root span per request, named "METHOD route" as the OpenTelemetry convention says.
            Span span = t.tracer.spanBuilder("GET " + path).setSpanKind(SpanKind.SERVER)
                    .setAttribute("http.request.method", "GET").setAttribute("url.path", path).startSpan();
            try (Scope ignored = span.makeCurrent()) {
                respond(x, 200, "text/plain", greet(message, path.equals("/slow"), t) + "\n");
            } catch (RuntimeException e) {
                span.setStatus(StatusCode.ERROR, e.toString());
                respond(x, 500, "text/plain", "Something went wrong\n");
            } finally {
                span.end();
            }
        });
        server.start();
        return server;
    }

    /** The business logic, logged (pillar 1), counted and timed (pillar 2) and traced (pillar 3). */
    static String greet(String message, boolean slow, Telemetry t) {
        Span span = t.tracer.spanBuilder("hello.greet").setAttribute("slow", slow).startSpan();
        long start = System.nanoTime();
        try (Scope ignored = span.makeCurrent()) {
            if (slow) Thread.sleep(ThreadLocalRandom.current().nextLong(100, 501));   // pretend to work
            t.greetings.inc();
            t.log("INFO", "Greeted");   // the current span is hello.greet, so this line carries its ids
            return message;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return message;
        } finally {
            t.greetDuration.labelValues(String.valueOf(slow)).observe((System.nanoTime() - start) / 1e9);
            span.end();
        }
    }

    private static void respond(HttpExchange x, int status, String contentType, String text) throws IOException {
        byte[] body = text.getBytes();
        x.getResponseHeaders().add("Content-Type", contentType);
        x.sendResponseHeaders(status, body.length);
        try (OutputStream out = x.getResponseBody()) {
            out.write(body);
        }
    }
}
