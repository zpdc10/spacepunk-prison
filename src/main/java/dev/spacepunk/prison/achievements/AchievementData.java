package dev.spacepunk.prison.achievements;

import java.util.LinkedHashMap;
import java.util.Map;

/** Per-player state, JSON under profile module data "achievements". Field names are the JSON keys. */
final class AchievementData {
    /** Achievement id -> unlock time (epoch millis). */
    Map<String, Long> unlocked = new LinkedHashMap<>();
    /** Counter key (see AchievementsConfig.Def#counterKey) -> progress. */
    Map<String, Long> counters = new LinkedHashMap<>();
    /** Highest point milestone already paid. */
    int milestone;

    AchievementData fix() {
        if (unlocked == null) unlocked = new LinkedHashMap<>();
        if (counters == null) counters = new LinkedHashMap<>();
        return this;
    }
}
