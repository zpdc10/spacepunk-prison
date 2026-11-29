package dev.spacepunk.prison.combat;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** combat.yml, parsed once. Unknown materials/entities fall back with a warning so a typo never stops the module. */
final class CombatConfig {
    // ---- world
    final String worldName;
    final boolean autoBuild;
    final int baseY, zoneSpacing, raidZ, raidSlotSpacing, raidSlots;
    final String dockName;
    final double valueGrowth;

    // ---- levels
    final int maxLevel;
    final double xpBase, xpGrowth, damagePerLevel, resistPerLevel, maxResist;
    final long levelReward;

    // ---- tokens / knockout / spawning
    final double tokenChance;
    final long tokenMin, tokenMax;
    final int knockoutSlowness;
    final String knockoutMessage;
    final int baseMobs, perPlayer, maxMobs, perCycle, minPlayerDistance, leashPadding;
    final double eliteChance, chipChance;
    final double partZoneBoss, partRaidClear, partBounty;

    final Map<String, FamilyDef> families = new LinkedHashMap<>();
    final Map<String, MobDef> mobs = new LinkedHashMap<>();
    final Map<String, ZoneDef> zones = new LinkedHashMap<>();
    final Map<String, BossDef> bosses = new LinkedHashMap<>();

    // ---- bounties
    final long[] bountyLevelXp;
    final double bountyDamagePerLevel, bountyResistPerLevel;
    final List<BountyTier> bountyTiers = new ArrayList<>();
    final Map<String, List<Loot>> bountyLoot = new LinkedHashMap<>();

    // ---- raid
    final int maxParty, livesBase, livesPerPlayer, raidCountdown, roomSize, bossSize;
    final double raidHpPerPlayer, raidCountPerPlayer;
    final Map<String, Integer> rankTimes = new LinkedHashMap<>();
    final Map<String, Integer> rankRolls = new LinkedHashMap<>();
    final Map<String, RaidTier> raidTiers = new LinkedHashMap<>();
    final Map<String, Modifier> modifiers = new LinkedHashMap<>();

    // ---- items
    final boolean itemModels;
    final Map<String, ItemDef> items = new LinkedHashMap<>();
    final Map<String, WeaponDef> weapons = new LinkedHashMap<>();
    final Map<String, PlatingDef> plating = new LinkedHashMap<>();
    final Map<String, Recipe> recipes = new LinkedHashMap<>();

    // ------------------------------------------------------------------ records

    record FamilyDef(String id, String name, String color, Material icon) {
        String colored() { return color + name; }
    }

    /** One loot line: kind is item|ammo|parts|tokens|scrap|schematic|module|gun|credits. */
    record Loot(String kind, String id, double chance, int amount, long min, long max, int minTier) {}

    record MobDef(String id, String name, String family, EntityType entity, int level, double health, double damage,
                  double speed, double scale, int size, Material head, Color armor, Material hand, Material offhand,
                  double armorPoints, long xp, long bountyXp, long minCredits, long maxCredits, List<Loot> drops,
                  double explodeRadius, double explodeDamage) {}

    record Palette(Material floor, Material accent, Material wall, Material light, List<Material> clutter) {}

    record ZoneDef(String id, int index, String name, String description, int grade, int maxGrade, int fixedGrade,
                   int prestige, int size, int height, Map<String, Double> mobs, String boss, String chip, Palette palette) {
        int half() { return size / 2; }
    }

    record Phase(double at, Map<String, Integer> add, double enrage, String message) {}

    record BossDef(String id, String name, EntityType entity, double health, double damage, double speed, double scale,
                   int size, Material head, Color armor, Material hand, double hpPerPlayer, int timeLimit, long summonCredits,
                   List<String> adds, Map<String, Integer> abilities, List<Phase> phases, long xp, long minCredits,
                   long maxCredits, long minTokens, long maxTokens, double minContribution, List<Loot> loot) {}

    record BountyTier(int tier, int level, int grade, int prestige, long fee, long progress, long bountyXp,
                      long minCredits, long maxCredits, long minTokens, long maxTokens) {
        String roman() { return CombatConfig.roman(tier); }
    }

    record RaidTier(String id, String name, int grade, int prestige, long fee, int timeLimit, int waves, int waveSize,
                    Map<String, Double> mobs, String boss, long minRoomCredits, long maxRoomCredits, long minCredits,
                    long maxCredits, long minTokens, long maxTokens, long xp, int vaultRolls, List<Loot> vault) {}

    record Modifier(String id, String name, double weight, double count, double health, double speed, double damage,
                    boolean blackout, int rolls) {}

    record ItemDef(String id, String name, Material material, long sell, String lore, double heal, int cooldown) {}

    record WeaponDef(String id, String name, Material material, double damage, String lore) {}

    record PlatingDef(String id, String name, Color color, double resist) {}

    record Recipe(String id, String result, long credits, Map<String, Integer> items, int combatLevel, int prestige,
                  boolean freeOnce, boolean eachPiece, int amount) {}

    // ------------------------------------------------------------------ loading

    private final Logger log;

    CombatConfig(YamlConfiguration y, Logger log) {
        this.log = log;
        ConfigurationSection w = sec(y, "world");
        worldName = w.getString("name", "derelict_hulls");
        autoBuild = w.getBoolean("auto-build", true);
        baseY = w.getInt("base-y", 64);
        zoneSpacing = Math.max(100, w.getInt("zone-spacing", 160));
        raidZ = w.getInt("raid-z", 1200);
        raidSlotSpacing = Math.max(64, w.getInt("raid-slot-spacing", 96));
        raidSlots = Math.max(1, w.getInt("raid-slots", 6));
        dockName = w.getString("dock-name", "<#e05a3a>Salvage Dock");
        valueGrowth = y.getDouble("value-growth", 1.21);

        ConfigurationSection l = sec(y, "levels");
        maxLevel = Math.max(1, l.getInt("max", 50));
        xpBase = l.getDouble("xp-base", 60);
        xpGrowth = Math.max(1.0, l.getDouble("xp-growth", 1.15));
        damagePerLevel = l.getDouble("damage-per-level", 0.02);
        resistPerLevel = l.getDouble("resist-per-level", 0.005);
        maxResist = l.getDouble("max-resist", 0.25);
        levelReward = l.getLong("level-reward", 400);

        ConfigurationSection t = sec(y, "tokens");
        tokenChance = t.getDouble("kill-chance", 0.04);
        tokenMin = t.getLong("min", 4);
        tokenMax = t.getLong("max", 7);

        ConfigurationSection k = sec(y, "knockout");
        knockoutSlowness = k.getInt("slowness-seconds", 6);
        knockoutMessage = k.getString("message", "<#ff5a3c>You were knocked out!");

        ConfigurationSection s = sec(y, "spawning");
        baseMobs = s.getInt("base-mobs", 6);
        perPlayer = s.getInt("per-player", 4);
        maxMobs = s.getInt("max-mobs", 28);
        perCycle = Math.max(1, s.getInt("per-cycle", 3));
        minPlayerDistance = s.getInt("min-player-distance", 10);
        eliteChance = s.getDouble("elite-chance", 0.04);
        chipChance = s.getDouble("chip-chance", 0.008);
        leashPadding = s.getInt("leash-padding", 2);

        ConfigurationSection dp = sec(y, "drill-parts");
        partZoneBoss = dp.getDouble("zone-boss", 0.35);
        partRaidClear = dp.getDouble("raid-clear", 0.5);
        partBounty = dp.getDouble("bounty-target", 0.12);

        ConfigurationSection fam = sec(y, "families");
        for (String id : fam.getKeys(false)) {
            ConfigurationSection f = fam.getConfigurationSection(id);
            if (f == null) continue;
            families.put(id, new FamilyDef(id, f.getString("name", id), f.getString("color", "<white>"),
                    material(f.getString("icon"), Material.SKELETON_SKULL)));
        }

        ConfigurationSection ms = sec(y, "mobs");
        for (String id : ms.getKeys(false)) {
            ConfigurationSection m = ms.getConfigurationSection(id);
            if (m == null) continue;
            long[] cr = range(m, "credits", 10, 20);
            ConfigurationSection ex = m.getConfigurationSection("explode");
            mobs.put(id, new MobDef(id, m.getString("name", id), m.getString("family", "security"),
                    entity(m.getString("entity"), EntityType.ZOMBIE), m.getInt("level", 1), m.getDouble("health", 20),
                    m.getDouble("damage", 3), m.getDouble("speed", 0.25), m.getDouble("scale", 1.0), m.getInt("size", 1),
                    material(m.getString("head"), null), color(m.getString("armor")), material(m.getString("hand"), null),
                    material(m.getString("offhand"), null), m.getDouble("armor-points", 0), m.getLong("xp", 5),
                    m.getLong("bounty-xp", 1), cr[0], cr[1], loot(m.getMapList("drops")),
                    ex == null ? 0 : ex.getDouble("radius", 3.5), ex == null ? 0 : ex.getDouble("damage", 8)));
        }

        ConfigurationSection zs = sec(y, "zones");
        int idx = 0;
        for (String id : zs.getKeys(false)) {
            ConfigurationSection z = zs.getConfigurationSection(id);
            if (z == null) continue;
            ConfigurationSection p = z.getConfigurationSection("palette");
            List<Material> clutter = new ArrayList<>();
            if (p != null) for (String c : p.getStringList("clutter")) {
                Material mm = material(c, null);
                if (mm != null) clutter.add(mm);
            }
            if (clutter.isEmpty()) clutter.add(Material.BARREL);
            Palette pal = new Palette(
                    material(p == null ? null : p.getString("floor"), Material.POLISHED_ANDESITE),
                    material(p == null ? null : p.getString("accent"), Material.YELLOW_TERRACOTTA),
                    material(p == null ? null : p.getString("wall"), Material.DEEPSLATE_TILES),
                    material(p == null ? null : p.getString("light"), Material.SEA_LANTERN), clutter);
            int grade = Math.max(1, z.getInt("grade", 1));
            zones.put(id, new ZoneDef(id, idx++, z.getString("name", id), z.getString("description", ""), grade,
                    Math.max(grade, z.getInt("max-grade", 25)), z.getInt("fixed-grade", 0), z.getInt("prestige", 0),
                    Math.max(25, z.getInt("size", 49)) | 1, Math.max(6, z.getInt("height", 10)), weights(z, "mobs"),
                    z.getString("boss"), z.getString("chip"), pal));
        }

        ConfigurationSection bs = sec(y, "bosses");
        for (String id : bs.getKeys(false)) {
            ConfigurationSection b = bs.getConfigurationSection(id);
            if (b == null) continue;
            List<Phase> phases = new ArrayList<>();
            for (Map<?, ?> ph : b.getMapList("phases")) {
                Map<String, Integer> add = new LinkedHashMap<>();
                if (ph.get("add") instanceof Map<?, ?> am) {
                    for (var e : am.entrySet()) add.put(String.valueOf(e.getKey()), toInt(e.getValue(), 15));
                }
                phases.add(new Phase(toDouble(ph.get("at"), 0.5), add, toDouble(ph.get("enrage"), 0),
                        ph.get("message") == null ? null : String.valueOf(ph.get("message"))));
            }
            phases.sort((a, c) -> Double.compare(c.at(), a.at()));
            Map<String, Integer> abil = new LinkedHashMap<>();
            ConfigurationSection ab = b.getConfigurationSection("abilities");
            if (ab != null) for (String a : ab.getKeys(false)) abil.put(a, Math.max(3, ab.getInt(a, 12)));
            long[] cr = range(b, "credits", 0, 0), tk = range(b, "tokens", 0, 0);
            bosses.put(id, new BossDef(id, b.getString("name", id), entity(b.getString("entity"), EntityType.ZOMBIE),
                    b.getDouble("health", 500), b.getDouble("damage", 6), b.getDouble("speed", 0.25), b.getDouble("scale", 1.5),
                    b.getInt("size", 1), material(b.getString("head"), null), color(b.getString("armor")),
                    material(b.getString("hand"), null), b.getDouble("hp-per-player", 0.6), b.getInt("time-limit", 300),
                    b.getLong("summon-credits", 0), b.getStringList("adds"), abil, phases, b.getLong("xp", 100),
                    cr[0], cr[1], tk[0], tk[1], b.getDouble("min-contribution", 0.04), loot(b.getMapList("loot"))));
        }

        ConfigurationSection bo = sec(y, "bounties");
        List<Long> lx = bo.getLongList("level-xp");
        if (lx.isEmpty()) lx = List.of(0L, 20L, 60L, 150L, 400L, 1000L, 2500L, 6000L, 15000L, 40000L);
        bountyLevelXp = lx.stream().mapToLong(Long::longValue).toArray();
        bountyDamagePerLevel = bo.getDouble("damage-per-level", 0.04);
        bountyResistPerLevel = bo.getDouble("resist-per-level", 0.02);
        for (Map<?, ?> m : bo.getMapList("tiers")) {
            long[] cr = rangeOf(m.get("credits"), 1000, 1500), tk = rangeOf(m.get("tokens"), 10, 20);
            bountyTiers.add(new BountyTier(toInt(m.get("tier"), bountyTiers.size() + 1), toInt(m.get("level"), 0),
                    toInt(m.get("grade"), 1), toInt(m.get("prestige"), 0), toLong(m.get("fee"), 1000),
                    Math.max(1, toLong(m.get("progress"), 40)), toLong(m.get("bounty-xp"), 5), cr[0], cr[1], tk[0], tk[1]));
        }
        ConfigurationSection bl = bo.getConfigurationSection("loot");
        if (bl != null) for (String fid : bl.getKeys(false)) bountyLoot.put(fid, loot(bl.getMapList(fid)));

        ConfigurationSection r = sec(y, "raid");
        maxParty = Math.max(1, r.getInt("max-party", 4));
        livesBase = r.getInt("lives-base", 2);
        livesPerPlayer = r.getInt("lives-per-player", 1);
        raidCountdown = r.getInt("countdown", 8);
        roomSize = Math.max(15, r.getInt("room-size", 27)) | 1;
        bossSize = Math.max(21, r.getInt("boss-size", 37)) | 1;
        raidHpPerPlayer = r.getDouble("hp-per-player", 0.5);
        raidCountPerPlayer = r.getDouble("count-per-player", 0.5);
        ConfigurationSection rt = r.getConfigurationSection("rank-times");
        if (rt != null) for (String key : rt.getKeys(false)) rankTimes.put(key.toUpperCase(Locale.ROOT), rt.getInt(key));
        ConfigurationSection rr = r.getConfigurationSection("rank-rolls");
        if (rr != null) for (String key : rr.getKeys(false)) rankRolls.put(key.toUpperCase(Locale.ROOT), rr.getInt(key));
        ConfigurationSection tiers = sec(r, "tiers");
        for (String id : tiers.getKeys(false)) {
            ConfigurationSection c = tiers.getConfigurationSection(id);
            if (c == null) continue;
            long[] rc = range(c, "room-credits", 500, 800), cr = range(c, "credits", 5000, 8000), tk = range(c, "tokens", 30, 60);
            raidTiers.put(id, new RaidTier(id, c.getString("name", id), c.getInt("grade", 1), c.getInt("prestige", 0),
                    c.getLong("fee", 10000), c.getInt("time-limit", 1200), Math.max(1, c.getInt("waves", 3)),
                    Math.max(1, c.getInt("wave-size", 6)), weights(c, "mobs"), c.getString("boss"), rc[0], rc[1],
                    cr[0], cr[1], tk[0], tk[1], c.getLong("xp", 300), c.getInt("vault-rolls", 3), loot(c.getMapList("vault"))));
        }
        ConfigurationSection mods = r.getConfigurationSection("modifiers");
        if (mods != null) for (String id : mods.getKeys(false)) {
            ConfigurationSection c = mods.getConfigurationSection(id);
            if (c == null) continue;
            modifiers.put(id, new Modifier(id, c.getString("name", id), c.getDouble("weight", 10), c.getDouble("count", 1),
                    c.getDouble("health", 1), c.getDouble("speed", 1), c.getDouble("damage", 1), c.getBoolean("blackout", false),
                    c.getInt("rolls", 0)));
        }
        if (modifiers.isEmpty()) modifiers.put("none", new Modifier("none", "<gray>No modifier", 1, 1, 1, 1, 1, false, 0));

        ConfigurationSection is = sec(y, "items");
        itemModels = is.getBoolean("use-item-models", true);
        for (String id : is.getKeys(false)) {
            ConfigurationSection c = is.getConfigurationSection(id);
            if (c == null) continue;
            items.put(id, new ItemDef(id, c.getString("name", id), material(c.getString("material"), Material.PAPER),
                    c.getLong("sell", 0), c.getString("lore", ""), c.getDouble("heal", 0), c.getInt("cooldown", 0)));
        }
        ConfigurationSection ws = sec(y, "weapons");
        for (String id : ws.getKeys(false)) {
            ConfigurationSection c = ws.getConfigurationSection(id);
            if (c == null) continue;
            weapons.put(id, new WeaponDef(id, c.getString("name", id), material(c.getString("material"), Material.STONE_SWORD),
                    c.getDouble("damage", 3), c.getString("lore", "")));
        }
        ConfigurationSection ps = sec(y, "plating");
        for (String id : ps.getKeys(false)) {
            ConfigurationSection c = ps.getConfigurationSection(id);
            if (c == null) continue;
            Color col = color(c.getString("color"));
            plating.put(id, new PlatingDef(id, c.getString("name", id), col == null ? Color.GRAY : col, c.getDouble("resist", 0.04)));
        }
        ConfigurationSection rs = sec(y, "recipes");
        for (String id : rs.getKeys(false)) {
            ConfigurationSection c = rs.getConfigurationSection(id);
            if (c == null) continue;
            Map<String, Integer> need = new LinkedHashMap<>();
            ConfigurationSection n = c.getConfigurationSection("items");
            if (n != null) for (String key : n.getKeys(false)) need.put(key, Math.max(1, n.getInt(key)));
            recipes.put(id, new Recipe(id, c.getString("result", "item:" + id), c.getLong("credits", 0), need,
                    c.getInt("combat-level", 0), c.getInt("prestige", 0), c.getBoolean("free-once", false),
                    c.getBoolean("each-piece", false), Math.max(1, c.getInt("amount", 1))));
        }
    }

    // ------------------------------------------------------------------ helpers

    ZoneDef zoneByIndex(int index) {
        for (ZoneDef z : zones.values()) if (z.index() == index) return z;
        return null;
    }

    static String roman(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII"; case 9 -> "IX"; case 10 -> "X";
            default -> String.valueOf(n);
        };
    }

    private static ConfigurationSection sec(ConfigurationSection y, String key) {
        ConfigurationSection s = y.getConfigurationSection(key);
        return s != null ? s : new YamlConfiguration();
    }

    private Map<String, Double> weights(ConfigurationSection c, String key) {
        Map<String, Double> out = new LinkedHashMap<>();
        ConfigurationSection s = c.getConfigurationSection(key);
        if (s != null) for (String id : s.getKeys(false)) {
            if (!mobs.containsKey(id)) {
                log.warning("[combat] unknown mob '" + id + "' in " + c.getCurrentPath() + "." + key);
                continue;
            }
            out.put(id, Math.max(0, s.getDouble(id)));
        }
        return out;
    }

    private List<Loot> loot(List<Map<?, ?>> list) {
        List<Loot> out = new ArrayList<>();
        for (Map<?, ?> m : list) {
            double chance = toDouble(m.get("chance"), 1.0);
            int amount = Math.max(1, toInt(m.get("amount"), 1));
            int minTier = toInt(m.get("min-tier"), 0);
            if (m.get("item") != null) out.add(new Loot("item", String.valueOf(m.get("item")), chance, amount, 0, 0, minTier));
            else if (m.get("ammo") != null) out.add(new Loot("ammo", String.valueOf(m.get("ammo")), chance, amount, 0, 0, minTier));
            else if (m.get("parts") != null) out.add(new Loot("parts", null, chance, Math.max(1, toInt(m.get("parts"), 1)), 0, 0, minTier));
            else if (m.get("scrap") != null) out.add(new Loot("scrap", null, chance, Math.max(1, toInt(m.get("scrap"), 1)), 0, 0, minTier));
            else if (m.get("schematic") != null) out.add(new Loot("schematic", String.valueOf(m.get("schematic")).toUpperCase(Locale.ROOT), chance, 1, 0, 0, minTier));
            else if (m.get("module") != null) out.add(new Loot("module", String.valueOf(m.get("module")).toUpperCase(Locale.ROOT), chance, 1, 0, 0, minTier));
            else if (m.get("gun") != null) out.add(new Loot("gun", String.valueOf(m.get("gun")), chance, 1, 0, 0, minTier));
            else if (m.get("tokens") != null) {
                long[] r = rangeOf(m.get("tokens"), 5, 10);
                out.add(new Loot("tokens", null, chance, 1, r[0], r[1], minTier));
            } else if (m.get("credits") != null) {
                long[] r = rangeOf(m.get("credits"), 100, 200);
                out.add(new Loot("credits", null, chance, 1, r[0], r[1], minTier));
            }
        }
        return out;
    }

    private static long[] range(ConfigurationSection c, String key, long dMin, long dMax) {
        return rangeOf(c.get(key), dMin, dMax);
    }

    private static long[] rangeOf(Object o, long dMin, long dMax) {
        if (o instanceof List<?> l && !l.isEmpty()) {
            long a = toLong(l.get(0), dMin), b = l.size() > 1 ? toLong(l.get(1), a) : a;
            return new long[]{Math.min(a, b), Math.max(a, b)};
        }
        if (o instanceof Number n) return new long[]{n.longValue(), n.longValue()};
        return new long[]{dMin, dMax};
    }

    static int toInt(Object o, int d) {
        if (o instanceof Number n) return n.intValue();
        try { return o == null ? d : Integer.parseInt(String.valueOf(o).trim()); } catch (NumberFormatException e) { return d; }
    }

    static long toLong(Object o, long d) {
        if (o instanceof Number n) return n.longValue();
        try { return o == null ? d : Long.parseLong(String.valueOf(o).trim()); } catch (NumberFormatException e) { return d; }
    }

    static double toDouble(Object o, double d) {
        if (o instanceof Number n) return n.doubleValue();
        try { return o == null ? d : Double.parseDouble(String.valueOf(o).trim()); } catch (NumberFormatException e) { return d; }
    }

    private Material material(String name, Material fallback) {
        if (name == null || name.isBlank()) return fallback;
        Material m = Material.matchMaterial(name.trim());
        // Blocks renamed between versions (26.x: CHAIN -> IRON_CHAIN); accept either spelling.
        if (m == null) m = Material.matchMaterial(switch (name.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "CHAIN" -> "IRON_CHAIN";
            case "IRON_CHAIN" -> "CHAIN";
            default -> name.trim();
        });
        if (m == null) {
            log.warning("[combat] unknown material '" + name + "', using " + fallback);
            return fallback;
        }
        return m;
    }

    @SuppressWarnings("deprecation")
    private EntityType entity(String name, EntityType fallback) {
        if (name == null) return fallback;
        try {
            return EntityType.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            log.warning("[combat] unknown entity '" + name + "', using " + fallback);
            return fallback;
        }
    }

    private static Color color(String hex) {
        if (hex == null || hex.isBlank()) return null;
        String h = hex.trim().replace("#", "");
        try {
            return Color.fromRGB(Integer.parseInt(h, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
