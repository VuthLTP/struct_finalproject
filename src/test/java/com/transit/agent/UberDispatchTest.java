package com.transit.agent;

import com.transit.metrics.Metrics;
import com.transit.model.CityMap;
import com.transit.model.TestMaps;
import com.transit.trip.Fares;
import com.transit.trip.UberRide;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Non-régression : la stratégie de répartition des Uber ({@code fifo} / {@code nearest}) doit
 * vraiment être appliquée, et la file FIFO doit rester correcte quand plusieurs Uber la vident en même temps.
 */
class UberDispatchTest {

    private static final Fares FARES = new Fares(350, 300, 60);

    /**
     * Rue : 0 --- 1 --- 2 --- 3. L'Uber est au nœud 3. Le client le plus ancien attend loin (nœud 0),
     * un client plus récent attend tout près (nœud 2).
     */
    private record Scene(Uber uber, Customer oldestButFar, Customer newestButNear) {
    }

    private static Scene scene(String strategy) {
        CityMap map = TestMaps.street();
        BusStops stops = new BusStops();
        Metrics metrics = new Metrics();
        Customer far = new Customer(1, List.of(new UberRide(0, 3)), 0, stops, metrics, FARES);
        Customer near = new Customer(2, List.of(new UberRide(2, 3)), 50, stops, metrics, FARES);
        UberRequests requests = new UberRequests();
        requests.refresh(List.of(near, far));
        Uber uber = new Uber("U", map, 3, new Random(1), requests, strategy);
        uber.update(60);
        return new Scene(uber, far, near);
    }

    @Test
    void fifoServesTheOldestWaitingCustomerEvenIfAnotherIsCloser() {
        Scene s = scene("fifo");

        assertEquals(Customer.State.ASSIGNED, s.oldestButFar().state());
        assertEquals(Customer.State.WAITING, s.newestButNear().state());
    }

    /** Cas limite : l'autre stratégie n'a pas changé, elle choisit toujours le client le plus proche. */
    @Test
    void nearestStillServesTheClosestCustomer() {
        Scene s = scene("nearest");

        assertEquals(Customer.State.ASSIGNED, s.newestButNear().state());
        assertEquals(Customer.State.WAITING, s.oldestButFar().state());
    }

    /** Plusieurs Uber vident la file en même temps : chaque client ne doit sortir qu'une seule fois. */
    @Test
    void fifoQueueGivesEachCustomerToExactlyOneThread() throws Exception {
        int count = 100_000;
        int threads = 8;
        BusStops stops = new BusStops();
        Metrics metrics = new Metrics();
        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            customers.add(new Customer(i, List.of(new UberRide(0, 3)), i, stops, metrics, FARES));
        }
        UberRequests requests = new UberRequests();
        requests.refresh(customers);

        Set<Integer> seen = ConcurrentHashMap.newKeySet();
        AtomicInteger duplicates = new AtomicInteger();
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int t = 0; t < threads; t++) {
                pool.submit(() -> {
                    startGate.await();
                    Customer c;
                    while ((c = requests.pollFifo()) != null) {
                        if (!seen.add(c.id())) {
                            duplicates.incrementAndGet();
                        }
                    }
                    return null;
                });
            }
            startGate.countDown();
        }

        assertEquals(0, duplicates.get(), "clients sortis de la file plus d'une fois");
        assertEquals(count, seen.size(), "clients perdus par la file");
    }
}