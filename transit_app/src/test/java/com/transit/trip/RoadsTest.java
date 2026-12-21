package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.graph.ShortestPath.Step;
import com.transit.model.CityMap;
import com.transit.model.Node;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RoadsTest {

    private static final long SEED = 42;
    private static final int RANDOM_TRIPS = 100;

    @Test
    void theRouteGoesFromTheStartToTheDestinationBothIncluded() {
        assertEquals(List.of(4, 2, 1, 0), Roads.bfsRoute(TestMaps.street(), 4, 0));
    }

    @Test
    void theRouteToTheCurrentNodeIsTheNodeAlone() {
        assertEquals(List.of(2), Roads.bfsRoute(TestMaps.street(), 2, 2));
    }

    @Test
    void fastestRouteUsesTheBreadthFirstSearch() {
        CityMap map = TestMaps.cross();

        assertEquals(Roads.bfsRoute(map, 0, 6), Roads.fastestRoute(map, 0, 6));
    }

    @Test
    void anUnreachableDestinationIsReportedInsteadOfLoopingForever() {
        CityMap islands = new CityMap(10, 10,
                List.of(new Node(0, 0, 0, Node.Type.INTERSECTION), new Node(1, 5, 5, Node.Type.INTERSECTION)),
                List.of(), List.of());

        assertThrows(NoSuchElementException.class, () -> Roads.bfsRoute(islands, 0, 1));
    }

    @Test
    void theBreadthFirstRouteIsAsShortAsTheDijkstraRoute() {
        CityMap city = TestMaps.defaultCity();
        Random random = new Random(SEED);

        for (int i = 0; i < RANDOM_TRIPS; i++) {
            int from = random.nextInt(city.nodeCount());
            int to = random.nextInt(city.nodeCount());

            int dijkstraNodes = ShortestPath.find(List.of(from), n -> n == to, n -> oneMinuteSteps(city, n))
                    .orElseThrow().nodes().size();

            assertEquals(dijkstraNodes, Roads.bfsRoute(city, from, to).size(), "trajet " + from + " -> " + to);
        }
    }

    private static List<Step<Integer>> oneMinuteSteps(CityMap map, int node) {
        List<Step<Integer>> steps = new ArrayList<>();
        for (int next : map.neighbors(node)) {
            steps.add(new Step<>(next, 1));
        }
        return steps;
    }
}
