package dev.cynicdog.hello;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The business logic, instrumented three ways:
 *  - a log line per greeting            (pillar 1: logs)
 *  - a counter and a histogram          (pillar 2: metrics)
 *  - a span "hello.greet"               (pillar 3: traces), child of the HTTP request span
 */
public final class Greeter {

    private final String message;
    private final JsonLog log;
    private final Metrics metrics;
    private final Tracer tracer;

    public Greeter(String message, JsonLog log, Metrics metrics, Tracer tracer) {
        this.message = message;
        this.log = log;
        this.metrics = metrics;
        this.tracer = tracer;
    }

    /** @param slow pretend to do real work for 100-500 ms, so latency charts have something to show */
    public String greet(boolean slow) {
        Span span = tracer.spanBuilder("hello.greet").setAttribute("slow", slow).startSpan();
        long start = System.nanoTime();
        try (Scope ignored = span.makeCurrent()) {
            if (slow) {
                sleep(ThreadLocalRandom.current().nextLong(100, 501));
            }
            metrics.greetings.inc();
            // The current span is "hello.greet", so this line carries its trace_id and span_id.
            log.info("Greeted");
            return message;
        } finally {
            metrics.greetDuration.labelValues(String.valueOf(slow)).observe((System.nanoTime() - start) / 1e9);
            span.end();
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
