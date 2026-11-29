package dev.spacepunk.prison.api;

import java.util.UUID;

/**
 * Permanent bonuses from the Shard perk tree and prestige milestones (the prestige module). Any module can read a stat
 * with {@link #value(UUID, String)}; it is 0 when the prestige module is missing or the player has nothing in it.
 * Values are additive fractions: 0.12 means +12%, so multiply by {@link #multiplier(UUID, String)} (1 + value).
 * Some stats are flat amounts instead (noted below). Main thread, online players.
 */
public final class Perks {
    /** Implemented by the prestige module. */
    public interface Provider {
        double value(UUID player, String stat);
    }

    // ---- Excavation (mining) ----
    /** +% Credits when selling ore and goods through progression (applied by the prestige module on OreSellEvent). */
    public static final String MINING_SELL = "mining.sell";
    /** +% ore from every mine break (applied by the prestige module on MineBlocksBrokenEvent). */
    public static final String MINING_YIELD = "mining.yield";
    /** Extra +% ore inside Black Site mines (prestige-only mines). */
    public static final String BLACKSITE_YIELD = "mining.blacksite_yield";
    /** Chance (0.01 = 1%) per hand break to hit a Motherlode: that break's ore x10. */
    public static final String MOTHERLODE = "mining.motherlode";
    /** Negative: drill heat change (-0.2 = 20% less heat). Read by the drill. */
    public static final String HEAT = "mining.heat";
    /** +% cargo hold capacity. Read by progression. */
    public static final String CARGO = "mining.cargo";
    /** +% rare drop odds while mining. Read by rare drops. */
    public static final String RARE_FIND = "mining.rare_find";
    /** Flat: Black Site hazard levels ignored (1 per Rebreather level). */
    public static final String HAZARD_RESIST = "mining.hazard_resist";
    /** Flat: Head Start, Credits at the start of each run, as a multiple of the grade 1 rank-up cost. */
    public static final String HEAD_START = "progression.head_start";
    /** +% every activity Token find (mining, fishing, workshop). Read by TokenDrops and the drill. */
    public static final String TOKEN_FIND = "tokens.find";

    // ---- Deep Waters (fishing). Same names as fishing effects: "fishing." + effect name. ----
    public static final String FISHING_PREFIX = "fishing.";
    /** +% Scales from gutting fish. */
    public static final String FISHING_SCALES = "fishing.scales";

    // ---- Fabrication (workshop) ----
    /** +% bay processing speed (the whole bay runs faster). */
    public static final String WORKSHOP_SPEED = "workshop.speed";
    /** +% Credits for goods sold on the market and through Trade Chutes. */
    public static final String WORKSHOP_VALUE = "workshop.value";
    /** +% (absolute, 0.05 = +5 points) offline catch-up efficiency. */
    public static final String WORKSHOP_OFFLINE = "workshop.offline";
    /** Flat: extra hours of offline catch-up. */
    public static final String WORKSHOP_OFFLINE_HOURS = "workshop.offline_hours";
    /** Negative: machine price change (-0.1 = 10% cheaper). */
    public static final String WORKSHOP_DISCOUNT = "workshop.discount";
    /** +% workshop Token finds (on top of {@link #TOKEN_FIND}). */
    public static final String WORKSHOP_TOKENS = "workshop.tokens";
    /** Chance (0.01 = 1%) that a finished craft makes a second batch. */
    public static final String WORKSHOP_DOUBLE = "workshop.double_craft";

    // ---- Enforcer (combat) ----
    /** +% gun damage to players and monsters (applied by the prestige module on GunHitEvent). */
    public static final String GUN_DAMAGE = "combat.gun_damage";
    /** +% headshot damage (on top of {@link #GUN_DAMAGE}). */
    public static final String HEADSHOT = "combat.headshot";
    /** +% damage to anything that isn't a player: monsters, sea creatures (applied by the prestige module). */
    public static final String PVE_DAMAGE = "combat.pve_damage";
    /** +% damage to bosses. For the monsters module: multiply boss damage by multiplier(BOSS_DAMAGE). */
    public static final String BOSS_DAMAGE = "combat.boss_damage";
    /** +% monster loot rolls. For the monsters module. */
    public static final String PVE_LOOT = "combat.pve_loot";
    /** Damage taken reduction (0.1 = 10% less; applied by the prestige module, capped in prestige.yml). */
    public static final String DAMAGE_RESIST = "combat.damage_resist";
    /** Flat: extra max health in half-hearts (applied by the prestige module as an attribute). */
    public static final String MAX_HEALTH = "combat.max_health";
    /** Share of damage dealt healed back (0.02 = 2%; applied by the prestige module). */
    public static final String LIFESTEAL = "combat.lifesteal";
    /** Negative: gun reload time change (-0.1 = 10% faster). Read by guns. */
    public static final String RELOAD = "combat.reload";

    private static volatile Provider provider;

    private Perks() {}

    /** Called by the prestige module. Null clears it. */
    public static void provider(Provider p) { provider = p; }

    /** The stat for this player, 0 if none. */
    public static double value(UUID player, String stat) {
        Provider p = provider;
        if (p == null || player == null) return 0;
        try {
            return p.value(player, stat);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** 1 + {@link #value}, never below 0. */
    public static double multiplier(UUID player, String stat) {
        return Math.max(0, 1.0 + value(player, stat));
    }
}
