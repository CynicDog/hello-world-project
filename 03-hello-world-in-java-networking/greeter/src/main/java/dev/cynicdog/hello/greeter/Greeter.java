package dev.cynicdog.hello.greeter;

import java.io.IOException;

/** Entry point of the upstream service. */
public final class Greeter {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        String message = config.get("greeter.message");

        GreeterServer server = GreeterServer.start(config.getInt("server.port"), message);
        System.out.println("greeter: serving \"" + message + "\" on http://localhost:" + server.port() + "/greeting  (Ctrl-C to stop)");
    }
}
