package com.transit.trip;

import com.transit.graph.ShortestPath;
import com.transit.model.CityMap;
import com.transit.trip.BusNetwork.Boarding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Planifie les trajets des clients.
 *
 * <p>En bus : Dijkstra sur le {@link BusNetwork}, puis les arrêts consécutifs sur une même ligne sont
 * regroupés en {@link BusRide} : une par ligne empruntée.
 *
 * <p>Les trajets déjà calculés sont mémorisés (cache, question Q7). Ce cache n'est pas thread-safe :
 * {@link #planByBus} n'est appelé que par {@code CustomerSpawner}, sur le seul thread du moteur
 * (phase de bilan de {@code Simulation.tick}).
 */
public final class TripPlanner {

    private final CityMap map;
    private final BusNetwork graph;
    /** Trajets déjà calculés : une paire d'arrêts n'est cherchée avec Dijkstra qu'une seule fois. */
    private final Map<StopPair, List<BusRide>> cache = new HashMap<>();

    /**
     * La clé du cache : un trajet d'un arrêt à un autre, dans ce sens (A → B n'est pas B → A).
     * Un {@code record} fournit {@code equals} et {@code hashCode} sur ses deux champs, ce qu'un
     * {@code int[]} ne fait pas (il compare les adresses).
     */
    private record StopPair(int origin, int destination) {
    }

    /**
     * @param transferMinutes attente estimée à une correspondance, qui fait coûter du temps aux changements de ligne
     */
    public TripPlanner(CityMap map, int transferMinutes) {
        this.map = map;
        this.graph = new BusNetwork(map, transferMinutes);
    }

    // FAIT Q7 (★★) : mémoriser les itinéraires déjà calculés (cache HashMap) — voir docs/QUESTIONS.md
    /**
     * @return les courses en bus les plus rapides de {@code origin} à {@code destination} (deux arrêts), ou
     *         une liste vide si c'est le même arrêt, si ce ne sont pas des arrêts, ou s'ils ne sont pas reliés.
     *         La liste est immuable ; un second appel avec la même paire renvoie la liste mémorisée.
     */
    public List<BusRide> planByBus(int origin, int destination) {
        if (origin == destination || !map.isStop(origin) || !map.isStop(destination)) {
            return List.of();
        }
        return cache.computeIfAbsent(new StopPair(origin, destination),
                pair -> searchByBus(pair.origin(), pair.destination()));
    }

    /** Lance Dijkstra sur le réseau de bus ; une liste vide si les deux arrêts ne sont pas reliés. */
    private List<BusRide> searchByBus(int origin, int destination) {
        return ShortestPath.find(graph.boardingsAt(origin), b -> b.stop() == destination, graph::steps)
                .map(path -> List.copyOf(toRides(path.nodes())))
                .orElse(List.of());
    }

    /**
     * Une nouvelle course commence à chaque changement de ligne (une correspondance se fait toujours à un seul arrêt).
     */
    private static List<BusRide> toRides(List<Boarding> path) {
        List<BusRide> rides = new ArrayList<>();
        Boarding rideStart = path.getFirst();
        for (int i = 1; i < path.size(); i++) {
            Boarding previous = path.get(i - 1), current = path.get(i);
            if (current.line() != previous.line()) {
                rides.add(new BusRide(previous.line(), rideStart.stop(), previous.stop()));
                rideStart = current;
            }
        }
        rides.add(new BusRide(path.getLast().line(), rideStart.stop(), path.getLast().stop()));
        return rides;
    }
}
