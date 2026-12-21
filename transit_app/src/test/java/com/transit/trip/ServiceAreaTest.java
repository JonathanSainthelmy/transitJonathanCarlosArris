package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.Node;
import com.transit.model.TestMaps;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceAreaTest {

    @Test
    void distancesAreCountedInRoadSectionsFromTheStart() {
        int[] distances = ServiceArea.distancesFrom(TestMaps.street(), 0);

        assertArrayEquals(new int[]{0, 1, 2, 3, 3}, distances);
    }

    @Test
    void aNodeThatCannotBeReachedKeepsTheUnreachedDistance() {
        CityMap islands = new CityMap(10, 10,
                List.of(new Node(0, 0, 0, Node.Type.INTERSECTION), new Node(1, 5, 5, Node.Type.INTERSECTION)),
                List.of(), List.of());

        int[] distances = ServiceArea.distancesFrom(islands, 0);

        assertArrayEquals(new int[]{0, ServiceArea.UNREACHED}, distances);
    }

    @Test
    void theBusiestStopIsTheOneServedByTheMostLines() {
        assertEquals(2, ServiceArea.busiestStop(TestMaps.cross()));
    }

    @Test
    void aZoneOfZeroMinutesContainsOnlyTheStartingStop() {
        Optional<ServiceArea.Zone> zone = ServiceArea.aroundBusiestStop(TestMaps.cross(), 0);

        assertEquals(new ServiceArea.Zone(2, 0, 1), zone.orElseThrow());
    }

    @Test
    void aZoneCountsIntersectionsButNotRoadPoints() {
        // À 1 tronçon de l'arrêt 2 : les intersections 3, 4 et 5 (et 2 lui-même) ; le point de route 1 ne compte pas.
        Optional<ServiceArea.Zone> zone = ServiceArea.aroundBusiestStop(TestMaps.cross(), 1);

        assertEquals(4, zone.orElseThrow().intersections());
    }

    @Test
    void aMapWithoutAnyStopHasNoZone() {
        CityMap noLines = new CityMap(10, 10,
                List.of(new Node(0, 0, 0, Node.Type.INTERSECTION)), List.of(), List.of());

        assertEquals(-1, ServiceArea.busiestStop(noLines));
        assertTrue(ServiceArea.aroundBusiestStop(noLines, 10).isEmpty());
    }
}
