package com.transit.engine;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

import com.transit.agent.Customer;
import com.transit.agent.Uber;
import com.transit.model.CityMap;

public final class Q12_Dispatcher {
     
    public record Pairing (Uber uber, Customer customer, double distance) {

    }
    public static void dispatch(List<Uber> ubers, List<Customer> waiting, CityMap map) {
        PriorityQueue<Pairing> pairs = new PriorityQueue<>(Comparator.comparingDouble(Pairing :: distance)); 
        for (Uber u : ubers) {
            if (u.isFree()) {
                for (Customer c : waiting) {
                    double d = map.node(u.currentNode()).distanceTo(map.node(c.currentRide().from()));
                    pairs.add(new Pairing(u,c,d));
                }
            }
        }

        Set<Uber> assignedUbers = new HashSet<>();
        Set<Customer> assignedCustomers = new HashSet<>();

        while (!pairs.isEmpty()) {
            Pairing p = pairs.poll();
              if (assignedUbers.contains(p.uber()) || assignedCustomers.contains(p.customer())) {
                continue;
              }
              if (p.customer().tryClaim()) {
                p.uber().assign(p.customer());
                assignedUbers.add(p.uber());
                assignedCustomers.add(p.customer());
              }
        }
    }
}
