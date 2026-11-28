package dev.cynicdog.hello;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Calls greeter over HTTP with the JDK's HttpClient. A network call is something that
 * CAN fail, so this class says exactly what happens when it does: a fallback text and
 * a WARN line, never an exception, never an endless wait.
 */
public final class GreeterClient {

    private final URI greetingUri;
    private final String greeterUrl;
    private final Duration timeout;
    private final HttpClient client;

    public GreeterClient(String greeterUrl, Duration timeout) {
        this.greeterUrl = greeterUrl;
        this.greetingUri = URI.create(greeterUrl + "/greeting");
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    /** The greeting from greeter, or the fallback if greeter cannot be reached in time. */
    public String greeting() {
        HttpRequest request = HttpRequest.newBuilder(greetingUri).timeout(timeout).GET().build();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return fallback("HTTP " + response.statusCode());
            }
            return response.body().strip();
        } catch (IOException e) {
            // e.g. ConnectException (nobody listening) or HttpTimeoutException (too slow)
            return fallback(e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fallback("interrupted");
        }
    }

    private String fallback(String reason) {
        System.err.println("WARN  greeter unreachable at " + greeterUrl + " (" + reason + "), using fallback");
        return "Hello, nobody! (greeter unreachable at " + greeterUrl + ")";
    }

    public String greeterUrl() {
        return greeterUrl;
    }
}
