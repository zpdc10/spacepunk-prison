package dev.spacepunk.prison.achievements;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Parsed achievements.yml. Immutable; a reload builds a new one. */
final class AchievementsConfig {
    record Category(String id, String name, Material icon) {}

    record Rewards(long tokens, long shards, long scales, long droneXp, String cosmetic) {
        boolean any() { return tokens > 0 || shards > 0 || scales > 0 || droneXp > 0 || cosmetic != null; }
    }

    /**
     * One achievement. Exactly one of objective/stat is set. counterKey groups achievements that count the same thing
     * (same objective, target and mode), so progress is stored once per key.
     */
    record Def(String id, String name, String description, String category, Material icon, int points, boolean hidden,
               String objective, String target, boolean absolute, String stat, long amount, Rewards rewards) {
        String counterKey() { return objective + (target == null ? "" : "|" + target) + (absolute ? "|max" : ""); }
    }

    final int broadcastMinPoints;
    final Map<String, Category> categories = new LinkedHashMap<>();
    final Map<String, Def> achievements = new LinkedHashMap<>();
    final TreeMap<Integer, List<String>> pointRewards = new TreeMap<>();

    AchievementsConfig(YamlConfiguration y) {
        broadcastMinPoints = y.getInt("broadcast-min-points", 50);
        ConfigurationSection cs = y.getConfigurationSection("categories");
        if (cs != null) {
            for (String id : cs.getKeys(false)) {
                Material icon = Material.matchMaterial(cs.getString(id + ".icon", "BOOK"));
                categories.put(id, new Category(id, cs.getString(id + ".name", id), icon == null ? Material.BOOK : icon));
            }
        }
        ConfigurationSection pr = y.getConfigurationSection("point-rewards");
        if (pr != null) {
            for (String k : pr.getKeys(false)) {
                try {
                    List<String> ids = pr.isList(k) ? pr.getStringList(k) : List.of(pr.getString(k, ""));
                    pointRewards.put(Integer.parseInt(k), new ArrayList<>(ids));
                } catch (NumberFormatException ignored) {}
            }
        }
        ConfigurationSection as = y.getConfigurationSection("achievements");
        if (as == null) return;
        for (String id : as.getKeys(false)) {
            ConfigurationSection c = as.getConfigurationSection(id);
            if (c == null) continue;
            String objective = c.getString("objective");
            String stat = c.getString("stat");
            if (objective == null && stat == null) continue;
            String category = c.getString("category", "odd_jobs");
            if (!categories.containsKey(category)) categories.put(category, new Category(category, category, Material.BOOK));
            Material icon = Material.matchMaterial(c.getString("icon", "PAPER"));
            ConfigurationSection r = c.getConfigurationSection("rewards");
            Rewards rewards = r == null ? new Rewards(0, 0, 0, 0, null) : new Rewards(r.getLong("tokens"), r.getLong("shards"),
                    r.getLong("scales"), r.getLong("drone-xp"), r.getString("cosmetic"));
            achievements.put(id, new Def(id, c.getString("name", id), c.getString("description", ""), category,
                    icon == null ? Material.PAPER : icon, Math.max(0, c.getInt("points", 10)), c.getBoolean("hidden", false),
                    objective == null ? null : objective.toLowerCase(Locale.ROOT), c.getString("target"),
                    c.getBoolean("absolute", false), stat == null ? null : stat.toLowerCase(Locale.ROOT),
                    Math.max(1, c.getLong("amount", 1)), rewards));
        }
    }

    int totalPoints() { return achievements.values().stream().mapToInt(Def::points).sum(); }
}
