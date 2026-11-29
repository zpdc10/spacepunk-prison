"""
Drill skins (cosmetics module, plus the skills module's Station Rank skin) and companion drone sprites (drones module).
Called from generate.py main(). Drill skins reuse generate.drill() with their own palettes and are written as
spacepunk:drill_skin/<id>; drones are 16x16 sprites written as spacepunk:drone/<id>. Original art.
"""
from __future__ import annotations

DRONE = """
................
.kk..........kk.
kmmk........kmmk
.kk.kkkkkkkk.kk.
...kmmmmmmmmk...
..kmllllllllmk..
..kmlhhhhhhlmk..
.kdmlaaAAaalmdk.
.kdmlaAwwAalmdk.
.kdmlaaAAaalmdk.
..kmllllllllmk..
..kdmmmmmmmmdk..
...kddkkkkddk...
....kk....kk....
................
................
"""

BORER = """
................
.kk..........kk.
kmmk........kmmk
.kk.kkkkkkkk.kk.
...kmmmmmmmmk...
..kmllllllllmk..
..kmlaaAAaalmk..
.kdmlaAwwAalmdk.
.kdmlaaAAaalmdk.
..kmllllllllmk..
..kdmmmmmmmmdk..
...kddkAAkddk...
......kAAk......
.......kk.......
................
................
"""


def drones(g):
    # id -> (sprite, d, m, l, h, accent, bright accent)
    pal = {
        "prospector": (DRONE, g.BRASS_D, g.BRASS, g.BRASS_L, g.WHITE, g.HAZ_D, g.HAZ),
        "siphon": (DRONE, g.GUN_D, g.GUN, g.STEEL, g.STEEL_L, g.LAPIS, g.LAPIS_L),
        "scavenger": (DRONE, g.RUST_D, g.RUST, g.RUST_L, g.RUST_H, g.OLIVE, g.OLIVE_L),
        "trawler": (DRONE, g.FROST_D, g.FROST, g.FROST_L, g.WHITE, g.CYAN_D, g.CYAN),
        "borer": (BORER, g.GUN_D, g.GUN, g.GUN_L, g.STEEL_L, g.RED, g.RED_L),
    }
    out = g.SP / "textures" / "item" / "drone"
    for drone_id, (sprite, d, m, l, h, a, A) in pal.items():
        colors = {"d": d, "m": m, "l": l, "h": h, "a": a, "A": A, "k": g.OIL, "w": g.WHITE}
        c = g.Canvas()
        rows = sprite.strip("\n").split("\n")
        for y, row in enumerate(rows[:16]):
            for x, ch in enumerate(row[:16]):
                if ch in colors:
                    c.set(x, y, colors[ch])
        c.save(out / f"{drone_id}.png")
        g.generated_model(f"drone/{drone_id}")


def skins(g):
    G = g
    skins = {
        # body hi/mid/lo, bit hi/mid/lo, accent, extra (see generate.drill), animated frames
        "hazard_stripe": (dict(body=(G.HAZ, G.HAZ, G.HAZ_D), bit=(G.STEEL_L, G.STEEL, G.GUN), accent=G.OIL, extra="hazard"), 1),
        "cobalt_runner": (dict(body=(G.LAPIS_L, G.LAPIS, G.shade(G.LAPIS, 0.6)), bit=(G.STEEL_L, G.STEEL, G.GUN), accent=G.WHITE, extra=""), 1),
        "toxic_spill": (dict(body=(G.GREEN, G.GREEN_D, G.shade(G.GREEN_D, 0.6)), bit=(G.OLIVE_L, G.OLIVE, G.OLIVE_D), accent=G.HAZ, extra="rust"), 1),
        "frostbite": (dict(body=(G.FROST_L, G.FROST, G.FROST_D), bit=(G.CYAN_L, G.CYAN, G.CYAN_D), accent=G.WHITE, extra=""), 1),
        "brass_baron": (dict(body=(G.BRASS_L, G.BRASS, G.BRASS_D), bit=(G.BRASS_L, G.BRASS, G.BRASS_D), accent=G.OIL, extra="patch"), 1),
        "bloodrust": (dict(body=(G.RED_L, G.RED, G.RED_D), bit=(G.GUN_L, G.GUN, G.GUN_D), accent=G.RUST_D, extra="rust"), 1),
        "voidglass": (dict(body=(G.VIOLET_L, G.VIOLET, G.VOID), bit=(G.VIOLET_L, G.VIOLET, G.VOID_D), accent=G.VIOLET_L, extra="glow"), 8),
        "gilded_warden": (dict(body=(G.MAGMA_L, G.BRASS_L, G.BRASS), bit=(G.WHITE, G.BRASS_L, G.BRASS), accent=G.WHITE, extra="glow"), 8),
        # Station Rank 50 (skills module): gold body, violet bit, glowing.
        "station_legend": (dict(body=(G.BRASS_L, G.BRASS, G.BRASS_D), bit=(G.VIOLET_L, G.VIOLET, G.VOID), accent=G.WHITE, extra="glow"), 8),
    }
    out = g.SP / "textures" / "item" / "drill_skin"
    for skin_id, (palette, frames) in skins.items():
        key = "skin_" + skin_id
        g.DRILLS[key] = palette
        try:
            if frames > 1:
                g.stack([g.drill(key, f) for f in range(frames)]).save(out / f"{skin_id}.png")
                g.animate(out / f"{skin_id}.png", 2)
            else:
                g.drill(key).save(out / f"{skin_id}.png")
        finally:
            del g.DRILLS[key]
        g.handheld_model(f"drill_skin/{skin_id}", scale=1.0)


def cosmetics(g):
    skins(g)
    drones(g)
