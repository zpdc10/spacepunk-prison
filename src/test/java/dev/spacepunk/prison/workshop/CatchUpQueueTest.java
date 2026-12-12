package dev.spacepunk.prison.workshop;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CatchUpQueueTest {
    @Test void offlineTimeUsesCapEfficiencyAndSpeed() {
        assertEquals(7200, CatchUpQueue.duration(28800, 4, 0.5, 1));
        assertEquals(1800, CatchUpQueue.duration(1800, 4, 0.5, 2));
        assertEquals(0, CatchUpQueue.duration(-60, 4, 0.5, 1));
    }

    @Test void eightHoursRemainBoundedAndReachTheFinalTimestamp() {
        var queue = new CatchUpQueue();
        double[] totals = new double[3];
        queue.add(UUID.randomUUID(), 28800, (seconds, progress) -> {
            totals[0] += seconds;
            totals[1]++;
            totals[2] = progress;
            return true;
        });
        queue.run(System.nanoTime() - 1);
        assertEquals(0, totals[0]);
        queue.run(System.nanoTime() + 1_000_000_000);
        assertEquals(28800, totals[0], 0.00001);
        assertEquals(5000, totals[1]);
        assertEquals(1, totals[2]);
    }

    @Test void cancelledJobsStopAndConcurrentPlayersAlternate() {
        var queue = new CatchUpQueue();
        var old = UUID.randomUUID();
        var order = new StringBuilder();
        queue.add(old, 10, (dt, p) -> { fail("disconnected"); return true; });
        queue.cancel(old);
        queue.add(UUID.randomUUID(), 10, (dt, p) -> { order.append("A"); return true; });
        queue.add(UUID.randomUUID(), 10, (dt, p) -> { order.append("B"); return true; });
        queue.run(System.nanoTime() + 1_000_000_000);
        assertEquals("ABAB", order.toString());
    }
}
