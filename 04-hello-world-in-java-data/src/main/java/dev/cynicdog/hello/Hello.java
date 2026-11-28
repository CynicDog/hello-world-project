package dev.cynicdog.hello;

import java.io.IOException;

/** Entry point: migrate the schema, print the latest greeting, keep serving over HTTP. */
public final class Hello {

    public static void main(String[] args) throws IOException {
        Config config = Config.load("application.yaml", System.getenv());
        Database database = Database.from(config);

        int applied = database.migrate();
        System.out.println("Flyway applied " + applied + " migration(s) to " + database.url());

        GreetingRepository greetings = new GreetingRepository(database);
        System.out.println(greetings.latest() + "   (latest row in PostgreSQL table GREETING)");

        HelloServer server = HelloServer.start(config.getInt("server.port"), greetings);
        System.out.println("Serving on http://localhost:" + server.port() + "/  /greetings  /health  (Ctrl-C to stop)");
    }
}
