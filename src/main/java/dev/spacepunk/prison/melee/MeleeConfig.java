package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.api.ScrapService;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** melee.yml, parsed once. Immutable; reload builds a new one. */
final class MeleeConfig {
    /** A scrap part requirement: amount of a part id at least this good. */
    record PartNeed(String partId, int amount, ScrapService.State state) {}

    /** Credits (grade 1), Tokens and scrap parts. */
    record Cost(long credits, long tokens, List<PartNeed> parts, int prestige) {
        static final Cost NONE = new Cost(0, 0, List.of(), 0);
    }

    /** A trait or ability: its type plus its numbers. */
    record Effect(String type, Map<String, Double> num) {
        double d(String key, double def) { return num.getOrDefault(key, def); }
        static final Effect NONE = new Effect("none", Map.of());
    }

    record WeaponDef(String id, String name, String lore, String source, double damage, double speed, double pveBonus,
                     double costScale, Cost armory, Effect trait, Effect ability) {
        boolean armoryCraftable() { return armory != null; }
    }

    /** A hidden quirk or flaw: stat -> value (see melee.yml). */
    record QuirkDef(String id, String name, String lore, double weight, boolean flaw, Map<String, Double> stats) {
        double mult(String stat) { return stats.getOrDefault(stat, 1.0); }
        double add(String stat) { return stats.getOrDefault(stat, 0.0); }
    }

    /** Changes whenever melee.yml changes, so held weapons know to rebuild their look. */
    final int stamp;
    final boolean itemModels, allowSweep;
    final Material baseMaterial;
    final double fullCharge, abilityPveMult, priceGrowth;
    final int hitMemorySeconds;
    final int maxMark;
    final double markPvp, markPve, markTrait, markCooldown;
    final Map<Integer, Cost> markCosts = new LinkedHashMap<>();
    final Cost retune;
    final int revealHits;
    final double flawChance, critDamage;
    final Map<String, QuirkDef> quirks = new LinkedHashMap<>();
    final Map<String, QuirkDef> flaws = new LinkedHashMap<>();
    final Map<String, WeaponDef> weapons = new LinkedHashMap<>();

    private MeleeConfig(YamlConfiguration y, Logger log) {
        stamp = y.saveToString().hashCode();
        itemModels = y.getBoolean("item-models", true);
        allowSweep = y.getBoolean("allow-sweep", false);
        Material m = Material.matchMaterial(y.getString("base-material", "IRON_SWORD"));
        if (m == null || !m.isItem()) {
            log.warning("[melee] unknown base-material, using IRON_SWORD");
            m = Material.IRON_SWORD;
        }
        baseMaterial = m;
        fullCharge = y.getDouble("full-charge", 0.9);
        hitMemorySeconds = Math.max(1, y.getInt("hit-memory-seconds", 8));
        abilityPveMult = Math.max(0, y.getDouble("ability-pve-mult", 4.0));
        priceGrowth = Math.max(1.0, y.getDouble("price-grade-growth", 1.21));

        maxMark = Math.max(1, y.getInt("marks.max", 5));
        markPvp = y.getDouble("marks.pvp-damage", 0.05);
        markPve = y.getDouble("marks.pve-bonus", 0.35);
        markTrait = y.getDouble("marks.trait", 0.10);
        markCooldown = y.getDouble("marks.cooldown", 0.05);
        ConfigurationSection mc = y.getConfigurationSection("marks.costs");
        if (mc != null) for (String k : mc.getKeys(false)) {
            try {
                markCosts.put(Integer.parseInt(k), cost(mc.getConfigurationSection(k), log));
            } catch (NumberFormatException e) {
                log.warning("[melee] marks.costs key " + k + " is not a number");
            }
        }
        retune = cost(y.getConfigurationSection("retune"), log);

        revealHits = Math.max(1, y.getInt("quirks.reveal-hits", 40));
        flawChance = Math.max(0, Math.min(1, y.getDouble("quirks.flaw-chance", 0.25)));
        critDamage = y.getDouble("quirks.crit-damage", 0.4);
        quirks(y.getConfigurationSection("quirks.pool"), false, quirks);
        quirks(y.getConfigurationSection("quirks.flaws"), true, flaws);

        ConfigurationSection ws = y.getConfigurationSection("weapons");
        if (ws != null) for (String id : ws.getKeys(false)) {
            ConfigurationSection c = ws.getConfigurationSection(id);
            if (c == null) continue;
            String source = c.getString("source", "armory").toLowerCase(Locale.ROOT);
            Cost armory = c.isConfigurationSection("armory") ? cost(c.getConfigurationSection("armory"), log) : null;
            weapons.put(id, new WeaponDef(id, c.getString("name", id), c.getString("lore", ""), source,
                    Math.max(1, c.getDouble("damage", 4)), Math.max(0.2, c.getDouble("speed", 1.6)),
                    Math.max(0, c.getDouble("pve-bonus", 0)), Math.max(0, c.getDouble("cost-scale", 1)), armory,
                    effect(c.getConfigurationSection("trait")), effect(c.getConfigurationSection("ability"))));
        }
    }

    private static void quirks(ConfigurationSection s, boolean flaw, Map<String, QuirkDef> into) {
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection c = s.getConfigurationSection(id);
            if (c == null) continue;
            Map<String, Double> stats = new LinkedHashMap<>();
            ConfigurationSection st = c.getConfigurationSection("stats");
            if (st != null) for (String k : st.getKeys(false)) stats.put(k.toLowerCase(Locale.ROOT), st.getDouble(k));
            into.put(id, new QuirkDef(id, c.getString("name", id), c.getString("lore", ""),
                    Math.max(0, c.getDouble("weight", 1)), flaw, Collections.unmodifiableMap(stats)));
        }
    }

    private static Effect effect(ConfigurationSection s) {
        if (s == null) return Effect.NONE;
        Map<String, Double> num = new LinkedHashMap<>();
        for (String k : s.getKeys(false)) if (s.isDouble(k) || s.isInt(k) || s.isLong(k)) num.put(k, s.getDouble(k));
        return new Effect(s.getString("type", "none").toLowerCase(Locale.ROOT), Collections.unmodifiableMap(num));
    }

    private static Cost cost(ConfigurationSection s, Logger log) {
        if (s == null) return Cost.NONE;
        List<PartNeed> parts = new java.util.ArrayList<>();
        ConfigurationSection ps = s.getConfigurationSection("parts");
        if (ps != null) for (String part : ps.getKeys(false)) {
            String[] v = ps.getString(part, "1 working").trim().split("\\s+");
            int amount;
            try {
                amount = Math.max(1, Integer.parseInt(v[0]));
            } catch (NumberFormatException e) {
                log.warning("[melee] bad part amount for " + part + ": " + ps.getString(part));
                amount = 1;
            }
            parts.add(new PartNeed(part, amount, ScrapService.State.parse(v.length > 1 ? v[1] : "working")));
        }
        return new Cost(Math.max(0, s.getLong("credits", 0)), Math.max(0, s.getLong("tokens", 0)), List.copyOf(parts),
                Math.max(0, s.getInt("prestige", 0)));
    }

    static MeleeConfig load(File file, Logger log) {
        return new MeleeConfig(YamlConfiguration.loadConfiguration(file), log);
    }
}
