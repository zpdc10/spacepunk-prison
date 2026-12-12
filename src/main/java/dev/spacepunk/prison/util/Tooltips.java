package dev.spacepunk.prison.util;

import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.inventory.ItemStack;

import static io.papermc.paper.datacomponent.DataComponentTypes.*;

/** Hide vanilla component descriptions while retaining custom names, lore and existing flags. */
public final class Tooltips {
    private Tooltips() {}

    public static void custom(ItemStack item) {
        var previous = item.getData(TOOLTIP_DISPLAY);
        var builder = TooltipDisplay.tooltipDisplay();
        if (previous != null) {
            builder.hideTooltip(previous.hideTooltip());
            builder.hiddenComponents(new java.util.HashSet<>(previous.hiddenComponents()));
        }
        item.setData(TOOLTIP_DISPLAY, builder.addHiddenComponents(
                POTION_CONTENTS, SUSPICIOUS_STEW_EFFECTS, STORED_ENCHANTMENTS, WRITTEN_BOOK_CONTENT,
                JUKEBOX_PLAYABLE, BANNER_PATTERNS, INSTRUMENT, MAP_ID, FIREWORK_EXPLOSION,
                FIREWORKS, CHARGED_PROJECTILES, BUNDLE_CONTENTS, CONTAINER));
    }
}
