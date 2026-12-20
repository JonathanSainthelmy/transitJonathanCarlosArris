package com.transit.map;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CityReport {

    public record LineStops(String line, int stops) {}

    public record LongestLine(String line, int nodes) {}

    public static void print(Path databasePath) throws SQLException {

        String stopsSql = """
            SELECT bln.line, COUNT(*) AS stops
            FROM bus_line_nodes bln
            JOIN nodes n ON n.id = bln.node
            WHERE n.type = 'INTERSECTION'
            GROUP BY bln.line
            ORDER BY stops DESC
            """;

        String longestSql = """
            SELECT line, COUNT(*) AS nodes
            FROM bus_line_nodes
            GROUP BY line
            ORDER BY nodes DESC
            LIMIT 1
            """;

        try (Connection conn = DriverManager.getConnection(
                "jdbc:sqlite:" + databasePath.toAbsolutePath())) {

            List<LineStops> results = new ArrayList<>();

            try (PreparedStatement stmt = conn.prepareStatement(stopsSql);
                 ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    results.add(new LineStops(
                            rs.getString("line"),
                            rs.getInt("stops")
                    ));
                }
            }

            System.out.println("=== Nombre d'arrêts par ligne ===");

            for (LineStops result : results) {
                System.out.println("Ligne " + result.line()
                        + " : " + result.stops() + " arrêts");
            }

            try (PreparedStatement stmt = conn.prepareStatement(longestSql);
                 ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    LongestLine longest = new LongestLine(
                            rs.getString("line"),
                            rs.getInt("nodes")
                    );

                    System.out.println("\n=== Ligne la plus longue ===");
                    System.out.println("Ligne " + longest.line()
                            + " : " + longest.nodes() + " nœuds");
                }
            }
        }
    }
}