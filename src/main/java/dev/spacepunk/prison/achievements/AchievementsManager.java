package dev.spacepunk.prison.achievements;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.AchievementService;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.DroneService;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.FishingService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.AchievementUnlockEvent;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tracks achievement progress from objective reports and stats, unlocks and pays rewards. */
final class AchievementsManager implements AchievementService {
    static final String DATA_KEY = "achievements";
    private static final Gson GSON = new Gson();

    private final SpacepunkPrison plugin;
    private AchievementsConfig cfg;
    /** Objective type -> achievements that count it. */
    private Map<String, List<AchievementsConfig.Def>> byObjective = new HashMap<>();
    private final Map<UUID, AchievementData> players = new HashMap<>();

    AchievementsManager(SpacepunkPrison plugin, AchievementsConfig cfg) {
        this.plugin = plugin;
        config(cfg);
    }

    AchievementsConfig cfg() { return cfg; }

    void config(AchievementsConfig cfg) {
        this.cfg = cfg;
        Map<String, List<AchievementsConfig.Def>> m = new HashMap<>();
        for (AchievementsConfig.Def d : cfg.achievements.values()) {
            if (d.objective() != null) m.computeIfAbsent(d.objective(), k -> new ArrayList<>()).add(d);
        }
        byObjective = m;
    }

    // ------------------------------------------------------------------ players

    void load(Player p, PlayerProfile profile) {
        AchievementData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null) {
            try {
                d = GSON.fromJson(json, AchievementData.class);
            } catch (JsonSyntaxException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                plugin.getLogger().warning("[achievements] bad data for " + p.getUniqueId() + ", starting fresh");
            }
        }
        players.put(p.getUniqueId(), d == null ? new AchievementData() : d.fix());
    }

    void unload(UUID id) { players.remove(id); }

    AchievementData data(UUID id) { return players.get(id); }

    private void save(UUID id) {
        AchievementData d = players.get(id);
        if (d == null) return;
        Services.find(ProfileService.class).flatMap(ps -> ps.get(id)).ifPresent(prof -> {
            prof.deferModule(DATA_KEY, () -> GSON.toJson(d));
            Services.get(ProfileService.class).markDirty(id);
        });
    }

    // ------------------------------------------------------------------ progress

    void onObjective(Player p, String type, long amount, List<String> targets) {
        List<AchievementsConfig.Def> list = byObjective.get(type);
        AchievementData d = players.get(p.getUniqueId());
        if (list == null || d == null || amount <= 0) return;
        boolean dirty = false;
        java.util.Set<String> counted = new java.util.HashSet<>();
        for (AchievementsConfig.Def a : list) {
            if (a.target() != null && !targets.contains(a.target())) continue;
            String key = a.counterKey();
            if (counted.add(key)) {
                long cur = d.counters.getOrDefault(key, 0L);
                long next = a.absolute() ? Math.max(cur, amount) : saturatedAdd(cur, amount);
                if (next != cur) {
                    d.counters.put(key, next);
                    dirty = true;
                }
            }
            if (!d.unlocked.containsKey(a.id()) && d.counters.getOrDefault(key, 0L) >= a.amount()) unlock(p, a);
        }
        if (dirty) save(p.getUniqueId());
    }

    private static long saturatedAdd(long a, long b) {
        long r = a + b;
        return r < 0 ? Long.MAX_VALUE : r;
    }

    /** Checks every stat achievement (on join, each minute, on grade changes). */
    void checkStats(Player p) {
        AchievementData d = players.get(p.getUniqueId());
        if (d == null) return;
        // Loop: unlocking can raise "points"/"unlocked", which can unlock more.
        for (int pass = 0; pass < 4; pass++) {
            boolean any = false;
            for (AchievementsConfig.Def a : cfg.achievements.values()) {
                if (a.stat() == null || d.unlocked.containsKey(a.id())) continue;
                if (stat(p, a.stat()) >= a.amount()) {
                    unlock(p, a);
                    any = true;
                }
            }
            if (!any) break;
        }
    }

    long progress(Player p, AchievementsConfig.Def a) {
        AchievementData d = players.get(p.getUniqueId());
        if (d == null) return 0;
        if (a.stat() != null) return stat(p, a.stat());
        return d.counters.getOrDefault(a.counterKey(), 0L);
    }

    long stat(Player p, String stat) {
        UUID id = p.getUniqueId();
        return switch (stat) {
            case "grade" -> Services.find(ProgressionService.class)
                    .map(s -> (long) (s.prestige(id) > 0 ? ProgressionService.MAX_GRADE : s.grade(id))).orElse(0L);
            case "prestige" -> Services.find(ProgressionService.class).map(s -> (long) s.prestige(id)).orElse(0L);
            case "fishing_level" -> Services.find(FishingService.class).map(s -> (long) s.fishingLevel(id)).orElse(0L);
            case "fish_total" -> Services.find(FishingService.class).map(s -> s.totalCatches(id)).orElse(0L);
            case "drone_level" -> Services.find(DroneService.class).map(s -> (long) s.highestLevel(id)).orElse(0L);
            case "points" -> (long) points(id);
            case "unlocked" -> (long) unlockedCount(id);
            default -> 0L;
        };
    }

    private void unlock(Player p, AchievementsConfig.Def a) {
        AchievementData d = players.get(p.getUniqueId());
        if (d == null || d.unlocked.containsKey(a.id())) return;
        d.unlocked.put(a.id(), System.currentTimeMillis());
        save(p.getUniqueId());
        int total = points(p.getUniqueId());
        String cat = cfg.categories.containsKey(a.category()) ? cfg.categories.get(a.category()).name() : a.category();
        p.showTitle(net.kyori.adventure.title.Title.title(Text.mm("<#e0b354>★ Achievement"),
                Text.mm("<white>" + a.name()), net.kyori.adventure.title.Title.Times.times(
                        java.time.Duration.ofMillis(200), java.time.Duration.ofMillis(2200), java.time.Duration.ofMillis(500))));
        Text.send(p, "<#e0b354>★ Achievement unlocked: <white>" + a.name() + "</white> <dark_gray>(" + cat
                + "<dark_gray>)</dark_gray> <#e0b354>+" + a.points() + " pts</#e0b354> <gray>" + a.description()
                + rewardText(a.rewards()));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.0f);
        if (a.points() >= cfg.broadcastMinPoints) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (o != p) Text.send(o, "<#e0b354>★ <white>" + p.getName() + "</white> <gray>unlocked <white>" + a.name()
                        + "</white> <#e0b354>(" + a.points() + " pts)");
            }
        }
        payRewards(p, a.rewards(), "Achievement: " + a.name());
        Bukkit.getPluginManager().callEvent(new AchievementUnlockEvent(p, a.id(), a.category(), a.points(), total));
        Objectives.report(p, ObjectiveTypes.ACHIEVEMENT_UNLOCK, 1, "achievement:" + a.id(), "category:" + a.category());
        milestones(p);
    }

    private void milestones(Player p) {
        AchievementData d = players.get(p.getUniqueId());
        int pts = points(p.getUniqueId());
        boolean changed = false;
        for (Map.Entry<Integer, List<String>> e : cfg.pointRewards.entrySet()) {
            if (e.getKey() <= d.milestone || e.getKey() > pts) continue;
            d.milestone = e.getKey();
            changed = true;
            Text.send(p, "<#e0b354>★ " + e.getKey() + " achievement points!");
            Services.find(CosmeticsService.class).ifPresent(c -> {
                for (String id : e.getValue()) c.grant(p.getUniqueId(), id, e.getKey() + " achievement points");
            });
        }
        if (changed) save(p.getUniqueId());
    }

    private String rewardText(AchievementsConfig.Rewards r) {
        if (!r.any()) return "";
        List<String> parts = new ArrayList<>();
        if (r.tokens() > 0) parts.add("<aqua>+" + Numbers.shortFormat(r.tokens()) + " Tokens");
        if (r.shards() > 0) parts.add("<light_purple>+" + Numbers.shortFormat(r.shards()) + " Shards");
        if (r.scales() > 0) parts.add("<#5aa8ff>+" + Numbers.shortFormat(r.scales()) + " Scales");
        if (r.droneXp() > 0) parts.add("<#3cd2dc>+" + Numbers.shortFormat(r.droneXp()) + " drone XP");
        if (r.cosmetic() != null) {
            String name = Services.find(CosmeticsService.class).flatMap(c -> c.definition(r.cosmetic()))
                    .map(CosmeticsService.Definition::name).orElse(r.cosmetic());
            parts.add("<#e0b354>" + name);
        }
        return " <dark_gray>·</dark_gray> " + String.join(" <dark_gray>·</dark_gray> ", parts);
    }

    String rewardLore(AchievementsConfig.Rewards r) { return rewardText(r).replaceFirst("^ <dark_gray>·</dark_gray> ", ""); }

    private void payRewards(Player p, AchievementsConfig.Rewards r, String source) {
        UUID id = p.getUniqueId();
        Services.find(EconomyService.class).ifPresent(eco -> {
            if (r.tokens() > 0) eco.give(id, Currency.TOKENS, r.tokens(), "achievement");
            if (r.shards() > 0) eco.give(id, Currency.SHARDS, r.shards(), "achievement");
        });
        if (r.scales() > 0) Services.find(FishingService.class).ifPresent(f -> f.giveScales(id, r.scales(), "achievement"));
        if (r.droneXp() > 0) Services.find(DroneService.class).ifPresent(dr -> dr.giveXp(p, r.droneXp(), "achievement"));
        if (r.cosmetic() != null) Services.find(CosmeticsService.class).ifPresent(c -> c.grant(id, r.cosmetic(), source));
    }

    // ------------------------------------------------------------------ AchievementService

    @Override
    public boolean unlocked(UUID player, String achievementId) {
        AchievementData d = players.get(player);
        return d != null && d.unlocked.containsKey(achievementId);
    }

    @Override
    public int points(UUID player) {
        AchievementData d = players.get(player);
        if (d == null) return 0;
        int sum = 0;
        for (String id : d.unlocked.keySet()) {
            AchievementsConfig.Def a = cfg.achievements.get(id);
            if (a != null) sum += a.points();
        }
        return sum;
    }

    @Override
    public int unlockedCount(UUID player) {
        AchievementData d = players.get(player);
        if (d == null) return 0;
        int n = 0;
        for (String id : d.unlocked.keySet()) if (cfg.achievements.containsKey(id)) n++;
        return n;
    }

    @Override
    public boolean unlock(Player player, String achievementId) {
        AchievementsConfig.Def a = cfg.achievements.get(achievementId);
        if (a == null || unlocked(player.getUniqueId(), achievementId) || players.get(player.getUniqueId()) == null) return false;
        unlock(player, a);
        return true;
    }

    /** Admin: forgets an unlock. */
    boolean revoke(UUID player, String achievementId) {
        AchievementData d = players.get(player);
        if (d == null || d.unlocked.remove(achievementId) == null) return false;
        save(player);
        return true;
    }
}
