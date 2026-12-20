package com.transit.agent;

import com.transit.trip.UberRide;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.List;

/**
 * Les clients qui attendent un Uber pendant ce tick et que personne n'a encore réservés.
 *
 * <p>Reconstruit par le thread du moteur avant la phase parallèle des Uber, puis seulement lu. Plusieurs
 * Uber peuvent voir le même client : {@link Customer#tryClaim()} décide qui l'obtient.
 */
public final class UberRequests {

    private List<Customer> open = List.of();

    // TODO Q6 (★★) : stratégie « premier arrivé, premier servi » avec une file (ArrayDeque) — voir docs/QUESTIONS.md

    private Deque<Customer> fifoQueue = new ConcurrentLinkedDeque<>();

    public void refresh(List<Customer> customers) {
        //List<Customer> requests = new ArrayList<>();
        List<Customer> waitingCustomers = new ArrayList<>();
        for (Customer c : customers) {
            if (c.state() == Customer.State.WAITING && c.currentRide() instanceof UberRide) {
                waitingCustomers.add(c);
            }
        }

        // Plus ancien = waitingSince() plus petit -> placé en tête de file (premier arrivé, premier servi)
        waitingCustomers.sort(Comparator.comparingLong(Customer::waitingSince));

        Deque<Customer> nextQueue = new ConcurrentLinkedDeque<>();
        for (Customer c : waitingCustomers) {
            nextQueue.addLast(c);
        }

        this.open = List.copyOf(waitingCustomers);
        this.fifoQueue = nextQueue;
    }

    public List<Customer> open() {
        return open;
    }

    /** Retourne le client en tête de file sans le retirer, ou {@code null} si la file est vide. */
    public Customer peekFifo() {
        return fifoQueue.peekFirst();
    }

    /** Retire et retourne le client en tête de file, ou {@code null} si la file est vide. */
    public Customer pollFifo() {
        return fifoQueue.pollFirst();
    }
}
