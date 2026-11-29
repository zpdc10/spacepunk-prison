package dev.spacepunk.prison.prestige;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/** Per-player perk state, stored as JSON in moduleData("prestige"). */
final class PerkData {
    /** Perk id -> level bought. */
    Map<String, Integer> perks = new HashMap<>();
    /** Shards spent on the tree since the last respec (refund base). */
    long spent;
    /** Prestige levels whose milestone has been claimed. */
    TreeSet<Integer> milestones = new TreeSet<>();
    /** Epoch millis of the last respec. */
    long lastRespec;
    /** Highest prestige a Head Start was paid for (so admin re-sets don't pay twice). */
    int headStartPaid;

    void normalize() {
        if (perks == null) perks = new HashMap<>();
        if (milestones == null) milestones = new TreeSet<>();
        perks.values().removeIf(v -> v == null || v <= 0);
    }

    int level(String perk) { return perks.getOrDefault(perk, 0); }
}
