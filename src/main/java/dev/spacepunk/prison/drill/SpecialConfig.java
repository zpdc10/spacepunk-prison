package dev.spacepunk.prison.drill;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

/** special-drills.yml: drill parts, special drill designs, quirks and flaws. Immutable after load. */
public final class SpecialConfig {
    public static final SpecialConfig EMPTY = new SpecialConfig();

    public final int hangarSize;
    public final int quirksPerBuild;
    public final double flawChance;
    public final double retuneTokenShare;
    public final double dismantleShare;
    public final boolean useItemModels;
    public final boolean broadcastBuilds;
    public final Map<String, Double> sources;
    public final Map<String, Tier> tiers;
    public final Map<String, PartDef> parts;
    public final Map<String, Effect> sharedQuirks;
    public final Map<String, Effect> flaws;
    public final Map<String, Design> designs;

    public record Tier(String id, String name, String color, boolean broadcast) {}

    public record PartDef(String id, String name, Tier tier, Material material, String source, Set<Integer> decks,
                          String lore, String hint) {
        public String coloredName() { return tier.color() + name + "</" + tier.color().substring(1); }
    }

    /** One trigger condition set (see the yml header). */
    public record When(String on, double chance, int every, double heatAbove, double heatBelow, Set<Integer> decks,
                       Boolean event, Boolean blackSite, Boolean overclocked, Boolean sneaking, Boolean airborne,
                       double depthBelow, int crowded, Boolean alone) {}

    /** What an effect does: type plus numeric params. */
    public record Action(String type, Map<String, Double> params) {
        public double p(String key, double def) { return params.getOrDefault(key, def); }
    }

    /** A signature, quirk or flaw. Either a triggered action (when/do), passive stats, or both. */
    public record Effect(String id, String name, String hint, String text, When when, Action action,
                         Map<String, Double> stats, int revealAfter, boolean flaw) {
        public boolean triggered() { return action != null; }
        public boolean passive() { return action == null; }
    }

    public record Design(String id, String name, String color, Material material, String lore, String frame,
                         int grade, int prestige, Map<String, Integer> parts, Map<String, Integer> scrap, long tokens,
                         Map<String, Double> stats, Effect signature, Map<String, Effect> quirks) {
        public String coloredName() { return "<" + color + ">" + name + "</" + color + ">"; }
        public String firstPart() { return parts.isEmpty() ? null : parts.keySet().iterator().next(); }
    }

    private SpecialConfig() {
        hangarSize = 0; quirksPerBuild = 0; flawChance = 0; retuneTokenShare = 0; dismantleShare = 0;
        useItemModels = false; broadcastBuilds = false;
        sources = Map.of(); tiers = Map.of(); parts = Map.of(); sharedQuirks = Map.of(); flaws = Map.of(); designs = Map.of();
    }

    private SpecialConfig(YamlConfiguration y, Logger log) {
        ConfigurationSection s = y.getConfigurationSection("settings");
        if (s == null) s = y.createSection("settings");
        hangarSize = Math.max(1, s.getInt("hangar-size", 6));
        quirksPerBuild = Math.max(0, s.getInt("quirks-per-build", 2));
        flawChance = s.getDouble("flaw-chance", 0.35);
        retuneTokenShare = s.getDouble("retune-token-share", 0.25);
        dismantleShare = s.getDouble("dismantle-share", 0.5);
        useItemModels = s.getBoolean("use-item-models", true);
        broadcastBuilds = s.getBoolean("broadcast-builds", true);

        Map<String, Double> src = new LinkedHashMap<>();
        ConfigurationSection ss = y.getConfigurationSection("sources");
        if (ss != null) for (String k : ss.getKeys(false)) src.put(k, ss.getDouble(k));
        sources = Collections.unmodifiableMap(src);

        Map<String, Tier> t = new LinkedHashMap<>();
        ConfigurationSection ts = y.getConfigurationSection("tiers");
        if (ts != null) {
            for (String k : ts.getKeys(false)) {
                ConfigurationSection x = ts.getConfigurationSection(k);
                if (x == null) continue;
                t.put(k, new Tier(k, x.getString("name", k), x.getString("color", "<white>"), x.getBoolean("broadcast", false)));
            }
        }
        if (t.isEmpty()) t.put("rare", new Tier("rare", "Rare", "<#5aa0ff>", false));
        tiers = Collections.unmodifiableMap(t);

        Map<String, PartDef> p = new LinkedHashMap<>();
        ConfigurationSection ps = y.getConfigurationSection("parts");
        if (ps != null) {
            for (String id : ps.getKeys(false)) {
                ConfigurationSection x = ps.getConfigurationSection(id);
                if (x == null) continue;
                Tier tier = tiers.getOrDefault(x.getString("tier", "rare"), tiers.values().iterator().next());
                p.put(id, new PartDef(id, x.getString("name", id), tier, material(x.getString("material"), Material.IRON_NUGGET, log),
                        x.getString("source", "mining"), Set.copyOf(x.getIntegerList("decks")), x.getString("lore", ""),
                        x.getString("hint", "")));
            }
        }
        parts = Collections.unmodifiableMap(p);

        sharedQuirks = effects(y.getConfigurationSection("shared-quirks"), false, log);
        flaws = effects(y.getConfigurationSection("flaws"), true, log);

        Map<String, Design> d = new LinkedHashMap<>();
        ConfigurationSection ds = y.getConfigurationSection("designs");
        if (ds != null) {
            for (String id : ds.getKeys(false)) {
                ConfigurationSection x = ds.getConfigurationSection(id);
                if (x == null) continue;
                ConfigurationSection req = x.getConfigurationSection("requires");
                Map<String, Integer> needParts = ints(x.getConfigurationSection("parts"));
                for (String part : needParts.keySet()) {
                    if (!parts.containsKey(part)) log.warning("special-drills.yml: design " + id + " needs unknown part " + part);
                }
                Effect sig = effect("signature", x.getConfigurationSection("signature"), false, log);
                d.put(id, new Design(id, x.getString("name", id), x.getString("color", "#d8d0c0"),
                        material(x.getString("material"), Material.IRON_PICKAXE, log), x.getString("lore", ""),
                        req == null ? null : req.getString("frame"), req == null ? 0 : req.getInt("grade", 0),
                        req == null ? 0 : req.getInt("prestige", 0), needParts, ints(x.getConfigurationSection("scrap")),
                        x.getLong("tokens", 0), doubles(x.getConfigurationSection("stats")), sig,
                        effects(x.getConfigurationSection("quirks"), false, log)));
            }
        }
        designs = Collections.unmodifiableMap(d);
    }

    public static SpecialConfig load(YamlConfiguration yaml, Logger log) { return new SpecialConfig(yaml, log); }

    public Design design(String id) { return id == null ? null : designs.get(id); }

    public PartDef part(String id) { return id == null ? null : parts.get(id); }

    /** A quirk or flaw by id: the design's own, then shared, then flaws. */
    public Effect effect(Design d, String id) {
        if (id == null) return null;
        if (d != null) {
            if (d.signature() != null && d.signature().id().equals(id)) return d.signature();
            Effect e = d.quirks().get(id);
            if (e != null) return e;
        }
        Effect e = sharedQuirks.get(id);
        return e != null ? e : flaws.get(id);
    }

    /** Every quirk a design can roll (own + shared), for the codex count. */
    public List<String> quirkPool(Design d) {
        List<String> out = new ArrayList<>(d.quirks().keySet());
        out.addAll(sharedQuirks.keySet());
        return out;
    }

    // ---- parsing ----

    private static Map<String, Effect> effects(ConfigurationSection s, boolean flaw, Logger log) {
        Map<String, Effect> out = new LinkedHashMap<>();
        if (s == null) return Collections.unmodifiableMap(out);
        for (String id : s.getKeys(false)) {
            Effect e = effect(id, s.getConfigurationSection(id), flaw, log);
            if (e != null) out.put(id, e);
        }
        return Collections.unmodifiableMap(out);
    }

    private static Effect effect(String id, ConfigurationSection x, boolean flaw, Logger log) {
        if (x == null) return null;
        ConfigurationSection w = x.getConfigurationSection("when");
        When when = null;
        if (w != null || x.isConfigurationSection("do")) {
            if (w == null) w = x.createSection("when");
            when = new When(w.getString("on", "block").toLowerCase(Locale.ROOT), w.getDouble("chance", 1.0),
                    w.getInt("every", 0), w.getDouble("heat-above", -1), w.getDouble("heat-below", 2),
                    Set.copyOf(w.getIntegerList("decks")), bool(w, "event"), bool(w, "black-site"), bool(w, "overclocked"),
                    bool(w, "sneaking"), bool(w, "airborne"), w.getDouble("depth-below", -1), w.getInt("crowded", 0),
                    bool(w, "alone"));
        }
        Action action = null;
        ConfigurationSection a = x.getConfigurationSection("do");
        if (a != null) {
            Map<String, Double> params = new LinkedHashMap<>();
            for (String k : a.getKeys(false)) if (!k.equals("type")) params.put(k, a.getDouble(k));
            action = new Action(a.getString("type", "sphere").toLowerCase(Locale.ROOT), params);
        }
        Map<String, Double> stats = doubles(x.getConfigurationSection("stats"));
        if (action == null && stats.isEmpty()) log.warning("special-drills.yml: effect " + id + " does nothing");
        return new Effect(id, x.getString("name", id), x.getString("hint", ""), x.getString("text", ""), when, action,
                stats, x.getInt("reveal-after", 1500), flaw);
    }

    private static Boolean bool(ConfigurationSection s, String key) { return s.contains(key) ? s.getBoolean(key) : null; }

    private static Map<String, Integer> ints(ConfigurationSection s) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (s != null) for (String k : s.getKeys(false)) out.put(k, Math.max(1, s.getInt(k, 1)));
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Double> doubles(ConfigurationSection s) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (s != null) for (String k : s.getKeys(false)) out.put(k, s.getDouble(k, 1.0));
        return Collections.unmodifiableMap(out);
    }

    private static Material material(String name, Material def, Logger log) {
        if (name == null) return def;
        Material m = Material.matchMaterial(name);
        if (m == null || !m.isItem()) {
            log.warning("special-drills.yml: unknown material " + name);
            return def;
        }
        return m;
    }
}
