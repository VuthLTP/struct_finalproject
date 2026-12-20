package com.transit.engine;

import com.transit.agent.Bus;
import com.transit.agent.Customer;
import com.transit.agent.CustomerView;
import com.transit.agent.Uber;
import com.transit.agent.VehicleView;
import com.transit.metrics.Metrics;
import com.transit.model.Time;
import com.transit.trip.BusRide;
import com.transit.trip.UberRide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * État immuable du monde, publié par le moteur après chaque tick.
 * L'interface ne lit que des snapshots : elle ne voit donc jamais un monde à moitié mis à jour.
 *
 * @param waiting          les clients qui attendent un bus ou un Uber
 * @param waitingByLine    nombre de clients en attente par ligne de bus
 * @param publishedAtNanos {@link System#nanoTime()} au moment de la publication
 * @param tickPeriodNanos  durée actuelle d'un tick (plus courte en avance rapide)
 */
public record Snapshot(long tick, List<VehicleView> vehicles, List<CustomerView> waiting,
                       Map<Integer, Integer> waitingByLine ,Stats stats, List<Event> recentEvents,
                       long publishedAtNanos, long tickPeriodNanos) {

    public Snapshot {
        vehicles = List.copyOf(vehicles);
        waiting = List.copyOf(waiting);
        waitingByLine = Map.copyOf(waitingByLine);
        recentEvents = List.copyOf(recentEvents);
    }

    /** Prend la photo du monde à la fin d'un tick. Thread du moteur seulement. */
    static Snapshot capture(long tick, List<Bus> buses, List<Uber> ubers, List<Customer> customers,
                            Metrics metrics, List<Event> recenEvents,long tickPeriodNanos) {
        List<VehicleView> vehicles = new ArrayList<>(buses.size() + ubers.size());
        buses.forEach(b -> vehicles.add(b.view()));
        ubers.forEach(u -> vehicles.add(u.view()));

        // TODO Q2 (★) : compter les clients en attente par ligne (Map<Integer, Integer>) — voir docs/QUESTIONS.md

        List<CustomerView> waiting = new ArrayList<>();
        Map<Integer, Integer> waitingByLineCount = new HashMap<>();                             //Q2
        long inTransit = 0;

        for (Customer c : customers) {
            if (c.isWaiting()) {
                CustomerView customerView = view(c);                                            //Q2
                waiting.add(customerView);

                if (customerView.mode() == CustomerView.Mode.BUS && customerView.line() > 0) {  //Q2
                    waitingByLineCount.merge(customerView.line(), 1, Integer::sum);             //Q2
                }                                                                               //Q2

            } else if (c.state() == Customer.State.IN_TRANSIT) {
                inTransit++;
            }
        }

        Map<Integer, Integer> waitingByLine = Map.copyOf(waitingByLineCount);                   //Q2

        // Q3 : taux d'occupation moyen des bus et bus le plus chargé, en un seul parcours des véhicules
        long totalPassengers = 0;                                                               //Q3
        long totalSeats = 0;                                                                    //Q3
        int fullBuses = 0;
        VehicleView busiestBus = null;                                                          //Q3
        for (VehicleView v : vehicles) {                                                        //Q3
            if (v.kind() != VehicleView.Kind.BUS) {                                             //Q3
                continue; // on ne compte pas les Uber
            }
            totalPassengers += v.passengers();                                                  //Q3
            totalSeats += v.capacity();                                                         //Q3
            if (v.isFull()) {
                fullBuses++;
            }
            // Le plus chargé = le plus grand taux passagers / places. On compare
            // a/b > c/d par a*d > c*b : pas de division, donc ni division entière ni division par zéro.
            if (busiestBus == null
                    || (long) v.passengers() * busiestBus.capacity() > (long) busiestBus.passengers() * v.capacity()) { //Q3
                busiestBus = v;                                                                 //Q3
            }
        }
        // (double) avant la division : sinon long / long est une division entière (souvent 0).
        double averageOccupancy = totalSeats == 0 ? 0.0 : (double) totalPassengers / totalSeats; //Q3

        Stats stats = new Stats(metrics.spawned(), customers.size() - inTransit, inTransit, metrics.delivered(),
                metrics.transfers(), metrics.averageWaitMinutes(), metrics.averageTripMinutes(), fullBuses,
                metrics.busFares(), metrics.busRevenueCents(), metrics.uberFares(), metrics.uberRevenueCents(),
                metrics.averageTripPriceCents(), metrics.longestWaitMinutes(),
                averageOccupancy, busiestBus, metrics.gaveUp());                                                  //Q3

        return new Snapshot(tick, vehicles, waiting, waitingByLine, stats, recenEvents, 
            System.nanoTime(), tickPeriodNanos);
    }

    private static CustomerView view(Customer c) {
        return switch (c.currentRide()) {
            case BusRide ride -> new CustomerView(c.id(), ride.from(), CustomerView.Mode.BUS, ride.line(), c.waitingSince());
            case UberRide ride -> new CustomerView(c.id(), ride.from(), CustomerView.Mode.UBER, 0, c.waitingSince());
        };
    }

    public long simulatedMinutes() {
        return tick / Time.TICKS_PER_SIM_MINUTE;
    }

    /**
     * Les chiffres du tableau de bord à la fin du tick. Les durées sont en minutes simulées.
     *
     * @param averageOccupancy taux d'occupation moyen des bus, entre 0 et 1 (somme des passagers ÷ somme des places)
     * @param busiestBus       le bus le plus chargé (plus grand taux passagers / places), ou null s'il n'y a aucun bus
     */
    public record Stats(long spawned, long waiting, long inTransit, long delivered, long transfers,
                        double averageWaitMinutes, double averageTripMinutes, int fullBuses,
                        long busFares, long busRevenueCents, long uberFares, long uberRevenueCents,
                        double averageTripPriceCents, double longestWaitMinutes,
                        double averageOccupancy, VehicleView busiestBus, long gaveUp) {
    }
}
