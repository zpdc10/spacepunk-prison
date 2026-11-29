package dev.spacepunk.prison.api;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * The Mining skill (level 1-50 with perks), ore collections and mine events. Implemented by the mining module.
 * Main thread, online players only (offline players read as level 0 / 0 collected).
 */
public interface MiningService {
    /** Mining skill level (1..max), 0 if not loaded. Kept through prestige. */
    int miningLevel(UUID player);

    /** Highest Mining level. */
    int maxMiningLevel();

    /** Adds Mining XP (for example as a quest reward). */
    void giveMiningXp(Player player, long xp, String reason);

    /** Blocks of one material this player has mined, for the ore collections. */
    long collected(UUID player, Material material);

    /** Collection tier reached for one material (0 = none). */
    int collectionTier(UUID player, Material material);

    /** Id of the event running in a mine right now ("ore_surge", "gas_leak", "cave_in", "patrol_drone"), if any. */
    Optional<String> activeEvent(String mineId);
}
