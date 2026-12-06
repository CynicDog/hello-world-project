package dev.cynicdog.hello;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.SdkTracerProviderBuilder;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.prometheus.metrics.core.metrics.Counter;
import io.prometheus.metrics.core.metrics.Histogram;
import io.prometheus.metrics.expositionformats.PrometheusTextFormatWriter;
import io.prometheus.metrics.instrumentation.jvm.JvmMetrics;
import io.prometheus.metrics.model.registry.PrometheusRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;

/**
 * The three pillars in one place, assembled by hand so every piece is visible:
 *  logs    log(): one JSON object per line on stdout, carrying the current trace_id/span_id;
 *  metrics a Prometheus counter + histogram (+ JVM metrics), PULLED from GET /metrics;
 *  traces  the OpenTelemetry SDK: resource, OTLP/HTTP exporter, batch processor, PUSHED to a collector.
 */
public final class Telemetry implements AutoCloseable {

    private final String service;
    private final PrometheusRegistry registry = new PrometheusRegistry();
    private final PrometheusTextFormatWriter writer = PrometheusTextFormatWriter.builder().build();
    /** Exposed as hello_greetings_total: the client appends _total to counters. */
    public final Counter greetings = Counter.builder().name("hello_greetings").help("Greetings served").register(registry);
    /** Exposed as hello_greet_duration_seconds_bucket/_count/_sum with a slow="true|false" label. */
    public final Histogram greetDuration = Histogram.builder().name("hello_greet_duration_seconds")
            .help("Time spent producing a greeting").labelNames("slow").register(registry);
    private final OpenTelemetrySdk sdk;
    public final Tracer tracer;

    /** @param exportEnabled when false, spans still exist (so logs get trace ids) but are never sent */
    public Telemetry(String service, String otlpEndpoint, boolean exportEnabled) {
        this.service = service;
        JvmMetrics.builder().register(registry);   // heap, GC, threads ... for free
        Resource resource = Resource.getDefault().merge(Resource.create(Attributes.of(AttributeKey.stringKey("service.name"), service)));
        SdkTracerProviderBuilder provider = SdkTracerProvider.builder().setResource(resource);
        if (exportEnabled) {
            provider.addSpanProcessor(BatchSpanProcessor.builder(OtlpHttpSpanExporter.builder().setEndpoint(otlpEndpoint).build()).build());
        }
        this.sdk = OpenTelemetrySdk.builder().setTracerProvider(provider.build()).build();
        this.tracer = sdk.getTracer(service);
    }

    /** Pillar 1: machines parse JSON reliably, free text they do not. */
    public void log(String level, String message) {
        System.out.println(line(level, message));
    }

    String line(String level, String message) {
        StringBuilder sb = new StringBuilder("{\"@timestamp\":\"").append(Instant.now()).append("\",\"level\":\"").append(level)
                .append("\",\"service\":\"").append(escape(service)).append("\",\"message\":\"").append(escape(message)).append('"');
        SpanContext span = Span.current().getSpanContext();
        if (span.isValid()) {
            sb.append(",\"trace_id\":\"").append(span.getTraceId()).append("\",\"span_id\":\"").append(span.getSpanId()).append('"');
        }
        return sb.append('}').toString();
    }

    /** JSON string escaping (RFC 8259). */
    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        return sb.toString();
    }

    /** Pillar 2: the text page Prometheus scrapes. */
    public String scrape() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writer.write(out, registry.scrape());
        return out.toString();
    }

    public String contentType() {
        return writer.getContentType();
    }

    /** Flushes buffered spans; without this the last few traces are lost on shutdown. */
    @Override
    public void close() {
        sdk.close();
    }
}
