package dev.spacepunk.prison.api;

import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Skills: one 1-50 track for every activity, kept through prestige, shown together in /skills (the skills module).
 * Mining, Fishing and Combat levels are owned by their modules ({@link MiningService}, {@link FishingService},
 * {@link CombatService}); the skills module owns the rest and reads those three for Station Rank and skill perks.
 * Activities report what the player did with {@link #activity}; skills.yml prices it in XP, so tuning stays in one
 * file. {@link #xp} adds raw XP (quest rewards, admin). Both are no-ops when the skills module is missing. Skill perk effects reach other
 * modules as {@link Perks} stats (the skills module is a {@link Perks#source}). Main thread, online players.
 */
public final class Skills {
    public static final String MINING = "mining";
    public static final String FISHING = "fishing";
    public static final String COMBAT = "combat";
    public static final String ENGINEERING = "engineering";
    public static final String AGILITY = "agility";
    public static final String CHEMISTRY = "chemistry";
    public static final String SMUGGLING = "smuggling";
    public static final String GUNNERY = "gunnery";
    public static final String SALVAGE = "salvage";
    public static final String COMMERCE = "commerce";

    /** Implemented by the skills module. */
    public interface Provider {
        /** Adds XP to a skill the skills module owns (ignored for mining, fishing and combat). */
        void xp(Player player, String skill, double amount, String source);

        /** Something the player did that a skill pays XP for (see {@link Skills#activity}). */
        void activity(Player player, String skill, String action, double units, java.util.List<String> tags);

        /** Level of any skill (1 = new), 0 when the player isn't loaded. */
        int level(UUID player, String skill);

        /** Station Rank: the average level of every skill, rounded down. 0 when not loaded. */
        int stationRank(UUID player);
    }

    private static volatile Provider provider;

    private Skills() {}

    /** Called by the skills module. Null clears it. */
    public static void provider(Provider p) { provider = p; }

    /** Gives skill XP. amount is in the skill's own XP units (skills.yml lists what each activity pays). */
    public static void xp(Player player, String skill, double amount, String source) {
        Provider p = provider;
        if (p == null || player == null || amount <= 0) return;
        try {
            p.xp(player, skill, amount, source);
        } catch (RuntimeException ignored) {
            // A skills bug must never break the activity that reported it.
        }
    }

    /**
     * Reports an activity: units of action, with tags that change the price. The actions and tags each skill knows:
     * <ul>
     *   <li>engineering: "craft" (units = items a machine finished; tags: the good's stage "crushed", "washed",
     *   "refined", "alloy" or "component", "quality:&lt;0-2&gt;", "offline" during login catch-up), "assembly" (modules
     *   assembled), "refurbish" (parts repaired)</li>
     *   <li>agility: "run" (a parkour finish; tags "daily" when it got the reward roll, "deck:&lt;1-5&gt;", "expert",
     *   "pb", "record")</li>
     *   <li>chemistry: "dose" (units = doses the cook collected from their own still; tag "ring:&lt;n&gt;")</li>
     *   <li>salvage: "cache" (salvage caches cracked)</li>
     *   <li>commerce: "fee" (units = Credits paid in a fee or tax), "sale" (listings posted, exchange sales)</li>
     * </ul>
     * Main thread.
     */
    public static void activity(Player player, String skill, String action, double units, String... tags) {
        Provider p = provider;
        if (p == null || player == null || units <= 0) return;
        try {
            p.activity(player, skill, action, units, java.util.List.of(tags));
        } catch (RuntimeException ignored) {
            // A skills bug must never break the activity that reported it.
        }
    }

    /** Level of a skill, 0 if unknown. */
    public static int level(UUID player, String skill) {
        Provider p = provider;
        return p == null || player == null ? 0 : p.level(player, skill);
    }

    public static int stationRank(UUID player) {
        Provider p = provider;
        return p == null || player == null ? 0 : p.stationRank(player);
    }
}
