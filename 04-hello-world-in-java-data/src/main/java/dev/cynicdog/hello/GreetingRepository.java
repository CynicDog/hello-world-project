package dev.cynicdog.hello;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;

/** Table GREETING in PostgreSQL, read and written with plain JDBC (java.sql). Three SQL statements, nothing generated. */
public record GreetingRepository(String url, String user, String password) {

    public GreetingRepository(Config config) {
        this(config.get("db.url"), config.get("db.user"), config.get("db.password"));
    }

    /** Runs db/migration/V*.sql in order, each exactly once (recorded in flyway_schema_history); returns how many ran now. */
    public int migrate() {
        return Flyway.configure().dataSource(url, user, password).load().migrate().migrationsExecuted;
    }

    /** The most recently inserted message. */
    public String latest() {
        List<String> rows = query("SELECT message FROM greeting ORDER BY id DESC LIMIT 1");
        if (rows.isEmpty()) throw new IllegalStateException("Table GREETING is empty; did the migrations run?");
        return rows.getFirst();
    }

    /** Every message, oldest first. */
    public List<String> all() {
        return query("SELECT message FROM greeting ORDER BY id");
    }

    /** Trims and stores a new message; blank or over-long text is refused. The ? placeholder keeps SQL injection out. */
    public String add(String text) {
        String message = text == null ? "" : text.strip();
        if (message.isEmpty() || message.length() > 255) throw new IllegalArgumentException("A greeting must be 1 to 255 characters");
        try (Connection c = connect(); PreparedStatement insert = c.prepareStatement("INSERT INTO greeting (message) VALUES (?)")) {
            insert.setString(1, message);
            insert.executeUpdate();
            return message;
        } catch (SQLException e) {
            throw new IllegalStateException("Insert failed against " + url, e);
        }
    }

    private List<String> query(String sql) {
        try (Connection c = connect(); ResultSet rows = c.createStatement().executeQuery(sql)) {
            List<String> messages = new ArrayList<>();
            while (rows.next()) messages.add(rows.getString("message"));
            return messages;
        } catch (SQLException e) {
            throw new IllegalStateException("Query failed against " + url, e);
        }
    }

    /** One fresh connection per call: fine for a demo; a busy service keeps a pool (HikariCP) because connecting is the slow part. */
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}
