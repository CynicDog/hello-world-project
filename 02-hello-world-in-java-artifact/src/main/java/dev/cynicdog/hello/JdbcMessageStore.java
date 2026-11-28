package dev.cynicdog.hello;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * store = h2: the message is a row in table GREETING.
 * On construction it runs schema.sql (CREATE TABLE) and data.sql (INSERT) with plain JDBC,
 * the JDK's own database API. The database lives in memory and dies with the process.
 */
public final class JdbcMessageStore implements MessageStore {

    private final String jdbcUrl;

    public JdbcMessageStore(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        runScript("schema.sql");
        runScript("data.sql");
    }

    @Override
    public String read() {
        try (Connection connection = DriverManager.getConnection(jdbcUrl);
             PreparedStatement select = connection.prepareStatement("SELECT message FROM greeting WHERE id = ?")) {
            select.setInt(1, 1);
            try (ResultSet row = select.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalStateException("No greeting with id=1 in the database");
                }
                return row.getString("message");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database query failed", e);
        }
    }

    @Override
    public String location() {
        return "H2 in-memory database, table GREETING, row id=1";
    }

    private void runScript(String resource) {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource);
             Connection connection = DriverManager.getConnection(jdbcUrl);
             Statement statement = connection.createStatement()) {
            if (in == null) {
                throw new IllegalArgumentException(resource + " not found on the classpath");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (String command : sql.split(";")) {
                if (!command.isBlank()) {
                    statement.execute(command);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not run " + resource, e);
        }
    }
}
