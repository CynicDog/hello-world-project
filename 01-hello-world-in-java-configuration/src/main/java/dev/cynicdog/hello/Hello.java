package dev.cynicdog.hello;

import java.io.IOException;

/** Entry point: read the configuration, print the message, keep serving it over HTTP. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        String message = config.get("hello.message");

        System.out.println(message);

        HelloServer server = HelloServer.start(config.getInt("server.port"), message);
        System.out.println("Serving it on http://localhost:" + server.port() + "/  (Ctrl-C to stop)");
    }
}
