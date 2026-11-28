package dev.cynicdog.hello;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes table GREETING with plain JDBC, the JDK's own database API.
 * Three SQL statements, nothing generated, nothing hidden.
 */
public final class GreetingRepository {

    private final Database database;

    public GreetingRepository(Database database) {
        this.database = database;
    }

    /** The most recently inserted message. */
    public String latest() {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet row = statement.executeQuery("SELECT message FROM greeting ORDER BY id DESC LIMIT 1")) {
            if (!row.next()) {
                throw new IllegalStateException("Table GREETING is empty; did the migrations run?");
            }
            return row.getString("message");
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed against " + database.url(), e);
        }
    }

    /** Every message, oldest first. */
    public List<String> all() {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT message FROM greeting ORDER BY id")) {
            List<String> messages = new ArrayList<>();
            while (rows.next()) {
                messages.add(rows.getString("message"));
            }
            return messages;
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed against " + database.url(), e);
        }
    }

    /** Stores a new message and returns it normalized. The ? placeholder keeps SQL injection out. */
    public String add(String text) {
        String message = Greetings.normalize(text);
        try (Connection connection = database.connect();
             PreparedStatement insert = connection.prepareStatement("INSERT INTO greeting (message) VALUES (?)")) {
            insert.setString(1, message);
            insert.executeUpdate();
            return message;
        } catch (SQLException e) {
            throw new IllegalStateException("Insert failed against " + database.url(), e);
        }
    }
}
