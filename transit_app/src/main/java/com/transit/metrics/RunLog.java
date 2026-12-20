
package com.transit.metrics;

import com.transit.engine.Snapshot;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

public final class RunLog {

    private RunLog() {
    }

    public static void save(Path dbFile, long seed, Snapshot snapshot) {
        String createTable = """
                CREATE TABLE IF NOT EXISTS run_stats (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    saved_at TEXT NOT NULL,
                    seed INTEGER NOT NULL,
                    simulated_minutes INTEGER NOT NULL,
                    delivered INTEGER NOT NULL,
                    average_wait REAL NOT NULL,
                    revenue_cents INTEGER NOT NULL
                )
                """;

        String insert = """
                INSERT INTO run_stats (
                    saved_at,
                    seed,
                    simulated_minutes,
                    delivered,
                    average_wait,
                    revenue_cents
                ) VALUES (?, ?, ?, ?, ?, ?)
                """;

        Snapshot.Stats stats = snapshot.stats();

        long revenue = stats.busRevenueCents() + stats.uberRevenueCents();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile)) {

            try (Statement statement = conn.createStatement()) {
                statement.execute(createTable);
            }

            try (PreparedStatement statement = conn.prepareStatement(insert)) {
                statement.setString(1, LocalDateTime.now().toString());
                statement.setLong(2, seed);
                statement.setLong(3, snapshot.simulatedMinutes());
                statement.setLong(4, stats.delivered());
                statement.setDouble(5, stats.averageWaitMinutes());
                statement.setLong(6, revenue);

                statement.executeUpdate();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Erreur pendant l'enregistrement de la séance", e
            );
        }
    }
}
