package dev.spacepunk.prison.combat;

import java.util.HashMap;
import java.util.Map;

/** Per-player combat state, stored as JSON in PlayerProfile.moduleData("combat"). Gson fills the fields. */
final class CombatData {
    /** Combat XP toward the next level, and the level itself (starts at 1). */
    long xp;
    int level = 1;
    long totalXp;

    /** Bounty experience per threat family (levels come from bounties.level-xp). */
    Map<String, Long> bountyXp = new HashMap<>();

    /** Active bounty, or null. */
    Bounty bounty;

    /** Lifetime stats. */
    long kills, eliteKills, bossKills, bountiesDone, raidsCleared, knockouts;
    Map<String, Long> killsByMob = new HashMap<>();
    Map<String, Long> bossKillsById = new HashMap<>();
    /** Best raid clear time in seconds per tier id. */
    Map<String, Integer> bestRaid = new HashMap<>();
    /** One-time recipes already claimed (free starter weapon). */
    Map<String, Boolean> claimed = new HashMap<>();

    static final class Bounty {
        String family;
        int tier;
        long progress;
        /** True once the target has been summoned (the hunt itself is in memory only). */
        boolean summoned;
        long startedAt;
    }

    long bountyXp(String family) { return bountyXp.getOrDefault(family, 0L); }

    void fix() {
        if (bountyXp == null) bountyXp = new HashMap<>();
        if (killsByMob == null) killsByMob = new HashMap<>();
        if (bossKillsById == null) bossKillsById = new HashMap<>();
        if (bestRaid == null) bestRaid = new HashMap<>();
        if (claimed == null) claimed = new HashMap<>();
        if (level < 1) level = 1;
    }
}
