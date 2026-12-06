package dev.cynicdog.hello;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Calls greeter with the JDK's HttpClient. A network call CAN fail, so this class says exactly
 * what happens then: a fallback text and a WARN line, never an exception, never an endless wait.
 */
public final class GreeterClient {

    final String url;
    private final HttpRequest request;
    private final HttpClient client;

    public GreeterClient(String url, Duration timeout) {
        this.url = url;
        this.request = HttpRequest.newBuilder(URI.create(url + "/greeting")).timeout(timeout).build();
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    /** The greeting from greeter, or the fallback if greeter cannot be reached in time. */
    public String greeting() {
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 ? response.body().strip() : fallback("HTTP " + response.statusCode());
        } catch (IOException | InterruptedException e) {   // ConnectException (nobody listening), HttpTimeoutException (too slow) ...
            return fallback(e.getClass().getSimpleName());
        }
    }

    private String fallback(String reason) {
        System.err.println("WARN  greeter unreachable at " + url + " (" + reason + "), using fallback");
        return "Hello, nobody! (greeter unreachable at " + url + ")";
    }
}
