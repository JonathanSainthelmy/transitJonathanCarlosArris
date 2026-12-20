package com.transit.map;

import com.transit.model.Edge;
import com.transit.settings.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Les intersections et les routes qui les relient, avant le découpage en tronçons.
 *
 * @param intersections positions des intersections ; l'indice d'une intersection est son identifiant
 * @param roads         routes non orientées entre indices d'intersections
 */
record RoadLayout(List<Point> intersections, List<Edge> roads) {

    /** Aucune intersection plus près que ça du bord de la carte. */
    static final double MARGIN = 150;
    /** Points tirés au hasard par l'échantillonneur ; assez pour remplir même la ville la plus dense permise. */
    static final int SAMPLING_ATTEMPTS = 30_000;

    record Point(double x, double y) {
        double distanceTo(Point o) {
            return Math.hypot(x - o.x, y - o.y);
        }
    }

    // TODO Q15 (★★★) : second mode de génération : une ville en damier (tableau 2D) — voir docs/QUESTIONS.md
    static RoadLayout generate(Settings.City city, Random rng) {
        return switch (city.roadLayout()) {
            case "organique" -> {
                List<Point> intersections = sampleIntersections(city, rng);
                yield new RoadLayout(intersections, gabrielGraph(intersections));
            }
            case "damier" -> generateGrid(city, rng);
            default -> throw new IllegalArgumentException(
                    "Type de route inconnu : " + city.roadLayout()
            );
        };
    }
    static RoadLayout generateGrid(Settings.City city, Random rng) {
        double spacing = city.intersectionSpacing();

        int columns = (int) Math.floor(
                (city.width() - 2 * MARGIN) / spacing
        ) + 1;

        int rows = (int) Math.floor(
                (city.height() - 2 * MARGIN) / spacing
        ) + 1;

        double jitter = Math.min(6, spacing * 0.1);

        int[][] grid = new int[rows][columns];
        List<Point> intersections = new ArrayList<>();
        List<Edge> roads = new ArrayList<>();

        // Créer les intersections
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                double x = MARGIN + c * spacing
                        + (rng.nextDouble() * 2 - 1) * jitter;

                double y = MARGIN + r * spacing
                        + (rng.nextDouble() * 2 - 1) * jitter;

                x = Math.max(MARGIN, Math.min(city.width() - MARGIN, x));
                y = Math.max(MARGIN, Math.min(city.height() - MARGIN, y));

                grid[r][c] = intersections.size();
                intersections.add(new Point(x, y));
            }
        }

        // Relier chaque intersection à droite et en dessous
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                int current = grid[r][c];

                if (c + 1 < columns) {
                    roads.add(new Edge(current, grid[r][c + 1]));
                }

                if (r + 1 < rows) {
                    roads.add(new Edge(current, grid[r + 1][c]));
                }
            }
        }

        return new RoadLayout(intersections, roads);
    }

    /**
     * Échantillonnage de Poisson par « lancer de fléchettes » : on garde un point au hasard seulement s'il est loin de tous les autres.
     */
    static List<Point> sampleIntersections(Settings.City city, Random rng) {
        List<Point> points = new ArrayList<>();
        double minX = MARGIN, maxX = city.width() - MARGIN;
        double minY = MARGIN, maxY = city.height() - MARGIN;
        for (int attempt = 0; attempt < SAMPLING_ATTEMPTS; attempt++) {
            Point candidate = new Point(minX + rng.nextDouble() * (maxX - minX), minY + rng.nextDouble() * (maxY - minY));
            if (points.stream().allMatch(p -> p.distanceTo(candidate) >= city.intersectionSpacing())) {
                points.add(candidate);
            }
        }
        return points;
    }

    /**
     * La route (i, j) existe si et seulement si aucun autre point n'est dans le cercle de diamètre [i, j].
     * Le résultat est planaire et contient l'arbre couvrant minimal, donc il est connexe.
     */
    static List<Edge> gabrielGraph(List<Point> points) {
        List<Edge> roads = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            for (int j = i + 1; j < points.size(); j++) {
                if (circleIsEmpty(points, i, j)) {
                    roads.add(new Edge(i, j));
                }
            }
        }
        return roads;
    }

    /** Test de Gabriel : aucun autre point dans le cercle de diamètre [i, j]. */
    private static boolean circleIsEmpty(List<Point> points, int i, int j) {
        Point p = points.get(i), q = points.get(j);
        Point center = new Point((p.x() + q.x()) / 2, (p.y() + q.y()) / 2);
        double radius = p.distanceTo(q) / 2;
        for (int k = 0; k < points.size(); k++) {
            if (k != i && k != j && points.get(k).distanceTo(center) < radius) {
                return false;
            }
        }
        return true;
    }
}
