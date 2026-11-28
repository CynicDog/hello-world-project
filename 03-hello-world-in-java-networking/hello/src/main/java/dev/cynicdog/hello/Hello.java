package dev.cynicdog.hello;

import java.io.IOException;
import java.time.Duration;

/** Entry point of the user-facing service: find greeter, ask it once, keep serving. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        GreeterClient greeter = new GreeterClient(
                config.get("hello.greeter.url"),
                Duration.ofSeconds(config.getInt("hello.greeter.timeout-seconds")));

        System.out.println(greeter.greeting() + "   (asked " + greeter.greeterUrl() + ")");

        HelloServer server = HelloServer.start(config.getInt("server.port"), greeter);
        System.out.println("Serving it on http://localhost:" + server.port() + "/  and /where  (Ctrl-C to stop)");
    }
}
