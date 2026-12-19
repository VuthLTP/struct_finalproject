package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.graph.ShortestPath.Step;
import com.transit.model.CityMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Rouler sur le réseau routier (les Uber). Chaque tronçon coûte une minute simulée.
 */
public final class Roads {

    /** Marque d'un nœud que le parcours en largeur n'a pas encore atteint. */
    private static final int NOT_REACHED = -1;

    private Roads() {
    }

    // FAIT Q14 (★★★) : trouver la route par un parcours en largeur (BFS) au lieu de Dijkstra — voir docs/QUESTIONS.md
    /** @return les nœuds de {@code from} à {@code to}, les deux inclus (le réseau est connexe) */
    public static List<Integer> fastestRoute(CityMap map, int from, int to) {
        return bfsRoute(map, from, to);
    }

    /**
     * Un plus court chemin par parcours en largeur (BFS). Tous les tronçons coûtent une minute : le premier
     * chemin qui atteint {@code to} a donc le moins de tronçons possible, sans file de priorité.
     *
     * <p>Chaque nœud retient son prédécesseur (le nœud d'où on l'a atteint) ; ce tableau sert aussi de
     * « déjà visité ». Un nœud est marqué quand on l'<em>ajoute</em> à la file, pour n'y entrer qu'une fois.
     *
     * @return les nœuds de {@code from} à {@code to}, les deux inclus ; {@code [from]} si {@code from == to}
     * @throws NoSuchElementException si {@code to} n'est pas atteignable depuis {@code from}
     */
    public static List<Integer> bfsRoute(CityMap map, int from, int to) {
        int[] predecessor = new int[map.nodeCount()];
        Arrays.fill(predecessor, NOT_REACHED);
        predecessor[from] = from;
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.addLast(from);
        while (!queue.isEmpty() && predecessor[to] == NOT_REACHED) {
            int node = queue.pollFirst();
            for (int next : map.neighbors(node)) {
                if (predecessor[next] == NOT_REACHED) {
                    predecessor[next] = node;
                    queue.addLast(next);
                }
            }
        }
        if (predecessor[to] == NOT_REACHED) {
            throw new NoSuchElementException("Aucune route de " + from + " à " + to);
        }
        return pathTo(predecessor, from, to);
    }

    /** Remonte les prédécesseurs depuis {@code to} jusqu'à {@code from}, puis remet le chemin dans le bon sens. */
    private static List<Integer> pathTo(int[] predecessor, int from, int to) {
        List<Integer> path = new ArrayList<>();
        for (int node = to; node != from; node = predecessor[node]) {
            path.add(node);
        }
        path.add(from);
        Collections.reverse(path);
        return path;
    }

    /**
     * L'ancienne recherche, par Dijkstra. Gardée pour comparer avec {@link #bfsRoute} (tests et mesures) :
     * les deux chemins ont toujours le même nombre de nœuds.
     */
    static List<Integer> dijkstraRoute(CityMap map, int from, int to) {
        return ShortestPath.find(List.of(from), n -> n == to, n -> steps(map, n)).orElseThrow().nodes();
    }

    private static List<Step<Integer>> steps(CityMap map, int node) {
        List<Step<Integer>> steps = new ArrayList<>();
        for (int next : map.neighbors(node)) {
            steps.add(new Step<>(next, 1));
        }
        return steps;
    }
}
