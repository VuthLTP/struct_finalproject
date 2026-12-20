package com.transit.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.transit.model.CityMap;
import com.transit.model.TestMaps;

public class BusArretStopTest {
    // Test agent pour TESTS.md
    // Le but de ce test est de valider que des arrets sont les arrets et que des points de route ne sont pas des arrets.
    @Test
    void busPointRoutePasArret() {
        CityMap map = TestMaps.street();
        //  0 ---- 1 ---- 2 ---- 3      (0, 2, 3 : arrêts ; 1 : point de route) - Similaire au Q5
        //                |
        //                4
        Bus bus = new Bus("5A", map.busLines().getFirst(), map, 40, 0);
        assertTrue(bus.isAtStop()); // Doit etre vrai

        long tick = 0;
        while (bus.currentNode() != 1) {
            bus.update(++tick);
        } 

        assertEquals(1, bus.currentNode()); // Valeur doit etre egale
        assertFalse(bus.isAtStop()); // Doit etre faux
    }
}
