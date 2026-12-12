package dev.spacepunk.prison.data;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Retain the failed batch, coalesce later revisions, and never let a reconnect read past a failure. */
final class CheckpointWriter {
    private final java.util.concurrent.ScheduledThreadPoolExecutor io = new java.util.concurrent.ScheduledThreadPoolExecutor(1, r -> {
        Thread t = new Thread(r, "spacepunk-storage");
        t.setDaemon(true);
        return t;
    });
    private final ProfileStorage storage;
    private final Logger log;
    private final Map<UUID, ProfileStorage.Snapshot> profiles = new LinkedHashMap<>();
    private final Map<String, String> documents = new LinkedHashMap<>();
    private final Map<Long, String> trades = new LinkedHashMap<>();
    private ProfileStorage.Batch failed;
    private int failures;
    private boolean scheduled;
    private java.util.concurrent.ScheduledFuture<?> retry;
    private volatile boolean closing;

    CheckpointWriter(ProfileStorage storage, Logger log) {
        io.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        this.storage = storage;
        this.log = log;
    }

    synchronized void enqueue(ProfileStorage.Batch batch) {
        profiles.putAll(batch.profiles());
        documents.putAll(batch.documents());
        trades.putAll(batch.trades());
        if (!scheduled) {
            scheduled = true;
            io.execute(this::drain);
        }
    }

    void load(Runnable read, Runnable unavailable) {
        io.execute(() -> {
            drain();
            if (failed == null) read.run();
            else unavailable.run();
        });
    }

    private synchronized ProfileStorage.Batch next() {
        if (failed != null) return failed;
        if (profiles.isEmpty() && documents.isEmpty() && trades.isEmpty()) {
            scheduled = false;
            return null;
        }
        var batch = new ProfileStorage.Batch(UUID.randomUUID(), Map.copyOf(profiles),
                Map.copyOf(documents), Map.copyOf(trades));
        profiles.clear();
        documents.clear();
        trades.clear();
        return batch;
    }

    private void drain() {
        if (retry != null) {
            retry.cancel(false);
            retry = null;
        }
        while ((failed = next()) != null) {
            try {
                storage.commit(failed);
                failed = null;
                if (failures > 0) log.info("SQLite checkpoint recovered after " + failures + " failures");
                failures = 0;
            } catch (Exception e) {
                failures++;
                log.log(Level.SEVERE, "SQLite checkpoint " + failed.tx() + " failed, attempt " + failures, e);
                synchronized (this) {
                    if (!closing) retry = io.schedule(() -> { if (!closing) drain(); }, 1L << Math.min(5, failures - 1), TimeUnit.SECONDS);
                }
                return;
            }
        }
    }

    void close() {
        synchronized (this) { closing = true; }
        io.execute(() -> {
            try {
                for (int i = 0; i < 3; i++) {
                    drain();
                    if (failed == null) break;
                    Thread.sleep(250L << i);
                }
                if (failed != null) log.severe("Shutdown with unsaved transaction " + failed.tx());
                storage.close();
            } catch (Exception e) {
                log.log(Level.SEVERE, "Storage shutdown failed", e);
            }
        });
        io.shutdown();
        try {
            if (!io.awaitTermination(45, TimeUnit.SECONDS)) log.severe("Storage shutdown timed out");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
