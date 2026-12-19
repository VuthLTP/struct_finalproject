package com.transit.metrics;

import com.transit.model.Time;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Q1 : le record d'attente, mis à jour en parallèle, ne doit jamais rater la plus grande valeur. */
class LongestWaitTest {

    private static final int THREADS = 8;
    private static final int UPDATES_PER_THREAD = 100_000;
    private static final long RECORD_TICKS = 999_999;
    /** Le thread 0 enregistre le record très tôt, pendant que les autres threads écrivent encore. */
    private static final int RECORD_AT = 1_000;

    @Test
    void theLongestWaitIsZeroBeforeAnyBoarding() {
        assertEquals(0, new Metrics().longestWaitMinutes());
    }

    /**
     * Les attentes ordinaires croissent (0, 1, 2…) : chaque thread bat sans cesse le record, donc les écritures
     * concurrentes sont nombreuses. Avec « si plus grand, alors remplacer » en deux opérations, un thread qui a lu
     * l'ancien record peut écraser 999 999 par une valeur plus petite.
     */
    @Test
    void theRecordSurvivesConcurrentBoardings() throws Exception {
        Metrics metrics = new Metrics();
        CountDownLatch startGate = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            for (int t = 0; t < THREADS; t++) {
                int thread = t;
                pool.submit(() -> {
                    startGate.await();
                    for (int i = 0; i < UPDATES_PER_THREAD; i++) {
                        boolean theRecordBoarding = thread == 0 && i == RECORD_AT;
                        metrics.recordBoarding(theRecordBoarding ? RECORD_TICKS : i);
                    }
                    return null;
                });
            }
            startGate.countDown();
        } // close() attend la fin de toutes les tâches

        assertEquals(Time.ticksToMinutes(RECORD_TICKS), metrics.longestWaitMinutes(), 1e-9);
        assertEquals((long) THREADS * UPDATES_PER_THREAD, metrics.boarded());
    }
}
