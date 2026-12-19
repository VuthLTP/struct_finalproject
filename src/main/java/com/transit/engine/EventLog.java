package com.transit.engine;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public final class EventLog {
    
    private static final int MAX_PERCENT = 10;

    private final ConcurrentLinkedQueue<Event> queue = new ConcurrentLinkedQueue<>();
    // Confinée exclusivement au thread du moteur (pas de synchronized requis)
    private final ArrayDeque<Event> recent = new ArrayDeque<>(MAX_PERCENT);

    public void publish(Event event) {
        queue.offer(event);
    }

    /** Appelée uniquement dans la phase de bilan du moteur (thread simulation-engine). */
    public List<Event> drain() {
        Event e;
        while ((e = queue.poll()) != null) {
            recent.addFirst(e);
            if (recent.size() > MAX_PERCENT) {
                recent.removeLast();
            }
        }
        return List.copyOf(recent);
    }
}
