package dev.spacepunk.prison.api;

import java.util.UUID;

/**
 * Fishing: the station's flooded decks, rods, catches and sea creatures. Implemented by the fishing module.
 * Main thread, online players only (offline players read as 0).
 */
public interface FishingService {
    /** Fishing skill level (1..max). */
    int fishingLevel(UUID player);

    /** Total catches (fish, junk and treasure) since the player started fishing. */
    long totalCatches(UUID player);

    /** Times this player has caught one species, by fish id (e.g. "rust_minnow"). */
    long caught(UUID player, String fishId);

    /** Scales: the fishing upgrade material (gut fish, fight sea creatures). */
    long scales(UUID player);

    /** Adds Scales, for example as a quest reward. */
    void giveScales(UUID player, long amount, String reason);

    /** Rod tier index (0 = first tier in fishing.yml rod.tiers). */
    int rodTier(UUID player);

    // ---- Fish as items (for the commodity exchange and rewards). Defaults keep other implementations compiling. ----

    /** Every fish species id, in fishing.yml order. */
    default java.util.List<String> fishIds() { return java.util.List.of(); }

    /** Coloured display name (MiniMessage) of a species, or the id if unknown. */
    default String fishName(String fishId) { return fishId; }

    /** Rarity id of a species ("common".."legendary"), or null if unknown. */
    default String fishRarity(String fishId) { return null; }

    /** Base market value of one fish of this species (Credits, before bonuses). 0 if unknown. */
    default double fishValue(String fishId) { return 0; }

    /** A stack of ordinary (non-trophy) fish of this species, or empty for an unknown id. */
    default java.util.Optional<org.bukkit.inventory.ItemStack> createFish(String fishId, int amount) { return java.util.Optional.empty(); }

    /** Species id of an ordinary fish item (trophies, junk and other items are empty). */
    default java.util.Optional<String> fishId(org.bukkit.inventory.ItemStack item) { return java.util.Optional.empty(); }
}
