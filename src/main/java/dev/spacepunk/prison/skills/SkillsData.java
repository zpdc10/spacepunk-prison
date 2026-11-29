package dev.spacepunk.prison.skills;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Per-player skills state, stored as JSON in moduleData("skills"). Never reset (prestige keeps skills). */
final class SkillsData {
    static final class Track {
        int level = 1;
        /** XP into the current level. */
        double xp;
        double totalXp;
    }

    /** Skills this module owns (engineering, agility...), by id. Mining, fishing and combat live in their modules. */
    Map<String, Track> tracks = new LinkedHashMap<>();
    /** Station Rank milestones already paid. */
    Set<Integer> ranksClaimed = new LinkedHashSet<>();
    /** Highest Station Rank reached (for the "rank up" message and the objective). */
    int bestRank;

    void normalize() {
        if (tracks == null) tracks = new LinkedHashMap<>();
        if (ranksClaimed == null) ranksClaimed = new LinkedHashSet<>();
        for (Track t : tracks.values()) if (t.level < 1) t.level = 1;
    }

    Track track(String skill) { return tracks.computeIfAbsent(skill, k -> new Track()); }
}
