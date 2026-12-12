package dev.spacepunk.prison.workshop;

import java.util.ArrayDeque;
import java.util.UUID;

/** Round-robin simulation on the server thread. A single simulation step is indivisible. */
final class CatchUpQueue {
    interface Step { boolean advance(double seconds, double fraction); }
    private record Job(UUID owner, int total, int index, double dt, Step step) {}
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();

    static double duration(double away, double hours, double efficiency, double speed) {
        return Math.max(0, Math.min(away, hours * 3600)) * efficiency * speed;
    }

    void add(UUID owner, double seconds, Step step) {
        cancel(owner);
        int steps = Math.clamp((long) Math.ceil(seconds / 5), 1, 5000);
        jobs.add(new Job(owner, steps, 0, seconds / steps, step));
    }

    void cancel(UUID owner) { jobs.removeIf(job -> job.owner.equals(owner)); }

    void run(long deadline) {
        while (!jobs.isEmpty() && System.nanoTime() - deadline < 0) {
            Job job = jobs.remove();
            int done = job.index + 1;
            if (job.step.advance(job.dt, (double) done / job.total) && done < job.total)
                jobs.add(new Job(job.owner, job.total, done, job.dt, job.step));
        }
    }
}
