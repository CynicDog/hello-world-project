package dev.cynicdog.hello;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * HELLO_STORE=h2: the message is a row in table GREETING. The constructor runs schema.sql
 * and data.sql with plain JDBC; the database lives in memory and dies with the process.
 */
public final class JdbcMessageStore implements MessageStore {

    private final String jdbcUrl;

    public JdbcMessageStore(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        execute(script("schema.sql") + script("data.sql"));
    }

    @Override
    public String read() {
        try (Connection c = DriverManager.getConnection(jdbcUrl);
             ResultSet row = c.createStatement().executeQuery("SELECT message FROM greeting WHERE id = 1")) {
            if (!row.next()) throw new IllegalStateException("No greeting with id=1");
            return row.getString("message");
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed", e);
        }
    }

    @Override
    public String location() {
        return "H2 in-memory database, table GREETING, row id=1";
    }

    private void execute(String sql) {
        try (Connection c = DriverManager.getConnection(jdbcUrl); Statement s = c.createStatement()) {
            for (String command : sql.split(";")) {
                if (!command.isBlank()) s.execute(command);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialise the database", e);
        }
    }

    private static String script(String resource) {
        try (InputStream in = JdbcMessageStore.class.getClassLoader().getResourceAsStream(resource)) {
            return new String(in.readAllBytes());
        } catch (Exception e) {
            throw new IllegalArgumentException("Cannot read " + resource, e);
        }
    }
}
