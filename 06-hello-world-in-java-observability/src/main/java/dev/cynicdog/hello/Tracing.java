package dev.cynicdog.hello;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.SdkTracerProviderBuilder;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;

/**
 * Pillar 3, traces: one trace per request, made of spans, PUSHED to a collector over OTLP.
 *
 * Built by hand so every piece is visible: a Resource (who am I), an exporter (where do spans
 * go), a processor (batch them), a provider (hands out tracers). Frameworks assemble the same
 * four objects; here it is 30 lines.
 */
public final class Tracing {

    private final OpenTelemetrySdk sdk;
    private final Tracer tracer;

    private Tracing(OpenTelemetrySdk sdk, String serviceName) {
        this.sdk = sdk;
        this.tracer = sdk.getTracer(serviceName);
    }

    /**
     * @param exportEnabled when false, spans are created (so logs get trace ids) but never sent
     */
    public static Tracing create(String serviceName, String otlpEndpoint, boolean exportEnabled) {
        Resource resource = Resource.getDefault().merge(Resource.create(Attributes.of(
                AttributeKey.stringKey("service.name"), serviceName)));

        SdkTracerProviderBuilder provider = SdkTracerProvider.builder().setResource(resource);
        if (exportEnabled) {
            OtlpHttpSpanExporter exporter = OtlpHttpSpanExporter.builder().setEndpoint(otlpEndpoint).build();
            provider.addSpanProcessor(BatchSpanProcessor.builder(exporter).build());
        }

        OpenTelemetrySdk sdk = OpenTelemetrySdk.builder().setTracerProvider(provider.build()).build();
        return new Tracing(sdk, serviceName);
    }

    public Tracer tracer() {
        return tracer;
    }

    public OpenTelemetry openTelemetry() {
        return sdk;
    }

    /** Flushes buffered spans; call this on shutdown or the last few traces are lost. */
    public void close() {
        sdk.close();
    }
}
