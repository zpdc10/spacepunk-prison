package dev.spacepunk.prison.mining;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.MiningService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.TokenDrops;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/** Mining level, perks and ore collections. Main thread only. */
final class MiningManager implements MiningService {
    static final String DATA_KEY = "mining";
    private static final Gson GSON = new Gson();

    private final Logger log;
    private MiningConfig cfg;
    private final Map<UUID, MiningData> data = new HashMap<>();
    private MineEvents events;
    private List<Material> collectionOrder;

    MiningManager(Logger log, MiningConfig cfg) {
        this.log = log;
        this.cfg = cfg;
    }

    MiningConfig cfg() { return cfg; }
    void cfg(MiningConfig c) { this.cfg = c; }
    void events(MineEvents e) { this.events = e; }
    MineEvents events() { return events; }

    // ------------------------------------------------------------------ data

    void load(PlayerProfile profile) {
        MiningData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null && !json.isBlank()) {
            try {
                d = GSON.fromJson(json, MiningData.class);
            } catch (JsonParseException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                log.warning("Bad mining data for " + profile.uuid() + ", starting fresh: " + e.getMessage());
            }
        }
        if (d == null) d = new MiningData();
        d.normalize();
        data.put(profile.uuid(), d);
    }

    MiningData data(UUID id) { return data.get(id); }

    void save(UUID id) {
        MiningData d = data.get(id);
        if (d == null) return;
        ProfileService profiles = Services.get(ProfileService.class);
        profiles.get(id).ifPresent(p -> {
            p.deferModule(DATA_KEY, () -> GSON.toJson(d));
            profiles.markDirty(id);
        });
    }

    void unload(UUID id) {
        save(id);
        data.remove(id);
    }

    void saveAll() {
        for (UUID id : new ArrayList<>(data.keySet())) save(id);
    }

    // ------------------------------------------------------------------ levels

    int level(UUID id) {
        MiningData d = data.get(id);
        return d == null ? 0 : d.level;
    }

    boolean has(Player p, String perkId) {
        MiningData d = data.get(p.getUniqueId());
        return d != null && cfg.has(d.level, perkId);
    }

    /** 0..1 progress into the current level. */
    double progress(MiningData d) {
        if (d.level >= cfg.maxLevel) return 1;
        return Math.max(0, Math.min(1, d.xp / cfg.xpFor(d.level)));
    }

    /** XP for blocks broken in a mine of this grade. */
    double blockXp(int blocks, boolean hand, int mineGrade) {
        return blocks * (hand ? cfg.xpHand : cfg.xpArea) * Math.pow(cfg.xpGradeGrowth, Math.max(0, mineGrade - 1));
    }

    void addXp(Player p, double xp) {
        MiningData d = data.get(p.getUniqueId());
        if (d == null || xp <= 0) return;
        d.totalXp += xp;
        if (d.level >= cfg.maxLevel) return;
        d.xp += xp;
        while (d.level < cfg.maxLevel && d.xp >= cfg.xpFor(d.level)) {
            d.xp -= cfg.xpFor(d.level);
            d.level++;
            levelUp(p, d);
        }
        if (d.level >= cfg.maxLevel) d.xp = 0;
    }

    private void levelUp(Player p, MiningData d) {
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
        Text.send(p, "<#c8743a><bold>MINING LEVEL " + d.level + "</bold> <gray>· mined ore sells for <white>+"
                + pct(sellBonus(d.level)) + "</white>");
        for (MiningConfig.Perk perk : cfg.perks.values()) {
            if (perk.level() == d.level) {
                Text.send(p, "<#ffd23f>Perk unlocked: <white>" + perk.name() + " <dark_gray>· <gray>" + perk.description());
                p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.2f);
            }
        }
        if (cfg.broadcastEvery > 0 && d.level % cfg.broadcastEvery == 0) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + "<#c8743a>" + p.getName() + "<gray> reached Mining level <white>" + d.level));
        }
        Objectives.report(p, ObjectiveTypes.MINING_LEVEL, 1, "level:" + d.level);
        save(p.getUniqueId());
    }

    void setLevel(Player p, int level) {
        MiningData d = data.get(p.getUniqueId());
        if (d == null) return;
        d.level = Math.max(1, Math.min(cfg.maxLevel, level));
        d.xp = 0;
        save(p.getUniqueId());
    }

    /** Sell bonus from level and Foreman (0.25 = +25%). */
    double sellBonus(int level) {
        double b = cfg.sellPerLevel * Math.max(0, level - 1);
        if (cfg.has(level, "foreman")) b += cfg.perk("foreman").d("sell-bonus", 0.05);
        return b;
    }

    double prospectorChance(int level) {
        MiningConfig.Perk perk = cfg.perk("prospector");
        if (perk == null || level < perk.level()) return 0;
        return perk.d("chance", 0.02) + perk.d("chance-per-level", 0.001) * (level - perk.level());
    }

    // ------------------------------------------------------------------ collections

    /** Every sellable block in any mine's mix, in mine grade order. */
    List<Material> collectionOrder() {
        if (collectionOrder != null && !collectionOrder.isEmpty()) return collectionOrder;
        Set<Material> out = new LinkedHashSet<>();
        Optional<ProgressionService> prog = Services.find(ProgressionService.class);
        Services.find(MineService.class).ifPresent(ms -> {
            List<MineService.MineInfo> mines = new ArrayList<>(ms.mines());
            mines.sort(java.util.Comparator.comparingInt(MineService.MineInfo::requiredGrade));
            for (MineService.MineInfo m : mines) {
                for (Material mat : m.blockMix().keySet()) {
                    if (prog.isEmpty() || prog.get().sellPrice(mat) > 0) out.add(mat);
                }
            }
        });
        collectionOrder = new ArrayList<>(out);
        return collectionOrder;
    }

    void resetCollectionOrder() { collectionOrder = null; }

    static String key(Material m) { return m.getKey().getKey(); }

    /** Counts blocks broken for the collections and pays any new tiers. */
    void collect(Player p, Map<Material, Long> blocks) {
        MiningData d = data.get(p.getUniqueId());
        if (d == null || blocks.isEmpty()) return;
        double mult = 1.0;
        if (cfg.has(d.level, "geologist")) mult += cfg.perk("geologist").d("collection-bonus", 0.25);
        for (Map.Entry<Material, Long> e : blocks.entrySet()) {
            if (e.getValue() <= 0 || !collectionOrder().contains(e.getKey())) continue;
            String k = key(e.getKey());
            long add = e.getValue();
            if (mult > 1.0) {
                double c = d.carry.getOrDefault(k, 0.0) + e.getValue() * (mult - 1.0);
                long whole = (long) c;
                add += whole;
                d.carry.put(k, c - whole);
            }
            long count = d.collected.merge(k, add, Long::sum);
            int tier = cfg.tier(count);
            int claimed = d.tierClaimed.getOrDefault(k, 0);
            while (claimed < tier) {
                claimed++;
                d.tierClaimed.put(k, claimed);
                tierReward(p, d, e.getKey(), claimed);
            }
        }
    }

    private void tierReward(Player p, MiningData d, Material mat, int tier) {
        long xp = cfg.at(cfg.tierXp, tier - 1);
        long tokensBase = cfg.at(cfg.tierTokens, tier - 1);
        long tokens = tokensBase > 0 ? Math.max(1, Math.round(tokensBase * TokenDrops.scale(p.getUniqueId()))) : 0;
        if (tokens > 0) Services.find(EconomyService.class).ifPresent(e -> e.give(p.getUniqueId(), Currency.TOKENS, tokens, "mining:collection"));
        String name = itemName(mat);
        Text.send(p, "<#c8743a>Ore collection: <white>" + name + " tier " + tier + "</white> <gray>· +"
                + pct(cfg.sellPerTier * tier) + " " + name + " value"
                + (tokens > 0 ? " · <aqua>+" + Numbers.shortFormat(tokens) + " Tokens" : "")
                + (xp > 0 ? " <gray>· <#c8743a>+" + Numbers.shortFormat(xp) + " Mining XP" : ""));
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.2f);
        if (xp > 0) addXp(p, xp);
        save(p.getUniqueId());
    }

    /** Sell bonus for one material from the player's collection tier. */
    double collectionBonus(MiningData d, Material mat) {
        return cfg.sellPerTier * d.tierClaimed.getOrDefault(key(mat), 0);
    }

    static String itemName(Material mat) {
        return Services.find(ProgressionService.class).map(s -> s.itemName(mat.getKey().toString()))
                .filter(s -> s != null && !s.isBlank())
                .orElseGet(() -> {
                    String s = mat.getKey().getKey().replace('_', ' ');
                    StringBuilder b = new StringBuilder();
                    for (String w : s.split(" ")) {
                        if (w.isEmpty()) continue;
                        b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
                    }
                    return b.toString().trim();
                });
    }

    static String pct(double v) {
        double p = v * 100;
        if (Math.abs(p - Math.round(p)) < 0.05) return Math.round(p) + "%";
        return String.format(Locale.ROOT, "%.1f%%", p);
    }

    // ------------------------------------------------------------------ rewards

    /** Gives a scaled Token roll and returns the amount. */
    long giveTokens(Player p, long[] range, double bonus, String reason) {
        long t = TokenDrops.roll(p.getUniqueId(), range[0], range[1]);
        t = Math.max(1, Math.round(t * (1 + bonus)));
        long amount = t;
        Services.find(EconomyService.class).ifPresent(e -> e.give(p.getUniqueId(), Currency.TOKENS, amount, reason));
        return amount;
    }

    // ------------------------------------------------------------------ MiningService

    @Override public int miningLevel(UUID player) { return level(player); }

    @Override public int maxMiningLevel() { return cfg.maxLevel; }

    @Override public void giveMiningXp(Player player, long xp, String reason) { addXp(player, xp); }

    @Override public long collected(UUID player, Material material) {
        MiningData d = data.get(player);
        return d == null ? 0 : d.collected.getOrDefault(key(material), 0L);
    }

    @Override public int collectionTier(UUID player, Material material) {
        MiningData d = data.get(player);
        return d == null ? 0 : d.tierClaimed.getOrDefault(key(material), 0);
    }

    @Override public Optional<String> activeEvent(String mineId) {
        return events == null ? Optional.empty() : events.activeId(mineId);
    }
}
