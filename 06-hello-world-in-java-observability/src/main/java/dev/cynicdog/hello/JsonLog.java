package dev.cynicdog.hello;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import java.time.Instant;

/**
 * Pillar 1, logs: one JSON object per line, written to stdout.
 *
 * Machines (Loki, Elastic, CloudWatch ...) parse JSON; they cannot parse free text reliably.
 * Every line carries the current trace_id and span_id, so a log line can be looked up as a
 * trace, and a trace can be matched to its log lines. No library is needed for this.
 *
 * <pre>
 * {"@timestamp":"2026-11-28T05:01:02.345Z","level":"INFO","service":"hello-world-observability",
 *  "message":"Greeted","trace_id":"c913...","span_id":"e7ac..."}
 * </pre>
 */
public final class JsonLog {

    private final String service;

    public JsonLog(String service) {
        this.service = service;
    }

    public void info(String message) {
        System.out.println(line("INFO", message));
    }

    public void warn(String message) {
        System.out.println(line("WARN", message));
    }

    /** Builds the JSON line; package-private so the test can check the escaping. */
    String line(String level, String message) {
        StringBuilder sb = new StringBuilder(160);
        sb.append("{\"@timestamp\":\"").append(Instant.now()).append('"');
        sb.append(",\"level\":\"").append(level).append('"');
        sb.append(",\"service\":\"").append(escape(service)).append('"');
        sb.append(",\"message\":\"").append(escape(message)).append('"');
        SpanContext span = Span.current().getSpanContext();
        if (span.isValid()) {
            sb.append(",\"trace_id\":\"").append(span.getTraceId()).append('"');
            sb.append(",\"span_id\":\"").append(span.getSpanId()).append('"');
        }
        return sb.append('}').toString();
    }

    /** JSON string escaping as defined by RFC 8259. */
    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
