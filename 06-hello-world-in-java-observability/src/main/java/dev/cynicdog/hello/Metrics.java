package dev.cynicdog.hello;

import io.prometheus.metrics.core.metrics.Counter;
import io.prometheus.metrics.core.metrics.Histogram;
import io.prometheus.metrics.expositionformats.PrometheusTextFormatWriter;
import io.prometheus.metrics.instrumentation.jvm.JvmMetrics;
import io.prometheus.metrics.model.registry.PrometheusRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Pillar 2, metrics: numbers that Prometheus PULLS from GET /metrics every few seconds.
 *
 * A counter only goes up (how many greetings so far); a histogram sorts observations into
 * buckets (how long did they take), so percentiles can be computed later across many pods.
 */
public final class Metrics {

    private final PrometheusRegistry registry = new PrometheusRegistry();
    private final PrometheusTextFormatWriter writer = PrometheusTextFormatWriter.builder().build();

    /** Exposed as hello_greetings_total: the client appends _total to counters. */
    public final Counter greetings = Counter.builder()
            .name("hello_greetings")
            .help("Number of greetings served")
            .register(registry);

    /** Exposed as hello_greet_duration_seconds_bucket/_count/_sum, with a slow="true|false" label. */
    public final Histogram greetDuration = Histogram.builder()
            .name("hello_greet_duration_seconds")
            .help("Time spent producing a greeting")
            .labelNames("slow")
            .register(registry);

    public Metrics() {
        // Heap, GC, threads ... for free. These are the metrics every Java dashboard starts with.
        JvmMetrics.builder().register(registry);
    }

    /** The text page Prometheus scrapes. */
    public String scrape() {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writer.write(out, registry.scrape());
            return out.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String contentType() {
        return writer.getContentType();
    }
}
