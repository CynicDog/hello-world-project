package dev.cynicdog.hello.jdbc;

import dev.cynicdog.hello.MessageStore;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Profile "h2": the message is a row in table GREETING.
 * schema.sql creates the table and data.sql inserts the row when the app starts
 * (spring.sql.init.mode=always in application-h2.yaml).
 */
@Component
@Profile("h2")
public class JdbcMessageStore implements MessageStore {

    private final JdbcClient jdbc;

    public JdbcMessageStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String read() {
        return jdbc.sql("SELECT message FROM greeting WHERE id = 1")
                .query(String.class)
                .single();
    }

    @Override
    public String location() {
        return "H2 in-memory database, table GREETING, row id=1";
    }
}
