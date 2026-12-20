package com.transit.map;

import com.transit.map.RoadLayout.Point;
import com.transit.model.Edge;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Teste la règle de Gabriel de {@link RoadLayout#gabrielGraph} sur de très petits ensembles de points
 * dessinés à la main, où l'on sait exactement quelles routes doivent exister.
 */
class RoadLayoutTest {

    /**
     * <pre>
     *            2 (5, 1)
     *
     *   0 ------------------- 1
     *  (0, 0)               (10, 0)
     * </pre>
     * Le point 2 est dans le cercle de diamètre [0, 1] : la route directe 0-1 ne doit pas exister.
     * Les routes 0-2 et 1-2 existent, car leurs cercles ne contiennent aucun autre point.
     */
    @Test
    void aPointInsideTheCircleBlocksTheDirectRoad() {
        List<Point> points = List.of(new Point(0, 0), new Point(10, 0), new Point(5, 1));

        List<Edge> roads = RoadLayout.gabrielGraph(points);

        assertFalse(roads.contains(new Edge(0, 1)), "la route 0-1 traverse le cercle où se trouve le point 2");
        assertEquals(Set.of(new Edge(0, 2), new Edge(1, 2)), Set.copyOf(roads));
    }

    /** Cas limite : avec seulement deux points, aucun autre point ne peut bloquer la route. */
    @Test
    void twoPointsAreAlwaysConnected() {
        List<Point> points = List.of(new Point(0, 0), new Point(100, 50));

        assertEquals(List.of(new Edge(0, 1)), RoadLayout.gabrielGraph(points));
    }
}