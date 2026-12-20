package com.transit.trip;

import com.transit.map.MapGenerator;
import com.transit.model.CityMap;
import com.transit.settings.Settings;

import java.util.List;
import java.util.Random;

public class Q7Benchmark {

    public static void main(String[] args) {

        Settings settings = Settings.defaults();

        CityMap map = MapGenerator.generate(
                settings.city(), settings.seed());

        TripPlanner planner = new TripPlanner(
                map, settings.customers().transferMinutes());

        List<Integer> stops = map.intersectionIds()
                .stream()
                .filter(map::isStop)
                .toList();

        Random random = new Random(42);

        int[][] pairs = new int[10_000][2];

        for (int i = 0; i < pairs.length; i++) {

            int origin = stops.get(
                    random.nextInt(stops.size()));

            int destination;

            do {
                destination = stops.get(
                        random.nextInt(stops.size()));
            } while (origin == destination);

            pairs[i][0] = origin;
            pairs[i][1] = destination;
        }

        long start = System.nanoTime();

        for (int[] pair : pairs) {
            planner.planByBus(pair[0], pair[1]);
        }

        long end = System.nanoTime();

        System.out.println("Temps pour 10 000 appels : "
                + (end - start) / 1_000_000.0 + " ms");
    }
}