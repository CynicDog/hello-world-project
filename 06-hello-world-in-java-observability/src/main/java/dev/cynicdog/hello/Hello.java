package dev.cynicdog.hello;

import java.io.IOException;

/** Entry point: wire the three pillars together, then serve "Hello, World!" observably. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        String serviceName = config.get("service.name");

        JsonLog log = new JsonLog(serviceName);                                   // pillar 1
        Metrics metrics = new Metrics();                                          // pillar 2
        Tracing tracing = Tracing.create(serviceName,                              // pillar 3
                config.get("otlp.traces.endpoint"),
                Boolean.parseBoolean(config.get("otlp.traces.enabled")));

        Greeter greeter = new Greeter(config.get("hello.message"), log, metrics, tracing.tracer());
        HelloServer server = HelloServer.start(config.getInt("server.port"), greeter, metrics, tracing.tracer());

        log.info(config.get("hello.message"));
        log.info("Serving on http://localhost:" + server.port() + "/  /slow  /metrics  /health");
        if (Boolean.parseBoolean(config.get("otlp.traces.enabled"))) {
            log.info("Exporting traces to " + config.get("otlp.traces.endpoint"));
        }

        // Ctrl-C (or Kubernetes' SIGTERM): stop taking requests, then flush the last spans.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop();
            tracing.close();
        }));
    }
}
