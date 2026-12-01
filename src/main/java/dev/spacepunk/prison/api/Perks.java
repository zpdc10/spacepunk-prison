package dev.spacepunk.prison.api;

import java.util.UUID;

/**
 * Permanent bonuses: the Shard perk tree and prestige milestones (the prestige module, {@link #provider}), plus any
 * extra sources added with {@link #source} (the skills module: skill levels and skill perks). Every source's value for a
 * stat is added together. Any module can read a stat with {@link #value(UUID, String)}; it is 0 when no source has it.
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

    // ---- Skills (the skills module). Stats that other modules read for skill perks. ----
    /** Negative: workshop machine heat gain change (-0.2 = 20% less heat). Read by workshop. */
    public static final String WORKSHOP_HEAT = "workshop.heat";
    /** Absolute: added to every machine's Refined chance (Pristine gets a third of it). Read by workshop. */
    public static final String WORKSHOP_QUALITY = "workshop.quality";
    /** +% Bay Locker capacity. Read by workshop. */
    public static final String WORKSHOP_LOCKER = "workshop.locker";
    /** +% Credits and Tokens from daily parkour reward rolls. Read by parkour. */
    public static final String PARKOUR_REWARD = "parkour.reward";
    /** Chance (0.1 = 10%) that a daily parkour reward rolls a second time. Read by parkour. */
    public static final String PARKOUR_DOUBLE = "parkour.double_roll";
    /** Flat: extra blocks of range for data core sparks, and a third of it for the grab range. Read by parkour. */
    public static final String PARKOUR_CORE_SENSE = "parkour.core_sense";
    /** Unused since falls stopped giving Speed (kept so the API stays additive). Nothing grants or reads it. */
    public static final String PARKOUR_RECOVERY = "parkour.recovery";
    /** +% walking speed in the station hub. Applied by the skills module. */
    public static final String HUB_SPEED = "agility.hub_speed";
    /** +% Undercroft still cook speed (stored on the still when the cook starts). Read by undercroft. */
    public static final String CHEM_SPEED = "chemistry.cook_speed";
    /** +% doses when the cook collects their own still. Read by undercroft. */
    public static final String CHEM_DOSES = "chemistry.doses";
    /** +% stim high duration. Read by undercroft. */
    public static final String CHEM_HIGH = "chemistry.high";
    /** Negative: stim comedown duration change. Read by undercroft. */
    public static final String CHEM_COMEDOWN = "chemistry.comedown";
    /** +% time other players need to crack your still (stored on the still). Read by undercroft. */
    public static final String CHEM_GUARD = "chemistry.guard";
    /** Negative: checkpoint scanner detection chance change. Read by undercroft. */
    public static final String SMUGGLE_DETECT = "smuggling.detect";
    /** Negative: checkpoint bribe cost change. Read by undercroft. */
    public static final String SMUGGLE_BRIBE = "smuggling.bribe";
    /** Flat: contraband stacks the scanner never finds, on top of Smuggler's Linings. Read by undercroft. */
    public static final String SMUGGLE_HIDE = "smuggling.hide";
    /** +% Credits from the fence. Read by undercroft. */
    public static final String SMUGGLE_FENCE = "smuggling.fence";
    /** Negative: time to crack someone else's still. Read by undercroft. */
    public static final String SMUGGLE_CRACK = "smuggling.crack";
    /** Negative: gun spread change (both hip and sneaking). Read by guns. */
    public static final String GUN_SPREAD = "guns.spread";
    /** Negative: gun recoil change. Read by guns. */
    public static final String GUN_RECOIL = "guns.recoil";
    /** +% magazine size. Read by guns. */
    public static final String GUN_MAGAZINE = "guns.magazine";
    /** Chance (0.1 = 10%) that a shot doesn't use a round. Read by guns. */
    public static final String GUN_AMMO_SAVE = "guns.ammo_save";
    /** +% scrap part odds from every activity. Read by rare drops. */
    public static final String SALVAGE_SCRAP = "salvage.scrap";
    /** +% Credits and Tokens inside salvage caches. Read by rare drops. */
    public static final String SALVAGE_CACHE = "salvage.cache";
    /** Chance (0.05 = 5%) that a relic find comes as two. Read by rare drops. */
    public static final String SALVAGE_RELIC = "salvage.relic_double";
    /** Negative: Black Market listing fee change. Read by auction. */
    public static final String AUCTION_FEE = "commerce.auction_fee";
    /** Flat: extra Black Market listing slots. Read by auction. */
    public static final String AUCTION_LISTINGS = "commerce.auction_listings";
    /** Negative: Commodity Exchange seller tax change (sales while the seller is online). Read by exchange. */
    public static final String EXCHANGE_TAX = "commerce.exchange_tax";
    /** Flat: extra open Commodity Exchange orders. Read by exchange. */
    public static final String EXCHANGE_ORDERS = "commerce.exchange_orders";
    /** Negative: knockout slowness duration change in the Derelict Hulls. Read by combat. */
    public static final String KNOCKOUT = "combat.knockout";
    /** +% Bounty experience (Bounty Levels). Read by combat. */
    public static final String BOUNTY_XP = "combat.bounty_xp";
    /** Negative: melee ability cooldown change (-0.1 = 10% shorter). Handling only. Read by melee. */
    public static final String MELEE_COOLDOWN = "melee.ability_cooldown";
    /** Chance (0.25 = 25%) that a melee hit counts twice toward revealing the weapon's hidden quirk. Read by melee. */
    public static final String MELEE_QUIRK_SENSE = "melee.quirk_sense";

    private static volatile Provider provider;
    private static final java.util.Map<String, Provider> SOURCES = new java.util.concurrent.ConcurrentHashMap<>();

    private Perks() {}

    /** Called by the prestige module. Null clears it. */
    public static void provider(Provider p) { provider = p; }

    /** Adds (or with null removes) an extra source whose values are added to the prestige module's. */
    public static void source(String id, Provider p) {
        if (id == null) return;
        if (p == null) SOURCES.remove(id);
        else SOURCES.put(id, p);
    }

    /** The stat for this player (every source added together), 0 if none. */
    public static double value(UUID player, String stat) {
        if (player == null) return 0;
        double v = 0;
        Provider p = provider;
        if (p != null) v += safe(p, player, stat);
        if (!SOURCES.isEmpty()) for (Provider s : SOURCES.values()) v += safe(s, player, stat);
        return v;
    }

    private static double safe(Provider p, UUID player, String stat) {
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
