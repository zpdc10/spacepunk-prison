package dev.spacepunk.prison.drones;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Parsed drones.yml. Immutable; a reload builds a new one. */
final class DronesConfig {
    record Mark(int cap, long shards, long tokens) {}

    record DroneDef(String id, String name, String description, String stat, double perLevel, String favored,
                    long tokens, long shards, int minGrade, double baseInterval, double minInterval, int radius) {
        String model() { return "drone/" + id; }
    }

    final boolean useItemModels;
    final double baseXp, growth;
    final List<Mark> marks = new ArrayList<>();
    final Map<String, Double> xp = new HashMap<>();
    final Set<String> siphonReasons;
    final int updateTicks;
    final float scale;
    final Map<String, DroneDef> drones = new LinkedHashMap<>();

    DronesConfig(YamlConfiguration y) {
        useItemModels = y.getBoolean("use-item-models", true);
        baseXp = Math.max(1, y.getDouble("levels.base-xp", 150));
        growth = Math.max(1.0, y.getDouble("levels.growth", 1.06));
        for (Map<?, ?> m : y.getMapList("marks")) {
            marks.add(new Mark(num(m.get("cap"), 25).intValue(), num(m.get("shards"), 0).longValue(), num(m.get("tokens"), 0).longValue()));
        }
        if (marks.isEmpty()) marks.add(new Mark(100, 0, 0));
        ConfigurationSection xs = y.getConfigurationSection("xp");
        if (xs != null) for (String k : xs.getKeys(false)) xp.put(k.toLowerCase(Locale.ROOT), xs.getDouble(k));
        siphonReasons = new HashSet<>(y.getStringList("siphon-reasons"));
        updateTicks = Math.max(1, y.getInt("follow.update-ticks", 2));
        scale = (float) y.getDouble("follow.scale", 0.55);
        ConfigurationSection ds = y.getConfigurationSection("drones");
        if (ds != null) {
            for (String id : ds.getKeys(false)) {
                ConfigurationSection c = ds.getConfigurationSection(id);
                if (c == null) continue;
                drones.put(id, new DroneDef(id, c.getString("name", id), c.getString("description", ""),
                        c.getString("stat", "sell").toLowerCase(Locale.ROOT), c.getDouble("per-level", 0.002),
                        c.getString("favored", "").toLowerCase(Locale.ROOT), c.getLong("tokens", 0), c.getLong("shards", 0),
                        c.getInt("min-grade", 0), c.getDouble("base-interval", 10), c.getDouble("min-interval", 3),
                        c.getInt("radius", 4)));
            }
        }
    }

    private static Number num(Object o, Number def) { return o instanceof Number n ? n : def; }

    int maxMark() { return marks.size(); }

    /** Level cap at a mark (1-based). */
    int cap(int mark) { return marks.get(Math.max(0, Math.min(marks.size(), mark) - 1)).cap(); }

    /** XP to go from this level to the next. */
    double xpFor(int level) { return baseXp * Math.pow(growth, Math.max(0, level - 1)); }
}
