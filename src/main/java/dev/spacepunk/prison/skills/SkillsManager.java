package dev.spacepunk.prison.skills;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.spacepunk.prison.api.CombatService;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.FishingService;
import dev.spacepunk.prison.api.MiningService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.Skills;
import dev.spacepunk.prison.api.TokenDrops;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Levels, XP, perk stats and Station Rank. Implements {@link Skills.Provider} (activities report here) and
 * {@link Perks.Provider} (other modules read skill perk stats through {@link Perks#value}). Main thread, except
 * {@link #value} which only reads a cached map.
 */
final class SkillsManager implements Skills.Provider, Perks.Provider {
    static final String DATA_KEY = "skills";
    private static final Gson GSON = new Gson();

    private final Logger log;
    private final NamespacedKey speedKey;
    private SkillsConfig cfg;
    private final Map<UUID, SkillsData> data = new HashMap<>();
    /** Summed perk + per-level stats per online player. Read from any thread by Perks.value. */
    private final Map<UUID, Map<String, Double>> stats = new ConcurrentHashMap<>();
    /** Last seen levels of skills other modules own, to announce their skill perks when they level up. */
    private final Map<UUID, Map<String, Integer>> seen = new HashMap<>();

    SkillsManager(Plugin plugin, Logger log, SkillsConfig cfg) {
        this.log = log;
        this.cfg = cfg;
        this.speedKey = new NamespacedKey(plugin, "skills_hub_speed");
    }

    SkillsConfig cfg() { return cfg; }

    void cfg(SkillsConfig c) {
        this.cfg = c;
        for (UUID id : List.copyOf(data.keySet())) recompute(id);
    }

    // ------------------------------------------------------------------ data

    void load(PlayerProfile profile) {
        SkillsData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null && !json.isBlank()) {
            try {
                d = GSON.fromJson(json, SkillsData.class);
            } catch (JsonParseException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                log.warning("Bad skills data for " + profile.uuid() + ", starting fresh: " + e.getMessage());
            }
        }
        if (d == null) d = new SkillsData();
        d.normalize();
        data.put(profile.uuid(), d);
        seen.remove(profile.uuid());
        recompute(profile.uuid());
    }

    SkillsData data(UUID id) { return data.get(id); }

    boolean loaded(UUID id) { return data.containsKey(id); }

    void save(UUID id) {
        SkillsData d = data.get(id);
        if (d == null) return;
        Services.find(ProfileService.class).ifPresent(profiles -> profiles.get(id).ifPresent(p -> {
            p.deferModule(DATA_KEY, () -> GSON.toJson(d));
            profiles.markDirty(id);
        }));
    }

    void unload(Player p) {
        UUID id = p.getUniqueId();
        save(id);
        data.remove(id);
        stats.remove(id);
        seen.remove(id);
        clearSpeed(p);
    }

    void saveAll() { for (UUID id : new ArrayList<>(data.keySet())) save(id); }

    // ------------------------------------------------------------------ levels

    @Override
    public int level(UUID id, String skill) {
        if (id == null || skill == null) return 0;
        SkillsConfig.Skill s = cfg.skill(skill);
        String owner = s == null ? skill.toLowerCase(Locale.ROOT) : s.owner();
        if (owner != null) return Math.max(0, externalLevel(id, owner));
        SkillsData d = data.get(id);
        if (d == null) return 0;
        SkillsData.Track t = d.tracks.get(s.id());
        return t == null ? 1 : t.level;
    }

    /** Level from the module that owns it; -1 when that module isn't installed (left out of Station Rank). */
    private int externalLevel(UUID id, String owner) {
        return switch (owner) {
            case Skills.MINING -> Services.find(MiningService.class).map(m -> m.miningLevel(id)).orElse(-1);
            case Skills.FISHING -> Services.find(FishingService.class).map(f -> f.fishingLevel(id)).orElse(-1);
            case Skills.COMBAT -> Services.find(CombatService.class).map(c -> c.combatLevel(id)).orElse(-1);
            default -> -1;
        };
    }

    /** True if this skill counts right now (its owner module is installed). */
    boolean present(UUID id, SkillsConfig.Skill s) { return s.owned() || externalLevel(id, s.owner()) >= 0; }

    /** Max level of a skill (the owning module's for mining, fishing, combat). */
    int maxLevel(SkillsConfig.Skill s) {
        if (Skills.MINING.equals(s.owner())) return Services.find(MiningService.class).map(MiningService::maxMiningLevel).orElse(cfg.maxLevel);
        return cfg.maxLevel;
    }

    @Override
    public int stationRank(UUID id) {
        if (!data.containsKey(id)) return 0;
        int sum = 0, n = 0;
        for (SkillsConfig.Skill s : cfg.skills.values()) {
            int l = s.owned() ? level(id, s.id()) : externalLevel(id, s.owner());
            if (l < 0) continue;
            sum += Math.max(1, l);
            n++;
        }
        return n == 0 ? 0 : sum / n;
    }

    /** Fractional average, for the progress bar to the next rank. */
    double averageLevel(UUID id) {
        int sum = 0, n = 0;
        for (SkillsConfig.Skill s : cfg.skills.values()) {
            int l = s.owned() ? level(id, s.id()) : externalLevel(id, s.owner());
            if (l < 0) continue;
            sum += Math.max(1, l);
            n++;
        }
        return n == 0 ? 0 : (double) sum / n;
    }

    double progress(SkillsConfig.Skill s, SkillsData.Track t) {
        if (t.level >= cfg.maxLevel) return 1;
        return Math.max(0, Math.min(1, t.xp / cfg.xpFor(s, t.level)));
    }

    // ------------------------------------------------------------------ XP

    @Override
    public void xp(Player p, String skill, double amount, String source) {
        SkillsConfig.Skill s = cfg.skill(skill);
        if (s == null || !s.owned() || amount <= 0) return;
        SkillsData d = data.get(p.getUniqueId());
        if (d == null) return;
        SkillsData.Track t = d.track(s.id());
        t.totalXp += amount;
        if (t.level >= cfg.maxLevel) return;
        t.xp += amount;
        boolean up = false;
        while (t.level < cfg.maxLevel && t.xp >= cfg.xpFor(s, t.level)) {
            t.xp -= cfg.xpFor(s, t.level);
            t.level++;
            up = true;
            levelUp(p, s, t.level);
        }
        if (t.level >= cfg.maxLevel) t.xp = 0;
        if (up) {
            recompute(p.getUniqueId());
            checkRank(p);
            save(p.getUniqueId());
        }
    }

    @Override
    public void activity(Player p, String skill, String action, double units, List<String> tags) {
        SkillsConfig.Skill s = cfg.skill(skill);
        if (s == null || !s.owned()) return;
        double xp = price(p, s, action == null ? "" : action.toLowerCase(Locale.ROOT), units, tags);
        if (xp > 0) xp(p, s.id(), xp, action);
    }

    /** XP for an activity, from skills.yml. See {@link Skills#activity} for the actions and tags. */
    double price(Player p, SkillsConfig.Skill s, String action, double units, List<String> tags) {
        return switch (s.id()) {
            case Skills.ENGINEERING -> switch (action) {
                case "craft" -> {
                    double each = 0;
                    for (String stage : List.of("crushed", "washed", "refined", "alloy", "component")) {
                        if (tags.contains(stage)) each = s.xp(stage, 0);
                    }
                    int q = tagInt(tags, "quality:", 0);
                    if (q == 1) each *= s.xp("quality-refined", 1);
                    else if (q >= 2) each *= s.xp("quality-pristine", 1);
                    if (tags.contains("offline")) each *= s.xp("offline", 0.5);
                    yield units * each;
                }
                default -> units * s.xp(action, 0);
            };
            case Skills.AGILITY -> {
                if (!"run".equals(action)) yield units * s.xp(action, 0);
                double base = tags.contains("daily") ? s.xp("daily-run", 150) : s.xp("practice-run", 15);
                base *= 1 + s.xp("per-deck", 0.25) * Math.max(0, tagInt(tags, "deck:", 1) - 1);
                if (tags.contains("expert")) base *= s.xp("expert", 2);
                if (tags.contains("pb")) base += s.xp("personal-best", 25);
                if (tags.contains("record")) base += s.xp("record", 100);
                yield units * base;
            }
            case Skills.CHEMISTRY -> {
                if (!"dose".equals(action)) yield units * s.xp(action, 0);
                int ring = tagInt(tags, "ring:", 1);
                yield units * s.xp("per-dose", 4) * (1 + s.xp("per-ring", 0.5) * Math.max(0, ring - 1));
            }
            case Skills.COMMERCE -> switch (action) {
                case "fee" -> {
                    long cost = Services.find(ProgressionService.class).map(pr -> pr.nextGradeCost(p.getUniqueId())).orElse(0L);
                    double share = units / Math.max(1000.0, cost);
                    yield Math.min(s.xp("fee-cap", 300), share * s.xp("fee", 500));
                }
                case "sale" -> units * s.xp("per-sale", 4);
                default -> units * s.xp(action, 0);
            };
            default -> units * s.xp(action, 0);
        };
    }

    static int tagInt(List<String> tags, String prefix, int def) {
        for (String t : tags) {
            if (!t.startsWith(prefix)) continue;
            try {
                return Integer.parseInt(t.substring(prefix.length()));
            } catch (NumberFormatException ignored) {
                return def;
            }
        }
        return def;
    }

    void setLevel(Player p, String skill, int level) {
        SkillsConfig.Skill s = cfg.skill(skill);
        SkillsData d = data.get(p.getUniqueId());
        if (s == null || !s.owned() || d == null) return;
        SkillsData.Track t = d.track(s.id());
        t.level = Math.max(1, Math.min(cfg.maxLevel, level));
        t.xp = 0;
        t.totalXp = Math.max(t.totalXp, cfg.totalFor(s, t.level));
        recompute(p.getUniqueId());
        checkRank(p);
        save(p.getUniqueId());
    }

    private void levelUp(Player p, SkillsConfig.Skill s, int level) {
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.0f);
        p.showTitle(Title.title(Text.mm(s.colored() + " " + level), Text.mm("<gray>" + s.levelText()),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1800), Duration.ofMillis(400))));
        Text.send(p, s.colored() + " <bold>LEVEL " + level + "</bold> <gray>· " + s.levelText());
        announcePerks(p, s, level - 1, level);
        if (cfg.broadcastEvery > 0 && level % cfg.broadcastEvery == 0) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + s.colored() + " <white>" + p.getName() + "<gray> reached " + s.name() + " level <white>" + level));
        }
        Objectives.report(p, ObjectiveTypes.SKILL_LEVEL, 1, "skill:" + s.id(), "level:" + level);
    }

    /** Tells the player about skill perks between two levels (exclusive from, inclusive to). */
    private void announcePerks(Player p, SkillsConfig.Skill s, int from, int to) {
        for (SkillsConfig.Perk perk : s.perks()) {
            if (perk.level() > from && perk.level() <= to) {
                Text.send(p, "<#ffd23f>" + s.name() + " perk unlocked: <white>" + perk.name() + " <dark_gray>· <gray>" + perk.description());
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.3f);
            }
        }
    }

    // ------------------------------------------------------------------ stats

    /** Rebuilds a player's stat map from every skill's level and perks. */
    void recompute(UUID id) {
        if (!data.containsKey(id)) return;
        Map<String, Double> m = new HashMap<>();
        Map<String, Integer> last = seen.computeIfAbsent(id, k -> new HashMap<>());
        Player online = Bukkit.getPlayer(id);
        for (SkillsConfig.Skill s : cfg.skills.values()) {
            int l = level(id, s.id());
            if (l <= 0) continue;
            for (Map.Entry<String, Double> e : s.perLevel().entrySet()) m.merge(e.getKey(), e.getValue() * (l - 1), Double::sum);
            for (SkillsConfig.Perk perk : s.perks()) {
                if (l < perk.level()) continue;
                for (Map.Entry<String, Double> e : perk.stats().entrySet()) m.merge(e.getKey(), e.getValue(), Double::sum);
            }
            if (!s.owned()) {
                Integer before = last.put(s.id(), l);
                if (before != null && l > before && online != null) announcePerks(online, s, before, l);
            }
        }
        stats.put(id, Map.copyOf(m));
        if (online != null) applySpeed(online);
    }

    /** Every few seconds: catch level-ups in Mining, Fishing and Combat (other modules) and Station Rank changes. */
    void refreshAll() {
        for (UUID id : List.copyOf(data.keySet())) {
            recompute(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) checkRank(p);
        }
    }

    @Override
    public double value(UUID player, String stat) {
        Map<String, Double> m = stats.get(player);
        if (m == null) return 0;
        Double v = m.get(stat);
        return v == null ? 0 : v;
    }

    /** Summed stats of one skill at a level (for the menu). */
    Map<String, Double> statsOf(SkillsConfig.Skill s, int level) {
        Map<String, Double> m = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, Double> e : s.perLevel().entrySet()) m.merge(e.getKey(), e.getValue() * Math.max(0, level - 1), Double::sum);
        for (SkillsConfig.Perk perk : s.perks()) {
            if (level < perk.level()) continue;
            for (Map.Entry<String, Double> e : perk.stats().entrySet()) m.merge(e.getKey(), e.getValue(), Double::sum);
        }
        return m;
    }

    // ------------------------------------------------------------------ hub speed (Agility)

    void applySpeed(Player p) {
        AttributeInstance inst = p.getAttribute(Attribute.MOVEMENT_SPEED);
        if (inst == null) return;
        double want = cfg.hubWorlds.contains(p.getWorld().getName().toLowerCase(Locale.ROOT)) ? value(p.getUniqueId(), Perks.HUB_SPEED) : 0;
        AttributeModifier have = null;
        for (AttributeModifier m : inst.getModifiers()) if (speedKey.equals(m.getKey())) have = m;
        if (have != null && Math.abs(have.getAmount() - want) < 1e-9) return;
        if (have != null) inst.removeModifier(have);
        if (want > 0) inst.addModifier(new AttributeModifier(speedKey, Math.min(1.0, want), AttributeModifier.Operation.ADD_SCALAR, EquipmentSlotGroup.ANY));
    }

    void clearSpeed(Player p) {
        AttributeInstance inst = p.getAttribute(Attribute.MOVEMENT_SPEED);
        if (inst == null) return;
        for (AttributeModifier m : List.copyOf(inst.getModifiers())) if (speedKey.equals(m.getKey())) inst.removeModifier(m);
    }

    // ------------------------------------------------------------------ Station Rank

    /** Defines the milestone titles and skins with the cosmetics module. */
    void defineCosmetics() {
        Services.find(CosmeticsService.class).ifPresent(cos -> {
            for (SkillsConfig.Milestone m : cfg.milestones.values()) {
                if (m.title() != null) cos.define(new CosmeticsService.Definition(m.titleId(), CosmeticsService.Kind.TITLE, m.title(), m.title(),
                        rarity(m.rank()), "Station Rank " + m.rank()));
                if (m.skin() != null) cos.define(new CosmeticsService.Definition(m.skinId(), CosmeticsService.Kind.DRILL_SKIN, m.skin().name(),
                        m.skin().model(), "mythic", "Station Rank " + m.rank()));
            }
        });
    }

    private static String rarity(int rank) {
        if (rank >= 50) return "mythic";
        if (rank >= 40) return "legendary";
        if (rank >= 30) return "epic";
        if (rank >= 20) return "rare";
        return "common";
    }

    /** Pays any Station Rank milestones reached and announces a new rank. */
    void checkRank(Player p) {
        UUID id = p.getUniqueId();
        SkillsData d = data.get(id);
        if (d == null) return;
        int rank = stationRank(id);
        boolean dirty = false;
        if (rank > d.bestRank) {
            int before = d.bestRank;
            d.bestRank = rank;
            dirty = true;
            if (before > 0) {
                Text.send(p, "<#8fd3ff><bold>STATION RANK " + rank + "</bold> <gray>· the average of all your skill levels. <dark_gray>(/skills)");
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
                Objectives.report(p, ObjectiveTypes.STATION_RANK, rank - before, "rank:" + rank);
            }
        }
        for (SkillsConfig.Milestone m : cfg.milestones.values()) {
            if (m.rank() > rank || d.ranksClaimed.contains(m.rank())) continue;
            d.ranksClaimed.add(m.rank());
            dirty = true;
            claim(p, m);
        }
        if (dirty) save(id);
    }

    private void claim(Player p, SkillsConfig.Milestone m) {
        UUID id = p.getUniqueId();
        List<String> got = new ArrayList<>();
        if (m.tokens() > 0) {
            long t = Math.max(1, Math.round(m.tokens() * TokenDrops.scale(id)));
            Services.find(EconomyService.class).ifPresent(e -> e.give(id, Currency.TOKENS, t, "skills:station-rank"));
            got.add("<aqua>+" + Numbers.shortFormat(t) + " Tokens");
        }
        CosmeticsService cos = Services.find(CosmeticsService.class).orElse(null);
        if (cos != null && m.title() != null && cos.grant(id, m.titleId(), "Station Rank " + m.rank())) got.add("title " + m.title());
        if (cos != null && m.skin() != null && cos.grant(id, m.skinId(), "Station Rank " + m.rank())) got.add("drill skin " + m.skin().name());
        Text.send(p, "<#8fd3ff>Station Rank " + m.rank() + " reward: " + (got.isEmpty() ? "<gray>nothing new" : String.join("<gray>, ", got)));
        if (m.rank() >= 30) Bukkit.broadcast(Text.mm(Text.PREFIX + "<#8fd3ff>" + p.getName() + "<gray> reached Station Rank <white>" + m.rank()));
    }

    static String pct(double v) {
        double p = v * 100;
        String s = Math.abs(p - Math.round(p)) < 0.05 ? Long.toString(Math.round(p)) : String.format(Locale.ROOT, "%.1f", p);
        return (v >= 0 ? "+" : "") + s + "%";
    }
}
