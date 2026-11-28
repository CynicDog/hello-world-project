package dev.cynicdog.hello;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * The JDK's built-in HTTP server with four routes:
 *   GET /         the message (fast)
 *   GET /slow     the message, after 100-500 ms
 *   GET /metrics  the Prometheus text page          (pillar 2, pulled by Prometheus)
 *   GET /health   "UP"                               (what Kubernetes probes)
 * Every request to / or /slow runs inside a SERVER span, the root of its trace.
 */
public final class HelloServer {

    private final HttpServer server;

    private HelloServer(HttpServer server) {
        this.server = server;
    }

    public static HelloServer start(int port, Greeter greeter, Metrics metrics, Tracer tracer) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/metrics", exchange -> respond(exchange, 200, metrics.contentType(), metrics.scrape()));
        server.createContext("/health", exchange -> respond(exchange, 200, "text/plain; charset=utf-8", "UP\n"));
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (!path.equals("/") && !path.equals("/slow")) {
                respond(exchange, 404, "text/plain; charset=utf-8", "Not found\n");
                return;
            }
            // One root span per request. Its name follows the OpenTelemetry convention "METHOD route".
            Span span = tracer.spanBuilder("GET " + path)
                    .setSpanKind(SpanKind.SERVER)
                    .setAttribute("http.request.method", "GET")
                    .setAttribute("url.path", path)
                    .startSpan();
            try (Scope ignored = span.makeCurrent()) {
                String body = greeter.greet(path.equals("/slow"));
                span.setAttribute("http.response.status_code", 200);
                respond(exchange, 200, "text/plain; charset=utf-8", body + "\n");
            } catch (RuntimeException e) {
                span.setStatus(StatusCode.ERROR, e.toString());
                respond(exchange, 500, "text/plain; charset=utf-8", "Something went wrong\n");
            } finally {
                span.end();
            }
        });

        server.start();
        return new HelloServer(server);
    }

    private static void respond(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }
}
