package dev.spacepunk.prison.api;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;

/**
 * Mines: regions that refill. Implemented by the mines module.
 * Other modules (drill enchants) use this to break blocks in bulk and to ask where a block belongs.
 */
public interface MineService {
    /** The mine containing this block, if any. */
    Optional<MineInfo> mineAt(Block block);

    /**
     * Breaks the given blocks on behalf of a player as part of mining (e.g. Shaped Charge, Jackhammer).
     * Blocks outside any mine, or air, are skipped. Fires one {@link dev.spacepunk.prison.api.event.MineBlocksBrokenEvent}
     * with the drops; does NOT drop items in the world. Returns the number of blocks actually broken.
     */
    int breakBlocks(Player player, Collection<Block> blocks, BreakCause cause);

    /**
     * Sets blocks inside mine pits on behalf of a system (mine events: ore surges, cave-in rubble) and keeps each
     * mine's ore count right. Blocks outside any mine, or in a mine that is refilling, are skipped. Fires no event.
     * Returns how many blocks changed.
     */
    default int setBlocks(java.util.Map<Block, org.bukkit.Material> changes) {
        int n = 0;
        for (var e : changes.entrySet()) {
            if (mineAt(e.getKey()).isEmpty()) continue;
            e.getKey().setType(e.getValue(), false);
            n++;
        }
        return n;
    }

    /** Every configured mine in grade order (placed or not). */
    default Collection<? extends MineInfo> mines() { return java.util.List.of(); }

    /** Read-only view of a mine. */
    interface MineInfo {
        String id();
        String displayName();
        /** Minimum grade (1..25) needed to enter. */
        int requiredGrade();
        /** 0.0..1.0 share of blocks still present. */
        double fillRatio();
        /** True if the block is inside the mine's breakable region. */
        boolean contains(Block block);

        /** Where /mine sends players, or null if the mine is not placed. */
        default org.bukkit.Location spawn() { return null; }

        /** World of the pit, or null if the mine is not placed. */
        default org.bukkit.World world() { return null; }

        /**
         * The breakable pit as block coordinates: min corner inclusive, max corner exclusive (so a 33-wide pit is 33
         * long on that axis). Null if the mine is not placed.
         */
        default org.bukkit.util.BoundingBox pitBounds() { return null; }

        /** True while the pit is being refilled (blocks are being rewritten; don't touch them). */
        default boolean refilling() { return false; }

        /** The pit's block mix: material -> weight (not normalised). Empty if unknown. */
        default java.util.Map<org.bukkit.Material, Double> blockMix() { return java.util.Map.of(); }

        /** Minimum prestige needed to enter (0 for normal mines; above 0 for prestige-only Black Site mines). */
        default int requiredPrestige() { return 0; }

        /** Hazard level 0..5 of a Black Site (0 = none). The prestige module applies the hazards. */
        default int hazardLevel() { return 0; }

        /** Multiplier on drill heat in this mine (Black Sites run hot; 1.0 = normal). */
        default double heatMultiplier() { return 1.0; }
    }

    enum BreakCause { HAND, ENCHANT, MODULE, ADMIN }
}
