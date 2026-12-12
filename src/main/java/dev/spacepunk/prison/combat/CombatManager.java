package dev.spacepunk.prison.combat;

import com.google.gson.Gson;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.DrillService;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.GunService;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.ScrapDrops;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.TokenDrops;
import dev.spacepunk.prison.combat.CombatConfig.Loot;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/** Per-player combat data, levels, damage/resist math and every reward payout (Credits, Tokens, items, loot lines). */
final class CombatManager {
    static final String DATA_KEY = "combat";
    private static final Gson GSON = new Gson();

    private final CombatModule module;
    private final Map<UUID, CombatData> data = new HashMap<>();

    CombatManager(CombatModule module) { this.module = module; }

    private CombatConfig cfg() { return module.cfg(); }

    // ------------------------------------------------------------------ data

    void load(PlayerProfile profile) {
        CombatData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null && !json.isBlank()) {
            try {
                d = GSON.fromJson(json, CombatData.class);
            } catch (RuntimeException e) {
                module.plugin().getLogger().warning("[combat] corrupt data for " + profile.uuid() + ", starting fresh");
                profile.moduleData(DATA_KEY + "_corrupt", json);
            }
        }
        if (d == null) d = new CombatData();
        d.fix();
        data.put(profile.uuid(), d);
    }

    CombatData data(UUID id) { return data.get(id); }

    void save(UUID id) {
        CombatData d = data.get(id);
        if (d == null) return;
        Services.find(ProfileService.class).ifPresent(ps -> ps.get(id).ifPresent(p -> {
            p.deferModule(DATA_KEY, () -> GSON.toJson(d));
            ps.markDirty(id);
        }));
    }

    void unload(UUID id) {
        save(id);
        data.remove(id);
    }

    void saveAll() { for (UUID id : new ArrayList<>(data.keySet())) save(id); }

    void changed(Player p) { save(p.getUniqueId()); }

    // ------------------------------------------------------------------ progression lookups

    int grade(UUID id) { return Services.find(ProgressionService.class).map(s -> s.grade(id)).orElse(1); }

    int prestige(UUID id) { return Services.find(ProgressionService.class).map(s -> s.prestige(id)).orElse(0); }

    /** Grade used for money in a zone: your grade clamped to the zone's band (prestige zones are fixed). */
    int effectiveGrade(UUID id, ZoneDef z) {
        if (z == null) return grade(id);
        if (z.fixedGrade() > 0) return z.fixedGrade();
        return Math.max(z.grade(), Math.min(z.maxGrade(), grade(id)));
    }

    double gradeScale(int grade) { return Math.pow(cfg().valueGrowth, Math.max(0, grade - 1)); }

    Optional<EconomyService> economy() { return Services.find(EconomyService.class); }

    String credits(long amount) { return economy().map(e -> e.format(Currency.CREDITS, amount)).orElse(Numbers.shortFormat(amount) + " Credits"); }

    String tokens(long amount) { return economy().map(e -> e.format(Currency.TOKENS, amount)).orElse(amount + " Tokens"); }

    void payCredits(Player p, long amount) {
        if (amount > 0) economy().ifPresent(e -> e.give(p.getUniqueId(), Currency.CREDITS, amount, "income:combat"));
    }

    void payTokens(Player p, long amount) {
        if (amount > 0) economy().ifPresent(e -> e.give(p.getUniqueId(), Currency.TOKENS, amount, "income:combat"));
    }

    boolean takeCredits(Player p, long amount, String reason) {
        if (amount <= 0) return true;
        return economy().map(e -> e.take(p.getUniqueId(), Currency.CREDITS, amount, reason)).orElse(false);
    }

    long balance(Player p) { return economy().map(e -> e.balance(p.getUniqueId(), Currency.CREDITS)).orElse(0L); }

    void give(Player p, ItemStack it) {
        if (it == null) return;
        Map<Integer, ItemStack> left = p.getInventory().addItem(it);
        for (ItemStack rest : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    // ------------------------------------------------------------------ levels

    long xpToNext(int level) { return Math.round(cfg().xpBase * Math.pow(cfg().xpGrowth, Math.max(0, level - 1))); }

    int level(UUID id) {
        CombatData d = data.get(id);
        return d == null ? 1 : d.level;
    }

    void addXp(Player p, long amount) {
        CombatData d = data.get(p.getUniqueId());
        if (d == null || amount <= 0) return;
        d.totalXp += amount;
        if (d.level >= cfg().maxLevel) return;
        d.xp += amount;
        while (d.level < cfg().maxLevel && d.xp >= xpToNext(d.level)) {
            d.xp -= xpToNext(d.level);
            d.level++;
            long reward = Math.round(cfg().levelReward * d.level * gradeScale(grade(p.getUniqueId())));
            payCredits(p, reward);
            p.showTitle(Title.title(Text.mm("<#ff5a3c>COMBAT RATING " + d.level),
                    Text.mm("<gray>+" + Math.round(cfg().damagePerLevel * 100) + "% damage · " + credits(reward)),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            Text.send(p, "<#ff5a3c>Combat Rating " + d.level + "! <gray>Monsters take more damage from you and hit you softer.");
            if (d.level % 10 == 0) Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ff5a3c>" + p.getName() + " reached Combat Rating " + d.level + "!"));
        }
        if (d.level >= cfg().maxLevel) d.xp = 0;
    }

    int bountyLevel(CombatData d, String family) {
        if (d == null) return 0;
        long xp = d.bountyXp(family);
        int lvl = 0;
        long[] t = cfg().bountyLevelXp;
        for (int i = 1; i < t.length; i++) if (xp >= t[i]) lvl = i;
        return lvl;
    }

    /** Bounty experience needed for the next Bounty Level, or -1 at the cap. */
    long nextBountyXp(CombatData d, String family) {
        int lvl = bountyLevel(d, family);
        long[] t = cfg().bountyLevelXp;
        return lvl + 1 < t.length ? t[lvl + 1] : -1;
    }

    // ------------------------------------------------------------------ damage math

    /** Outgoing damage multiplier from a player to a monster (Combat Rating, Bounty Level, prestige perks). */
    double damageMult(Player p, Monsters.Monster m) {
        CombatData d = data.get(p.getUniqueId());
        double mult = 1.0;
        if (d != null) {
            mult *= 1.0 + (d.level - 1) * cfg().damagePerLevel;
            if (m.mob != null) mult *= 1.0 + bountyLevel(d, m.family) * cfg().bountyDamagePerLevel;
        }
        // combat.pve_damage is applied by the prestige module itself on every hit against a non-player.
        if (m.isBoss()) mult *= perk(p.getUniqueId(), dev.spacepunk.prison.api.Perks.BOSS_DAMAGE);
        // Monster armour points: -4% each, like vanilla armour (capped).
        mult *= 1.0 - Math.min(0.6, m.armorPoints * 0.04);
        return mult;
    }

    /** Share of monster damage the player shrugs off (Combat Rating, Bounty Level, Hull Plating). */
    double resist(Player p, Monsters.Monster m) {
        CombatData d = data.get(p.getUniqueId());
        double keep = 1.0;
        if (d != null) {
            keep *= 1.0 - Math.min(cfg().maxResist, (d.level - 1) * cfg().resistPerLevel);
            if (m.mob != null) keep *= 1.0 - Math.min(0.3, bountyLevel(d, m.family) * cfg().bountyResistPerLevel);
        }
        keep *= 1.0 - module.items().platingResist(p);
        return 1.0 - keep;
    }

    double lootMult(UUID id) { return perk(id, dev.spacepunk.prison.api.Perks.PVE_LOOT); }

    /** Prestige perk multiplier (1.0 without the prestige module). */
    static double perk(UUID id, String stat) { return dev.spacepunk.prison.api.Perks.multiplier(id, stat); }

    // ------------------------------------------------------------------ loot

    /** A rolled reward: an item to hand over, or an effect (currency, schematic) with a label. */
    record Reward(String label, ItemStack item, Consumer<Player> effect) {
        void grant(CombatManager m, Player p) {
            if (item != null) m.give(p, item.clone());
            if (effect != null) effect.accept(p);
        }
    }

    /**
     * Rolls loot lines. chanceMult scales every chance (contribution, rank, perks); tier filters min-tier lines;
     * gradeScale applies to credits lines. Returns the rewards that hit, not yet granted.
     */
    List<Reward> roll(Player p, List<Loot> lines, double chanceMult, int tier, double gradeScale) {
        List<Reward> out = new ArrayList<>();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (Loot l : lines) {
            if (l.minTier() > 0 && tier < l.minTier()) continue;
            if (r.nextDouble() >= Math.min(1.0, l.chance() * chanceMult)) continue;
            Reward rw = reward(p, l, gradeScale);
            if (rw != null) out.add(rw);
        }
        return out;
    }

    /** One loot line for the vault: picks a single line by chance weight. */
    Reward rollOne(Player p, List<Loot> lines, double gradeScale) {
        double total = 0;
        for (Loot l : lines) total += l.chance();
        if (total <= 0) return null;
        double pick = ThreadLocalRandom.current().nextDouble(total);
        for (Loot l : lines) {
            pick -= l.chance();
            if (pick <= 0) return reward(p, l, gradeScale);
        }
        return reward(p, lines.get(lines.size() - 1), gradeScale);
    }

    private Reward reward(Player p, Loot l, double gradeScale) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        switch (l.kind()) {
            case "item" -> {
                ItemStack it = module.items().item(l.id(), l.amount());
                return it == null ? null : new Reward(l.amount() + "x " + module.items().name(l.id()), it, null);
            }
            case "ammo" -> {
                GunService gs = Services.find(GunService.class).orElse(null);
                if (gs == null || gs.ammoIds().isEmpty()) return null;
                String id = l.id();
                if ("random".equalsIgnoreCase(id) || !gs.ammoIds().contains(id)) {
                    List<String> ids = new ArrayList<>(gs.ammoIds());
                    id = ids.get(r.nextInt(ids.size()));
                }
                ItemStack it = gs.createAmmo(id, l.amount()).orElse(null);
                return it == null ? null : new Reward(l.amount() + "x ammo", it, null);
            }
            case "parts" -> {
                GunService gs = Services.find(GunService.class).orElse(null);
                return gs == null ? null : new Reward(l.amount() + "x Gun Parts", gs.createParts(l.amount()), null);
            }
            case "gun" -> {
                GunService gs = Services.find(GunService.class).orElse(null);
                ItemStack it = gs == null ? null : gs.createGun(l.id()).orElse(null);
                if (it == null) return null;
                return new Reward("<#ffd23f>a gun!", it, pl -> Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ffd23f>" + pl.getName()
                        + "<gray> pulled a gun from the hulls: <white>" + l.id().replace('_', ' '))));
            }
            case "module" -> {
                DrillService ds = Services.find(DrillService.class).orElse(null);
                if (ds == null) return null;
                Map<String, Double> w = ds.moduleWeights(l.id());
                String id = weighted(w);
                ItemStack it = id == null ? null : ds.createModuleItem(id);
                if (it == null) return null;
                String nm = ds.moduleName(id);
                return new Reward(nm + " <gray>module", it, pl -> Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ffd23f>" + pl.getName()
                        + "<gray> salvaged a drill module from the hulls: " + nm)));
            }
            case "schematic" -> {
                return new Reward(l.id().toLowerCase() + " schematic", null, pl -> {
                    DrillService ds = Services.find(DrillService.class).orElse(null);
                    if (ds == null) return;
                    String id = ds.learnRandomSchematic(pl.getUniqueId(), l.id());
                    if (id != null) Text.send(pl, "<#c46cff>Schematic learned: " + ds.moduleName(id) + " <gray>(Assembly Bench)");
                    else payCredits(pl, Math.round(2000 * gradeScale));
                });
            }
            case "scrap" -> {
                int n = l.amount();
                return new Reward(n + "x scrap roll", null, pl -> ScrapDrops.roll(pl, "combat", n));
            }
            case "tokens" -> {
                long amt = TokenDrops.roll(p.getUniqueId(), l.min(), l.max());
                return new Reward(tokens(amt), null, pl -> payTokens(pl, amt));
            }
            case "credits" -> {
                long base = l.max() > l.min() ? r.nextLong(l.min(), l.max() + 1) : l.min();
                long amt = Math.round(base * gradeScale);
                return new Reward(credits(amt), null, pl -> payCredits(pl, amt));
            }
            default -> {
                return null;
            }
        }
    }

    static String weighted(Map<String, Double> w) {
        if (w == null || w.isEmpty()) return null;
        double total = 0;
        for (double v : w.values()) total += Math.max(0, v);
        if (total <= 0) return w.keySet().iterator().next();
        double pick = ThreadLocalRandom.current().nextDouble(total);
        String last = null;
        for (var e : w.entrySet()) {
            last = e.getKey();
            pick -= Math.max(0, e.getValue());
            if (pick <= 0) return e.getKey();
        }
        return last;
    }

    static long between(long min, long max) {
        return max > min ? ThreadLocalRandom.current().nextLong(min, max + 1) : min;
    }
}
