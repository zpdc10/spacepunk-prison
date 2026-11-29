package dev.spacepunk.prison.skills;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

/** skills.yml, parsed once. Immutable after load. */
final class SkillsConfig {
    record Perk(String id, int level, String name, String description, Map<String, Double> stats) {}

    /**
     * One skill. owner is the module that owns the level ("mining", "fishing", "combat") or null when the skills module
     * owns it. xp holds the activity prices (flat numbers), xpTables the per-rarity tables (salvage).
     */
    record Skill(String id, String owner, String name, String color, Material icon, String summary, String levelText,
                 double xpBase, Map<String, Double> xp, Map<String, Map<String, Double>> xpTables,
                 Map<String, Double> perLevel, List<Perk> perks) {
        String colored() { return "<" + color + ">" + name; }
        boolean owned() { return owner == null; }
        double xp(String key, double def) { return xp.getOrDefault(key, def); }
        double table(String table, String key) {
            Map<String, Double> t = xpTables.get(table);
            return t == null ? 0 : t.getOrDefault(key, 0.0);
        }
    }

    record Skin(String name, String model) {}

    record Milestone(int rank, long tokens, String title, Skin skin) {
        String titleId() { return "skills_rank_" + rank; }
        String skinId() { return "skills_skin_rank_" + rank; }
    }

    final int maxLevel;
    final double xpGrowth;
    final int broadcastEvery;
    final List<String> hubWorlds;
    final Map<String, Skill> skills = new LinkedHashMap<>();
    final Map<Integer, Milestone> milestones = new TreeMap<>();

    SkillsConfig(YamlConfiguration y, Logger log) {
        maxLevel = Math.max(2, y.getInt("max-level", 50));
        xpGrowth = Math.max(1.0, y.getDouble("xp-growth", 1.13));
        broadcastEvery = y.getInt("broadcast-every", 10);
        hubWorlds = y.getStringList("hub-worlds").stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();

        ConfigurationSection all = y.getConfigurationSection("skills");
        if (all != null) for (String id : all.getKeys(false)) {
            ConfigurationSection s = all.getConfigurationSection(id);
            if (s == null) continue;
            String owner = s.getString("owner");
            Material icon = Material.matchMaterial(s.getString("icon", "BOOK"));
            if (icon == null || !icon.isItem()) {
                log.warning("[skills] unknown icon for " + id + ", using BOOK");
                icon = Material.BOOK;
            }
            Map<String, Double> xp = new LinkedHashMap<>();
            Map<String, Map<String, Double>> tables = new LinkedHashMap<>();
            ConfigurationSection xs = s.getConfigurationSection("xp");
            if (xs != null) for (String k : xs.getKeys(false)) {
                if (xs.isConfigurationSection(k)) tables.put(k, numbers(xs.getConfigurationSection(k)));
                else xp.put(k, xs.getDouble(k));
            }
            List<Perk> perks = new ArrayList<>();
            ConfigurationSection ps = s.getConfigurationSection("perks");
            if (ps != null) for (String pid : ps.getKeys(false)) {
                ConfigurationSection p = ps.getConfigurationSection(pid);
                if (p == null) continue;
                perks.add(new Perk(pid, Math.max(1, p.getInt("level", 1)), p.getString("name", pid),
                        p.getString("description", ""), numbers(p.getConfigurationSection("stats"))));
            }
            perks.sort((a, b) -> Integer.compare(a.level(), b.level()));
            skills.put(id.toLowerCase(Locale.ROOT), new Skill(id.toLowerCase(Locale.ROOT), owner == null ? null : owner.toLowerCase(Locale.ROOT),
                    s.getString("name", id), s.getString("color", "#c8743a"), icon, s.getString("summary", ""),
                    s.getString("level-text", ""), Math.max(1, s.getDouble("xp-base", 100)), Collections.unmodifiableMap(xp),
                    Collections.unmodifiableMap(tables), numbers(s.getConfigurationSection("per-level")), List.copyOf(perks)));
        }

        ConfigurationSection ms = y.getConfigurationSection("station-rank.milestones");
        if (ms != null) for (String k : ms.getKeys(false)) {
            int rank;
            try {
                rank = Integer.parseInt(k.trim());
            } catch (NumberFormatException e) {
                log.warning("[skills] station-rank milestone '" + k + "' is not a number");
                continue;
            }
            ConfigurationSection m = ms.getConfigurationSection(k);
            if (m == null) continue;
            String title = m.getString("title");
            Skin skin = null;
            ConfigurationSection sk = m.getConfigurationSection("skin");
            if (sk != null && sk.getString("model") != null) skin = new Skin(sk.getString("name", "Station Rank " + rank), sk.getString("model"));
            milestones.put(rank, new Milestone(rank, Math.max(0, m.getLong("tokens", 0)), title == null || title.isBlank() ? null : title, skin));
        }
    }

    /**
     * Numeric leaves of a section, by full path. Stat names contain dots ("fishing.bite-speed"), which Bukkit reads as
     * nested sections, so the deep keys put them back together.
     */
    static Map<String, Double> numbers(ConfigurationSection s) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (s == null) return Collections.unmodifiableMap(out);
        for (Map.Entry<String, Object> e : s.getValues(true).entrySet()) {
            if (e.getValue() instanceof Number n) out.put(e.getKey(), n.doubleValue());
        }
        return Collections.unmodifiableMap(out);
    }

    Skill skill(String id) { return id == null ? null : skills.get(id.toLowerCase(Locale.ROOT)); }

    /** XP to go from level to level + 1. */
    double xpFor(Skill s, int level) { return s.xpBase() * Math.pow(xpGrowth, Math.max(0, level - 1)); }

    /** Total XP from level 1 to this level. */
    double totalFor(Skill s, int level) {
        double t = 0;
        for (int l = 1; l < level; l++) t += xpFor(s, l);
        return t;
    }
}
