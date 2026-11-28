package dev.cynicdog.hello;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The business logic, instrumented three ways:
 *  - a log line per greeting            (pillar 1: logs)
 *  - a counter hello_greetings_total    (pillar 2: metrics)
 *  - an Observation "hello.greet"       (pillar 3: traces; also yields a timer metric)
 */
@Service
public class GreetingService {

    private static final Logger log = LoggerFactory.getLogger(GreetingService.class);

    private final HelloProperties properties;
    private final Counter greetings;
    private final ObservationRegistry observations;

    public GreetingService(HelloProperties properties, MeterRegistry meters, ObservationRegistry observations) {
        this.properties = properties;
        this.observations = observations;
        // Micrometer names it hello.greetings; the Prometheus registry renders it as hello_greetings_total.
        this.greetings = Counter.builder("hello.greetings")
                .description("Number of greetings served")
                .register(meters);
    }

    public String greet() {
        return greet(0);
    }

    /** Pretend to do real work for {@code maxDelayMillis} at most, so latency charts have something to show. */
    public String greet(long maxDelayMillis) {
        // Everything inside observe(...) becomes one span, a child of the HTTP request span,
        // and one timer named hello.greet (hello_greet_seconds in Prometheus).
        return Observation.createNotStarted("hello.greet", observations)
                .lowCardinalityKeyValue("slow", String.valueOf(maxDelayMillis > 0))
                .observe(() -> {
                    if (maxDelayMillis > 0) {
                        sleep(ThreadLocalRandom.current().nextLong(100, maxDelayMillis + 1));
                    }
                    greetings.increment();
                    // Because the current span is in the logging context, this line carries
                    // traceId and spanId automatically.
                    log.info("Greeted");
                    return properties.message();
                });
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
