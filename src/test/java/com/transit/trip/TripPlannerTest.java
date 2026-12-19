package com.transit.trip;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Q14 : la route des Uber par parcours en largeur. */
class RoadsTest {

    private static final int RANDOM_ROUTES = 100;
    private static final long SEED = 42;

    @Test
    void theRouteFromTheDeadEndToTheStartOfTheStreetGoesBackThroughTheMiddle() {
        assertEquals(List.of(4, 2, 1, 0), Roads.bfsRoute(TestMaps.street(), 4, 0));
    }

    @Test
    void aRouteToItselfIsJustTheStartingNode() {
        assertEquals(List.of(3), Roads.bfsRoute(TestMaps.street(), 3, 3));
    }

    @Test
    void bfsFindsRoutesAsShortAsDijkstraInTheDefaultCity() {
        CityMap map = TestMaps.defaultCity();
        Random random = new Random(SEED);
        for (int i = 0; i < RANDOM_ROUTES; i++) {
            int from = random.nextInt(map.nodeCount()), to = random.nextInt(map.nodeCount());
            List<Integer> route = Roads.bfsRoute(map, from, to);
            assertEquals(Roads.dijkstraRoute(map, from, to).size(), route.size(), from + " -> " + to);
            assertEquals(from, route.getFirst());
            assertEquals(to, route.getLast());
            for (int k = 1; k < route.size(); k++) {
                assertTrue(map.areAdjacent(route.get(k - 1), route.get(k)), "tronçon inexistant dans " + route);
            }
        }
    }
}
