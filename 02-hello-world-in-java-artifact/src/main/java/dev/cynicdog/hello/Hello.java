package dev.cynicdog.hello;

import java.io.IOException;

/** Entry point: pick the store, print the message once, keep serving it over HTTP. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        MessageStore store = MessageStores.create(config);

        System.out.println(store.read() + "   (read from " + store.location() + ")");

        HelloServer server = HelloServer.start(config.getInt("server.port"), store);
        System.out.println("Serving it on http://localhost:" + server.port() + "/  and /where  (Ctrl-C to stop)");
    }
}
