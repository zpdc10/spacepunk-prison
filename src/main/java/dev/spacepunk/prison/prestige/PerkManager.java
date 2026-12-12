package dev.spacepunk.prison.prestige;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.prestige.PrestigeConfig.Milestone;
import dev.spacepunk.prison.prestige.PrestigeConfig.PerkDef;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Shard perk tree and prestige milestones: player data, stat totals (served to every module through
 * {@link Perks}), buying, respec, milestone claims and Head Start. Main thread.
 */
final class PerkManager implements Perks.Provider {
    static final String DATA_KEY = "prestige";
    private static final Gson GSON = new Gson();

    private final Plugin plugin;
    private final Supplier<PrestigeConfig> cfg;
    private final NamespacedKey healthKey;
    private final Map<UUID, PerkData> data = new HashMap<>();
    private final Map<UUID, Map<String, Double>> stats = new HashMap<>();

    PerkManager(Plugin plugin, Supplier<PrestigeConfig> cfg) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.healthKey = new NamespacedKey(plugin, "perk_max_health");
    }

    PrestigeConfig cfg() { return cfg.get(); }

    // ------------------------------------------------------------------ data

    void load(PlayerProfile profile) {
        PerkData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null && !json.isBlank()) {
            try {
                d = GSON.fromJson(json, PerkData.class);
            } catch (JsonParseException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                plugin.getLogger().warning("[prestige] bad perk data for " + profile.uuid() + ", starting fresh: " + e.getMessage());
            }
        }
        if (d == null) d = new PerkData();
        d.normalize();
        data.put(profile.uuid(), d);
        recompute(profile.uuid());
    }

    void unload(UUID id) {
        save(id);
        data.remove(id);
        stats.remove(id);
    }

    PerkData data(UUID id) { return data.get(id); }

    void save(UUID id) {
        PerkData d = data.get(id);
        if (d == null) return;
        ProfileService profiles = Services.get(ProfileService.class);
        profiles.get(id).ifPresent(p -> {
            p.deferModule(DATA_KEY, () -> GSON.toJson(d));
            profiles.markDirty(id);
        });
    }

    void saveAll() { for (UUID id : List.copyOf(data.keySet())) save(id); }

    // ------------------------------------------------------------------ stats

    @Override
    public double value(UUID player, String stat) {
        Map<String, Double> s = stats.get(player);
        return s == null ? 0 : s.getOrDefault(stat, 0.0);
    }

    /** Totals every bought perk level and claimed milestone, then applies caps. */
    void recompute(UUID id) {
        PerkData d = data.get(id);
        if (d == null) return;
        PrestigeConfig c = cfg();
        Map<String, Double> s = new HashMap<>();
        for (Map.Entry<String, Integer> e : d.perks.entrySet()) {
            PerkDef def = c.perks.get(e.getKey());
            if (def == null || def.stat().isEmpty()) continue;
            s.merge(def.stat(), def.perLevel() * Math.min(e.getValue(), def.maxLevel()), Double::sum);
        }
        for (int m : d.milestones) {
            Milestone ms = c.milestones.get(m);
            if (ms != null) ms.stats().forEach((k, v) -> s.merge(k, v, Double::sum));
        }
        for (Map.Entry<String, Double> cap : c.caps.entrySet()) {
            s.computeIfPresent(cap.getKey(), (k, v) -> Math.min(v, cap.getValue()));
        }
        stats.put(id, s);
        Player p = Bukkit.getPlayer(id);
        if (p != null) applyHealth(p);
    }

    void recomputeAll() { for (UUID id : List.copyOf(data.keySet())) recompute(id); }

    /** Reinforced Frame: extra max health as an attribute modifier. */
    void applyHealth(Player p) {
        AttributeInstance inst = p.getAttribute(Attribute.MAX_HEALTH);
        if (inst == null) return;
        for (AttributeModifier m : List.copyOf(inst.getModifiers())) {
            if (healthKey.equals(m.getKey())) inst.removeModifier(m);
        }
        double extra = value(p.getUniqueId(), Perks.MAX_HEALTH);
        if (extra > 0) {
            inst.addModifier(new AttributeModifier(healthKey, extra, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        }
    }

    void clearHealth(Player p) {
        AttributeInstance inst = p.getAttribute(Attribute.MAX_HEALTH);
        if (inst == null) return;
        for (AttributeModifier m : List.copyOf(inst.getModifiers())) {
            if (healthKey.equals(m.getKey())) inst.removeModifier(m);
        }
    }

    // ------------------------------------------------------------------ buying

    enum BuyResult { OK, MAXED, PRESTIGE, REQUIRES, POOR, NOT_LOADED }

    int prestige(UUID id) {
        return Services.find(ProgressionService.class).map(s -> {
            try {
                return s.prestige(id);
            } catch (RuntimeException e) {
                return 0;
            }
        }).orElse(0);
    }

    BuyResult check(UUID id, PerkDef def) {
        PerkData d = data.get(id);
        if (d == null) return BuyResult.NOT_LOADED;
        int lvl = d.level(def.id());
        if (lvl >= def.maxLevel()) return BuyResult.MAXED;
        if (prestige(id) < def.prestige()) return BuyResult.PRESTIGE;
        for (Map.Entry<String, Integer> r : def.requires().entrySet()) {
            if (d.level(r.getKey()) < r.getValue()) return BuyResult.REQUIRES;
        }
        long cost = def.costOf(lvl + 1);
        if (Services.get(EconomyService.class).balance(id, Currency.SHARDS) < cost) return BuyResult.POOR;
        return BuyResult.OK;
    }

    BuyResult buy(Player p, PerkDef def) {
        UUID id = p.getUniqueId();
        BuyResult r = check(id, def);
        if (r != BuyResult.OK) return r;
        PerkData d = data.get(id);
        int next = d.level(def.id()) + 1;
        long cost = def.costOf(next);
        if (!Services.get(EconomyService.class).take(id, Currency.SHARDS, cost, "prestige:perk")) return BuyResult.POOR;
        d.perks.put(def.id(), next);
        d.spent += cost;
        recompute(id);
        save(id);
        p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 1.3f);
        Text.send(p, "<light_purple>◆ Perk installed:</light_purple> <white>" + def.name() + " " + roman(next)
                + "</white> <dark_gray>(" + bonusText(def, next) + "<dark_gray>)");
        return BuyResult.OK;
    }

    /** Milliseconds until the player may respec again (0 = now). */
    long respecWait(UUID id) {
        PerkData d = data.get(id);
        if (d == null) return 0;
        long cd = Math.round(cfg().respecCooldownHours * 3_600_000L);
        return Math.max(0, d.lastRespec + cd - System.currentTimeMillis());
    }

    long respecRefund(UUID id) {
        PerkData d = data.get(id);
        return d == null ? 0 : (long) Math.floor(d.spent * cfg().respecRefund);
    }

    /** Clears every perk and refunds part of the Shards spent. Returns the refund, or -1 if not allowed. */
    long respec(Player p) {
        UUID id = p.getUniqueId();
        PerkData d = data.get(id);
        if (d == null || d.perks.isEmpty() || respecWait(id) > 0) return -1;
        long refund = respecRefund(id);
        d.perks.clear();
        d.spent = 0;
        d.lastRespec = System.currentTimeMillis();
        if (refund > 0) Services.get(EconomyService.class).give(id, Currency.SHARDS, refund, "prestige:respec");
        recompute(id);
        save(id);
        return refund;
    }

    // ------------------------------------------------------------------ milestones

    /** Defines every milestone title and skin in the cosmetics wardrobe (cosmetics module, if present). */
    void defineCosmetics() {
        Optional<CosmeticsService> cos = Services.find(CosmeticsService.class);
        if (cos.isEmpty()) return;
        for (Milestone m : cfg().milestones.values()) {
            String source = "Prestige " + m.prestige() + " milestone";
            if (m.title() != null && !m.title().isBlank()) {
                cos.get().define(new CosmeticsService.Definition(m.titleId(), CosmeticsService.Kind.TITLE, m.title(), m.title(),
                        rarityFor(m.prestige()), source));
            }
            if (m.skin() != null) {
                cos.get().define(new CosmeticsService.Definition(m.skin().id(), CosmeticsService.Kind.DRILL_SKIN, m.skin().name(),
                        "drill_skin/" + m.skin().id().replace("prestige_skin_", "prestige_"), m.skin().rarity(), source));
            }
        }
    }

    private static String rarityFor(int prestige) {
        if (prestige >= 75) return "mythic";
        if (prestige >= 50) return "legendary";
        if (prestige >= 25) return "epic";
        if (prestige >= 10) return "rare";
        return "common";
    }

    /**
     * Claims every milestone at or below the player's prestige that isn't claimed yet (on prestige, on join, after an
     * admin change), and makes sure the wardrobe has the cosmetics of every claimed milestone.
     */
    void claimMilestones(Player p) {
        UUID id = p.getUniqueId();
        PerkData d = data.get(id);
        if (d == null) return;
        int prestige = prestige(id);
        boolean changed = false;
        for (Milestone m : cfg().milestones.headMap(prestige, true).values()) {
            if (!d.milestones.add(m.prestige())) continue;
            changed = true;
            if (m.shards() > 0) Services.get(EconomyService.class).give(id, Currency.SHARDS, m.shards(), "prestige:milestone");
            announce(p, m);
        }
        if (changed) {
            recompute(id);
            save(id);
        }
        Services.find(CosmeticsService.class).ifPresent(cos -> {
            for (int claimed : d.milestones) {
                Milestone m = cfg().milestones.get(claimed);
                if (m == null) continue;
                String source = "Prestige " + m.prestige();
                if (m.title() != null && !m.title().isBlank() && !cos.owns(id, m.titleId())) cos.grant(id, m.titleId(), source);
                if (m.skin() != null && !cos.owns(id, m.skin().id())) cos.grant(id, m.skin().id(), source);
            }
        });
    }

    private void announce(Player p, Milestone m) {
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.0f);
        StringBuilder sb = new StringBuilder("<light_purple><bold>PRESTIGE " + m.prestige() + " MILESTONE</bold></light_purple>");
        if (m.title() != null) sb.append("\n <gray>Title unlocked: ").append(m.title());
        if (m.skin() != null) sb.append("\n <gray>Drill skin unlocked: ").append(m.skin().name());
        if (m.shards() > 0) sb.append("\n <gray>Bonus: <light_purple>+").append(m.shards()).append(" ◆ Shards");
        for (Map.Entry<String, Double> s : m.stats().entrySet()) sb.append("\n <gray>Permanent: <white>").append(statText(s.getKey(), s.getValue()));
        sb.append("\n <dark_gray>Equip titles and skins in /cosmetics · see every milestone in /milestones");
        Text.send(p, sb.toString());
        if (m.prestige() >= 25) {
            String line = "<light_purple>◆</light_purple> <white>" + p.getName() + "</white> <gray>reached the <light_purple>Prestige "
                    + m.prestige() + "</light_purple> milestone" + (m.title() != null ? " and earned " + m.title() : "") + "<gray>.";
            for (Player o : Bukkit.getOnlinePlayers()) if (o != p) Text.send(o, line);
        }
    }

    /** Head Start: Credits at the start of a new run, as a multiple of the grade 1 rank-up cost. */
    void headStart(Player p, int newPrestige) {
        UUID id = p.getUniqueId();
        PerkData d = data.get(id);
        if (d == null || newPrestige <= d.headStartPaid) return;
        d.headStartPaid = newPrestige;
        save(id);
        double rankups = value(id, Perks.HEAD_START);
        if (rankups <= 0) return;
        long base = Services.find(ProgressionService.class).map(s -> s.nextGradeCost(id)).orElse(0L);
        long credits = Math.round(base * rankups);
        if (credits <= 0) return;
        // Not server income ("sell:"/"income:"): a perk payout doesn't count toward "earned this run".
        Services.get(EconomyService.class).give(id, Currency.CREDITS, credits, "perk:head-start");
        Text.send(p, "<light_purple>◆ Head Start:</light_purple> <gray>your new run begins with "
                + Services.get(EconomyService.class).format(Currency.CREDITS, credits) + "<gray>.");
    }

    // ------------------------------------------------------------------ text

    /** "+6% Credits from selling ore and goods" for a perk at a level. */
    String bonusText(PerkDef def, int level) {
        return statText(def.format(), def.perLevel() * level, def.description());
    }

    String statText(String format, double v, String description) {
        String amount = switch (format) {
            case "minus-percent" -> "-" + pct(Math.abs(v));
            case "chance" -> pct(v) + " chance";
            case "flat" -> "+" + num(v);
            case "hearts" -> "+" + num(v / 2) + " ❤";
            case "hours" -> "+" + num(v) + "h";
            case "rankups" -> num(v) + "x a grade 1 rank-up in";
            default -> "+" + pct(v);
        };
        return "<white>" + amount + "</white> <gray>" + description;
    }

    /** Text for a milestone stat by stat name (uses the first perk with that stat for wording). */
    String statText(String stat, double v) {
        for (PerkDef def : cfg().perks.values()) {
            if (def.stat().equals(stat)) return statText(def.format(), v, def.description());
        }
        return "+" + num(v) + " " + stat;
    }

    static String pct(double v) {
        double p = v * 100;
        return (Math.abs(p - Math.round(p)) < 0.05 ? Long.toString(Math.round(p)) : String.format(Locale.ROOT, "%.1f", p)) + "%";
    }

    static String num(double v) {
        return Math.abs(v - Math.round(v)) < 0.05 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
    }

    static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : Integer.toString(n);
    }

    String shards(UUID id) {
        return Numbers.shortFormat(Services.get(EconomyService.class).balance(id, Currency.SHARDS));
    }
}
