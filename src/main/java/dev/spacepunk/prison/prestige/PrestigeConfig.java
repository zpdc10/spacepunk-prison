package dev.spacepunk.prison.prestige;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

/** Parsed prestige.yml: perk tree, milestones, respec and Black Site hazards. */
final class PrestigeConfig {

    record Branch(String id, String name, Material icon, int slot, String blurb) {}

    record PerkDef(String id, String branch, String name, Material icon, int slot, String description, String stat,
                   double perLevel, String format, int maxLevel, double cost, double growth, int prestige,
                   Map<String, Integer> requires) {
        /** Shards for buying level (1-based). */
        long costOf(int level) {
            return Math.max(1, Math.round(cost * Math.pow(growth, Math.max(0, level - 1))));
        }

        /** Shards to buy every level. */
        long totalCost() {
            long t = 0;
            for (int l = 1; l <= maxLevel; l++) t += costOf(l);
            return t;
        }
    }

    record Skin(String id, String name, String rarity) {}

    record Milestone(int prestige, String title, Skin skin, long shards, Map<String, Double> stats) {
        String titleId() { return "prestige_title_p" + prestige; }
    }

    record HazardLevel(int darknessEvery, int fatigue, int slowness) {}

    final Map<String, Branch> branches = new LinkedHashMap<>();
    final Map<String, PerkDef> perks = new LinkedHashMap<>();
    final Map<String, Double> caps = new LinkedHashMap<>();
    final TreeMap<Integer, Milestone> milestones = new TreeMap<>();
    final Map<Integer, HazardLevel> hazards = new TreeMap<>();
    double motherlodeMultiplier = 10;
    double respecRefund = 0.8;
    double respecCooldownHours = 24;
    int hazardCheckSeconds = 2;
    int darknessSeconds = 4;
    String enterMessage = "";

    static PrestigeConfig load(File file, Logger log) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        PrestigeConfig c = new PrestigeConfig();

        ConfigurationSection bs = y.getConfigurationSection("branches");
        if (bs != null) for (String id : bs.getKeys(false)) {
            ConfigurationSection b = bs.getConfigurationSection(id);
            if (b == null) continue;
            c.branches.put(id, new Branch(id, b.getString("name", id), material(b.getString("icon"), Material.PAPER, log),
                    b.getInt("slot", 22), b.getString("blurb", "")));
        }

        ConfigurationSection ps = y.getConfigurationSection("perks");
        if (ps != null) for (String id : ps.getKeys(false)) {
            ConfigurationSection p = ps.getConfigurationSection(id);
            if (p == null) continue;
            String branch = p.getString("branch", "");
            if (!c.branches.containsKey(branch)) {
                log.warning("[prestige] perk " + id + " has unknown branch '" + branch + "', skipped");
                continue;
            }
            Map<String, Integer> req = new LinkedHashMap<>();
            ConfigurationSection rs = p.getConfigurationSection("requires");
            if (rs != null) for (String r : rs.getKeys(false)) req.put(r, Math.max(1, rs.getInt(r, 1)));
            c.perks.put(id, new PerkDef(id, branch, p.getString("name", id), material(p.getString("icon"), Material.PAPER, log),
                    p.getInt("slot", 10), p.getString("description", ""), p.getString("stat", ""),
                    p.getDouble("per-level", 0), p.getString("format", "percent").toLowerCase(Locale.ROOT),
                    Math.max(1, p.getInt("max-level", 1)), Math.max(1, p.getDouble("cost", 10)),
                    Math.max(1.0, p.getDouble("growth", 1.3)), Math.max(0, p.getInt("prestige", 0)),
                    Collections.unmodifiableMap(req)));
        }
        for (PerkDef d : c.perks.values()) {
            for (String r : d.requires().keySet()) {
                if (!c.perks.containsKey(r)) log.warning("[prestige] perk " + d.id() + " requires unknown perk " + r);
            }
        }

        ConfigurationSection cs = y.getConfigurationSection("caps");
        if (cs != null) for (String k : cs.getKeys(false)) c.caps.put(k, cs.getDouble(k));
        c.motherlodeMultiplier = Math.max(1, y.getDouble("motherlode-multiplier", 10));
        c.respecRefund = Math.clamp(y.getDouble("respec.refund", 0.8), 0.0, 1.0);
        c.respecCooldownHours = Math.max(0, y.getDouble("respec.cooldown-hours", 24));

        ConfigurationSection ms = y.getConfigurationSection("milestones");
        if (ms != null) for (String key : ms.getKeys(false)) {
            int prestige;
            try {
                prestige = Integer.parseInt(key);
            } catch (NumberFormatException e) {
                log.warning("[prestige] milestone key '" + key + "' is not a number, skipped");
                continue;
            }
            ConfigurationSection m = ms.getConfigurationSection(key);
            if (m == null) continue;
            Skin skin = null;
            ConfigurationSection sk = m.getConfigurationSection("skin");
            if (sk != null) skin = new Skin("prestige_skin_p" + prestige, sk.getString("name", "Prestige " + prestige + " Drill"),
                    sk.getString("rarity", "epic"));
            Map<String, Double> stats = new LinkedHashMap<>();
            ConfigurationSection ss = m.getConfigurationSection("stats");
            if (ss != null) for (String s : ss.getKeys(false)) stats.put(s, ss.getDouble(s));
            c.milestones.put(prestige, new Milestone(prestige, m.getString("title"), skin, Math.max(0, m.getLong("shards", 0)),
                    Collections.unmodifiableMap(stats)));
        }

        c.hazardCheckSeconds = Math.max(1, y.getInt("black-sites.check-seconds", 2));
        c.darknessSeconds = Math.max(1, y.getInt("black-sites.darkness-seconds", 4));
        c.enterMessage = y.getString("black-sites.enter-message", "");
        ConfigurationSection hs = y.getConfigurationSection("black-sites.levels");
        if (hs != null) for (String key : hs.getKeys(false)) {
            ConfigurationSection h = hs.getConfigurationSection(key);
            if (h == null) continue;
            try {
                c.hazards.put(Integer.parseInt(key), new HazardLevel(Math.max(0, h.getInt("darkness-every", 0)),
                        Math.max(0, h.getInt("fatigue", 0)), Math.max(0, h.getInt("slowness", 0))));
            } catch (NumberFormatException ignored) {
                log.warning("[prestige] hazard level '" + key + "' is not a number");
            }
        }
        return c;
    }

    List<PerkDef> perksOf(String branch) {
        return perks.values().stream().filter(p -> p.branch().equals(branch)).toList();
    }

    /** Hazard effects for an effective level (0 = none). Levels above the highest configured use the highest. */
    HazardLevel hazard(int level) {
        if (level <= 0 || hazards.isEmpty()) return null;
        HazardLevel h = null;
        for (Map.Entry<Integer, HazardLevel> e : hazards.entrySet()) if (e.getKey() <= level) h = e.getValue();
        return h;
    }

    private static Material material(String name, Material fallback, Logger log) {
        if (name == null) return fallback;
        Material m = Material.matchMaterial(name);
        if (m == null || !m.isItem()) {
            log.warning("[prestige] unknown icon '" + name + "', using " + fallback);
            return fallback;
        }
        return m;
    }
}
