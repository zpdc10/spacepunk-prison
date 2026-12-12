package dev.spacepunk.prison.util;

import org.bukkit.entity.Player;

public final class PlayerMovement {
    private PlayerMovement() {}

    /** Test a thin slice immediately under the feet, excluding walls at the sides. */
    public static boolean grounded(Player player) {
        var feet = player.getBoundingBox();
        double floor = feet.getMinY();
        return player.getWorld().hasCollisionsIn(feet.resize(
                feet.getMinX() + 0.001, floor - 0.03, feet.getMinZ() + 0.001,
                feet.getMaxX() - 0.001, floor, feet.getMaxZ() - 0.001));
    }
}
