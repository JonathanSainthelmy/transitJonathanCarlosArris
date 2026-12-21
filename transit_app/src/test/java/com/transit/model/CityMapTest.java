package com.transit.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CityMapTest {

    @Test
    void portraitOfAStreetCountsOnlyIntersections() {
        // Intersections 0, 2, 3, 4 avec 1, 3, 1, 1 voisins ; le point de route 1 est ignoré.
        CityMap.Portrait portrait = TestMaps.street().portrait();

        assertEquals(1.5, portrait.averageDegree(), 1e-9);
        assertEquals(2, portrait.mostConnectedId());
        assertEquals(3, portrait.mostConnectedDegree());
        assertEquals(3, portrait.deadEnds());
    }

    @Test
    void portraitOfACrossFindsTheTransferStop() {
        // Intersections 0, 2, 3, 4, 5, 6 avec 1, 4, 1, 2, 1, 1 voisins.
        CityMap.Portrait portrait = TestMaps.cross().portrait();

        assertEquals(10.0 / 6, portrait.averageDegree(), 1e-9);
        assertEquals(2, portrait.mostConnectedId());
        assertEquals(4, portrait.mostConnectedDegree());
        assertEquals(4, portrait.deadEnds());
    }

    @Test
    void portraitOfAMapWithoutIntersectionIsEmptyInsteadOfDividingByZero() {
        CityMap empty = new CityMap(10, 10, List.of(), List.of(), List.of());

        CityMap.Portrait portrait = empty.portrait();

        assertEquals(0.0, portrait.averageDegree());
        assertEquals(-1, portrait.mostConnectedId());
        assertEquals(0, portrait.mostConnectedDegree());
        assertEquals(0, portrait.deadEnds());
    }
}
