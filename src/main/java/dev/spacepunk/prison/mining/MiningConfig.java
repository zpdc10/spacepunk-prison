package dev.spacepunk.prison.mining;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** mining.yml, parsed once. Immutable after load. */
final class MiningConfig {
    record Perk(String id, int level, String name, String description, ConfigurationSection params) {
        double d(String key, double def) { return params == null ? def : params.getDouble(key, def); }
        int i(String key, int def) { return params == null ? def : params.getInt(key, def); }
    }

    /** One mine event type's section; numbers are read by the event itself. */
    record EventType(String id, double weight, String name, String color, ConfigurationSection params) {
        String colored() { return color + name; }
        double d(String key, double def) { return params.getDouble(key, def); }
        int i(String key, int def) { return params.getInt(key, def); }
        long[] range(String key, long min, long max) {
            List<Integer> l = params.getIntegerList(key);
            if (l.size() >= 2) return new long[]{l.get(0), l.get(1)};
            if (l.size() == 1) return new long[]{l.get(0), l.get(0)};
            return new long[]{min, max};
        }
    }

    static final String[] EVENT_IDS = {"ore_surge", "gas_leak", "cave_in", "patrol_drone"};

    // level
    final int maxLevel;
    final double xpBase, xpGrowth, xpHand, xpArea, xpGradeGrowth, sellPerLevel;
    final int broadcastEvery;
    final Map<String, Perk> perks = new LinkedHashMap<>();

    // collections
    final List<Long> tiers = new ArrayList<>();
    final List<Long> tierXp = new ArrayList<>();
    final List<Long> tierTokens = new ArrayList<>();
    final double sellPerTier;

    // events
    final boolean eventsEnabled;
    final int checkSeconds, cooldownSeconds;
    final double chancePerCheck;
    final long participationXp;
    final Map<String, EventType> events = new LinkedHashMap<>();

    MiningConfig(YamlConfiguration y) {
        maxLevel = Math.max(1, y.getInt("level.max", 50));
        xpBase = Math.max(1, y.getDouble("level.xp-base", 200));
        xpGrowth = Math.max(1, y.getDouble("level.xp-growth", 1.13));
        xpHand = y.getDouble("level.xp-hand-block", 1.0);
        xpArea = y.getDouble("level.xp-area-block", 0.2);
        xpGradeGrowth = Math.max(1, y.getDouble("level.xp-grade-growth", 1.04));
        sellPerLevel = y.getDouble("level.sell-bonus-per-level", 0.004);
        broadcastEvery = y.getInt("level.broadcast-every", 10);

        ConfigurationSection ps = y.getConfigurationSection("perks");
        if (ps != null) {
            for (String id : ps.getKeys(false)) {
                ConfigurationSection s = ps.getConfigurationSection(id);
                if (s == null) continue;
                perks.put(id, new Perk(id, s.getInt("level", 1), s.getString("name", id),
                        s.getString("description", ""), s));
            }
        }

        for (Object o : y.getList("collections.tiers", List.of())) tiers.add(asLong(o));
        for (Object o : y.getList("collections.xp", List.of())) tierXp.add(asLong(o));
        for (Object o : y.getList("collections.tokens", List.of())) tierTokens.add(asLong(o));
        sellPerTier = y.getDouble("collections.sell-bonus-per-tier", 0.02);

        eventsEnabled = y.getBoolean("events.enabled", true);
        checkSeconds = Math.max(10, y.getInt("events.check-seconds", 60));
        chancePerCheck = y.getDouble("events.chance-per-check", 0.15);
        cooldownSeconds = Math.max(0, y.getInt("events.cooldown-seconds", 300));
        participationXp = y.getLong("events.participation-xp", 100);
        for (String id : EVENT_IDS) {
            ConfigurationSection s = y.getConfigurationSection("events." + id);
            if (s == null) s = new YamlConfiguration();
            events.put(id, new EventType(id, Math.max(0, s.getDouble("weight", 25)), s.getString("name", id),
                    s.getString("color", "<yellow>"), s));
        }
    }

    private static long asLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** XP to go from level to level + 1. */
    long xpFor(int level) {
        return Math.round(xpBase * Math.pow(xpGrowth, Math.max(0, level - 1)));
    }

    Perk perk(String id) { return perks.get(id); }

    /** True if this level has unlocked the perk (a perk missing from config is off). */
    boolean has(int level, String perkId) {
        Perk p = perks.get(perkId);
        return p != null && level >= p.level();
    }

    /** Collection tier for a block count (0 = none yet). */
    int tier(long count) {
        int t = 0;
        for (long need : tiers) {
            if (count >= need) t++;
            else break;
        }
        return t;
    }

    /** Count needed for the next tier, or -1 when complete. */
    long nextTier(long count) {
        for (long need : tiers) if (count < need) return need;
        return -1;
    }

    long at(List<Long> list, int index) { return index >= 0 && index < list.size() ? list.get(index) : 0; }
}
