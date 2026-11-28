package dev.cynicdog.hello;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls the greeter service over HTTP. Network calls fail, so this client has
 * (1) timeouts (spring.http.clients.* in application.yaml), so a slow upstream cannot hang us, and
 * (2) a fallback, so a dead upstream degrades the answer instead of breaking it.
 */
@Component
public class GreeterClient {

    private static final Logger log = LoggerFactory.getLogger(GreeterClient.class);

    private final RestClient client;
    private final GreeterProperties properties;

    public GreeterClient(RestClient.Builder builder, GreeterProperties properties) {
        this.properties = properties;
        // The auto-configured builder already carries the timeouts from application.yaml.
        this.client = builder.baseUrl(properties.url()).build();
    }

    public String greeting() {
        try {
            Greeting greeting = client.get().uri("/greeting").retrieve().body(Greeting.class);
            return greeting.message();
        } catch (RuntimeException e) {
            log.warn("greeter unreachable at {}: {}", properties.url(), e.getMessage());
            return "Hello, nobody! (greeter unreachable at " + properties.url() + ")";
        }
    }

    public String greeterUrl() {
        return properties.url();
    }
}
