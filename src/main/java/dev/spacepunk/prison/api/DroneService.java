package dev.spacepunk.prison.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Companion drones: a small drone that follows the player, levels up from what they do while it is deployed and
 * gives a bonus for its type. Implemented by the drones module. Main thread, online players only (0 / empty offline).
 */
public interface DroneService {
    /** Stat names other modules may read with {@link #bonus}. */
    String SELL = "sell", TOKENS = "tokens", SCRAP = "scrap", SCALES = "scales", BORE = "bore";

    /** Id of the deployed drone (e.g. "prospector"), if one is out. */
    Optional<String> deployed(UUID player);

    /** Level of one of the player's drones (0 if they don't own it). */
    int level(UUID player, String droneId);

    /** Highest drone level the player has reached on any drone. */
    int highestLevel(UUID player);

    /**
     * The deployed drone's bonus for a stat, as a fraction (0.12 = +12%), 0 if the deployed drone doesn't give it.
     * The drones module already applies its own bonuses; this is for display or for systems that want to read it.
     */
    double bonus(UUID player, String stat);

    /** Gives drone XP to the deployed drone (quest/event rewards). */
    void giveXp(org.bukkit.entity.Player player, long xp, String reason);

    /** Gives the player a drone chassis at level 1 (rewards). False if unknown or already owned. */
    boolean grant(UUID player, String droneId);
}
