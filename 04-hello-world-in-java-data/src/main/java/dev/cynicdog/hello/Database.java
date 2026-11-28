package dev.cynicdog.hello;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

/**
 * Where the database is, and how to get it into shape.
 *
 * {@link #migrate()} runs the SQL files in src/main/resources/db/migration in version order
 * (V1__..., V2__...) and records each one in table flyway_schema_history, so every file runs
 * exactly once no matter how often the application starts.
 */
public final class Database {

    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database from(Config config) {
        return new Database(config.get("db.url"), config.get("db.user"), config.get("db.password"));
    }

    /** Applies pending migrations; returns how many were applied this time. */
    public int migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(url, user, password)
                .locations("classpath:db/migration")
                .load();
        MigrateResult result = flyway.migrate();
        return result.migrationsExecuted;
    }

    /**
     * One fresh connection per call. Fine for a demo; a busy service would keep a pool of
     * open connections (HikariCP is the usual library) because connecting is the slow part.
     */
    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public String url() {
        return url;
    }
}
