package dev.spacepunk.prison.station;

import org.bukkit.block.data.BlockData;

import static dev.spacepunk.prison.station.Canvas.data;

/**
 * Hub blocks. Most are blocks the resource pack retextures into grungy station parts (hull plating, rusted
 * copper panels, slag tiles, froglight strip lights), so the hub matches the mines.
 */
final class Palette {
    private Palette() {}

    static final BlockData HULL = data("minecraft:polished_deepslate");
    static final BlockData HULL_TILE = data("minecraft:deepslate_tiles", "minecraft:polished_deepslate");
    static final BlockData PLATE = data("minecraft:waxed_weathered_cut_copper");
    static final BlockData PLATE_DARK = data("minecraft:waxed_oxidized_cut_copper", "minecraft:waxed_weathered_cut_copper");
    static final BlockData BRICK = data("minecraft:polished_blackstone_bricks");
    static final BlockData BRICK_CRACKED = data("minecraft:cracked_polished_blackstone_bricks");
    static final BlockData TRIM = data("minecraft:smooth_basalt");
    static final BlockData FLOOR_A = data("minecraft:polished_andesite");
    static final BlockData FLOOR_B = data("minecraft:polished_tuff", "minecraft:smooth_stone");
    static final BlockData FLOOR_PAD = data("minecraft:smooth_stone");
    static final BlockData GRATE = data("minecraft:waxed_copper_grate", "minecraft:iron_bars");
    static final BlockData SLAB = data("minecraft:smooth_stone_slab[type=bottom]");
    static final BlockData PIPE_X = data("minecraft:polished_basalt[axis=x]");
    static final BlockData PIPE_Z = data("minecraft:polished_basalt[axis=z]");
    static final BlockData PIPE_Y = data("minecraft:polished_basalt[axis=y]");

    static final BlockData LIGHT = data("minecraft:sea_lantern");
    static final BlockData WARM = data("minecraft:ochre_froglight[axis=y]", "minecraft:ochre_froglight");
    static final BlockData GREEN = data("minecraft:verdant_froglight[axis=y]", "minecraft:verdant_froglight");
    static final BlockData VIOLET = data("minecraft:pearlescent_froglight[axis=y]", "minecraft:pearlescent_froglight");
    static final BlockData ORANGE = data("minecraft:shroomlight");
    static final BlockData LANTERN = data("minecraft:lantern[hanging=true]");

    static final BlockData WINDOW = data("minecraft:glass");
    static final BlockData TINTED = data("minecraft:tinted_glass");
    static final BlockData CORE_GLASS = data("minecraft:lime_stained_glass");
    static final BlockData FIELD = data("minecraft:light_blue_stained_glass");
    static final BlockData RED_GLASS = data("minecraft:red_stained_glass");

    static final BlockData HAZ_Y = data("minecraft:yellow_concrete");
    static final BlockData HAZ_B = data("minecraft:black_concrete");
    static final BlockData DOOR = data("minecraft:iron_block");
    static final BlockData BARS = data("minecraft:iron_bars");
    static final BlockData CRATE = data("minecraft:barrel[facing=up]");
    static final BlockData CONSOLE = data("minecraft:lodestone");
    static final BlockData BUTTON = data("minecraft:polished_blackstone_button[face=floor,facing=north]");
    static final BlockData ANTENNA = data("minecraft:lightning_rod");
    static final BlockData COBWEB = data("minecraft:cobweb");
    static final BlockData BREWER = data("minecraft:brewing_stand");

    // Detail props (v3): projectors, vending machines, the merchant stall, floor grime.
    static final BlockData END_ROD = data("minecraft:end_rod[facing=up]");
    static final BlockData BULB = data("minecraft:waxed_copper_bulb[lit=true]", "minecraft:redstone_lamp[lit=true]");
    static final BlockData BULB_OX = data("minecraft:waxed_oxidized_copper_bulb[lit=true]", "minecraft:redstone_lamp[lit=true]");
    static final BlockData DEAD_LAMP = data("minecraft:redstone_lamp[lit=false]");
    static final BlockData CHAIN = data("minecraft:iron_chain[axis=y]", "minecraft:chain[axis=y]");
    static final BlockData LANTERN_STAND = data("minecraft:lantern[hanging=false]");
    static final BlockData SOUL_LANTERN = data("minecraft:soul_lantern[hanging=true]");
    static final BlockData TARP_A = data("minecraft:orange_terracotta");
    static final BlockData TARP_B = data("minecraft:brown_terracotta");
    static final BlockData FRINGE = data("minecraft:waxed_weathered_cut_copper_slab[type=top]", "minecraft:smooth_stone_slab[type=top]");
    static final BlockData RUG_A = data("minecraft:brown_carpet");
    static final BlockData RUG_B = data("minecraft:orange_carpet");
    static final BlockData RUG_C = data("minecraft:black_carpet");
    static final BlockData POT = data("minecraft:decorated_pot[facing=east]", "minecraft:flower_pot");
    static final BlockData CANDLES = data("minecraft:candle[candles=3,lit=true]", "minecraft:candle");
    static final BlockData ANVIL = data("minecraft:chipped_anvil[facing=north]", "minecraft:anvil[facing=north]");
    static final BlockData GRINDSTONE = data("minecraft:grindstone[face=floor,facing=east]");
    static final BlockData RUST = data("minecraft:waxed_exposed_cut_copper", "minecraft:waxed_weathered_cut_copper");
    static final BlockData GRIME_A = data("minecraft:cracked_deepslate_tiles", "minecraft:polished_deepslate");
    static final BlockData GRIME_B = data("minecraft:polished_blackstone");
    static final BlockData CRATE_SIDE = data("minecraft:barrel[facing=east]");
    static final BlockData COUNTER_TOP = data("minecraft:waxed_weathered_copper_trapdoor[half=top,open=false,facing=east]",
            "minecraft:iron_trapdoor[half=top,open=false,facing=east]");
    static final BlockData HOLO_GLASS = data("minecraft:cyan_stained_glass");
    static final BlockData COOLANT = data("minecraft:light_blue_stained_glass");
    static final BlockData PINK_LIGHT = data("minecraft:pink_stained_glass");

    static BlockData stairs(String facing) {
        return data("minecraft:polished_blackstone_brick_stairs[facing=" + facing + "]");
    }
}
