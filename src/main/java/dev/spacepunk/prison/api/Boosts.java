package dev.spacepunk.prison.api;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-wide boosts: temporary or term-long bonuses that apply to everyone, such as a Station Broadcast
 * ("Motherlode Shift: x2 ore") or the elected Station Overseer's perks. The events module sets them; the systems they touch
 * read them. Every source (an event, the Overseer) sets its own stat map, and the sources stack.
 *
 * Two kinds of stat:
 * <ul>
 *   <li>Multiplier stats (1.0 = none, sources multiply): {@link #ORE_YIELD} (applied by the events module to mined
 *   ore), {@link #SELL} (OreSellEvent), {@link #TOKENS} (inside {@link TokenDrops#scale(int, int)}, so every activity
 *   Token find), {@link #RARE_DROPS} (rare drop odds), {@link #SCRAP} (scrap part odds), {@link #WORKSHOP_SPEED}
 *   (workshop processing speed), {@link #EXCHANGE_TAX} (commodity exchange tax), {@link #EVENT_FREQUENCY} and
 *   {@link #EVENT_DURATION} (Station Broadcasts).</li>
 *   <li>Additive stats with the prefix {@link #FISHING_PREFIX} (0 = none, sources add): fishing effect names such
 *   as "fishing.bite-speed" or "fishing.double-catch", added to the angler's effects like a lure.</li>
 * </ul>
 * Thread-safe; reads are cheap.
 */
public final class Boosts {
    public static final String ORE_YIELD = "ore-yield";
    public static final String SELL = "sell";
    public static final String TOKENS = "tokens";
    public static final String RARE_DROPS = "rare-drops";
    public static final String SCRAP = "scrap";
    public static final String WORKSHOP_SPEED = "workshop-speed";
    public static final String EXCHANGE_TAX = "exchange-tax";
    public static final String EVENT_FREQUENCY = "event-frequency";
    public static final String EVENT_DURATION = "event-duration";
    public static final String FISHING_PREFIX = "fishing.";

    private static final Map<String, Map<String, Double>> SOURCES = new ConcurrentHashMap<>();

    private Boosts() {}

    /** Sets (replaces) everything one source boosts, e.g. source "event" or "overseer". Empty or null clears it. */
    public static void set(String source, Map<String, Double> stats) {
        if (stats == null || stats.isEmpty()) SOURCES.remove(source);
        else SOURCES.put(source, Map.copyOf(stats));
    }

    public static void clear(String source) { SOURCES.remove(source); }

    public static boolean additive(String stat) { return stat.startsWith(FISHING_PREFIX); }

    /** Product of every source's multiplier for this stat (1.0 if none). */
    public static double multiplier(String stat) {
        double m = 1.0;
        for (Map<String, Double> s : SOURCES.values()) {
            Double v = s.get(stat);
            if (v != null) m *= Math.max(0, v);
        }
        return m;
    }

    /** Sum of every source's bonus for an additive stat (0 if none). */
    public static double bonus(String stat) {
        double b = 0;
        for (Map<String, Double> s : SOURCES.values()) {
            Double v = s.get(stat);
            if (v != null) b += v;
        }
        return b;
    }

    /** Fishing effect bonuses from every source, effect name (without the prefix) -> amount to add. */
    public static Map<String, Double> fishingBonuses() {
        Map<String, Double> out = new HashMap<>();
        for (Map<String, Double> s : SOURCES.values()) {
            for (Map.Entry<String, Double> e : s.entrySet()) {
                if (e.getKey().startsWith(FISHING_PREFIX)) {
                    out.merge(e.getKey().substring(FISHING_PREFIX.length()), e.getValue(), Double::sum);
                }
            }
        }
        return out;
    }

    /** Snapshot of every source, for menus and /events admin. */
    public static Map<String, Map<String, Double>> sources() { return new LinkedHashMap<>(SOURCES); }
}
