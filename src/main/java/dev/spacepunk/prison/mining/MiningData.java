package dev.spacepunk.prison.mining;

import java.util.LinkedHashMap;
import java.util.Map;

/** Per-player mining state, stored as JSON in moduleData("mining"). Survives prestige. */
final class MiningData {
    int level = 1;
    /** XP into the current level (fractional: area blocks give part of a point). */
    double xp;
    double totalXp;
    /** Blocks broken per material key (e.g. "copper_ore"), for the ore collections. */
    Map<String, Long> collected = new LinkedHashMap<>();
    /** Collection tiers already paid per material key. */
    Map<String, Integer> tierClaimed = new LinkedHashMap<>();
    /** Fractional collection progress from Geologist, per material key. */
    Map<String, Double> carry = new LinkedHashMap<>();
    long eventsJoined;
    long dronesScrapped;
    long valvesSealed;
    long cratesOpened;
    long surgesRidden;

    void normalize() {
        if (level < 1) level = 1;
        if (collected == null) collected = new LinkedHashMap<>();
        if (tierClaimed == null) tierClaimed = new LinkedHashMap<>();
        if (carry == null) carry = new LinkedHashMap<>();
    }
}
