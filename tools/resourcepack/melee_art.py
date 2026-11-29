"""
Melee weapon art (melee module, melee.yml). Called from generate.py main(). Draws one 32x32 handheld texture per
weapon into assets/spacepunk/textures/item/melee/ and writes spacepunk:melee/<id> models (handheld, held like a
sword: grip bottom-left, tip top-right) and item definitions. Original procedural pixel art.

Shapes are drawn in weapon space: u runs along the weapon from the pommel (0) to the tip (~38), v across it
(negative = upper-left edge, lit; positive = lower-right edge, shaded).
"""
from __future__ import annotations

import math

ORIGIN = (2.5, 29.5)          # pommel, in pixel space
D = (1 / math.sqrt(2), -1 / math.sqrt(2))   # along the weapon (toward the top-right)
N = (1 / math.sqrt(2), 1 / math.sqrt(2))    # across it (toward the bottom-right)


def to_uv(x, y):
    rx, ry = x + 0.5 - ORIGIN[0], y + 0.5 - ORIGIN[1]
    return rx * D[0] + ry * D[1], rx * N[0] + ry * N[1]


CLEAR = "clear"


def band(c, u0, u1, v0, v1, color):
    """Fills the part of the weapon between u0..u1 and v0..v1. color: rgb, fn(u, v) -> rgb, or CLEAR to cut it out."""
    for y in range(c.h):
        for x in range(c.w):
            u, v = to_uv(x, y)
            if u0 <= u <= u1 and v0 <= v <= v1:
                if color == CLEAR:
                    c.px[x, y] = (0, 0, 0, 0)
                    continue
                col = color(u, v) if callable(color) else color
                if col is not None:
                    c.set(x, y, col)


def shaded(hi, mid, lo, v0, v1):
    """Lit from the upper-left: the low-v side is bright, the high-v side dark."""
    def f(u, v):
        t = (v - v0) / max(0.01, v1 - v0)
        return hi if t < 0.3 else (lo if t > 0.72 else mid)
    return f


def taper(c, u0, u1, half0, half1, color):
    """A band whose half-width goes from half0 at u0 to half1 at u1 (blades narrowing to a point)."""
    for y in range(c.h):
        for x in range(c.w):
            u, v = to_uv(x, y)
            if u0 <= u <= u1:
                h = half0 + (half1 - half0) * (u - u0) / max(0.01, u1 - u0)
                if -h <= v <= h:
                    c.set(x, y, color(u, v, h) if callable(color) else color)


def grip(g, c, u1, half=1.3, wrap=None, base=None):
    """Handle from the pommel to u1, with wrap stripes."""
    hi, mid, lo = base or (g.GUN_L, g.GUN, g.GUN_D)
    band(c, 0, u1, -half, half, shaded(hi, mid, lo, -half, half))
    if wrap:
        for k in range(2, int(u1), 3):
            band(c, k, k + 0.9, -half, half, wrap)


def pipe_wrench(g):
    c = g.Canvas(32, 32, seed=1301)
    band(c, 0, 26, -1.4, 1.4, shaded(g.RUST_H, g.RUST_L, g.RUST, -1.4, 1.4))          # pipe handle
    band(c, 0, 9, -1.6, 1.6, shaded(g.RUST_L, g.RUST, g.RUST_D, -1.6, 1.6))           # grip end
    for k in (3, 6):
        band(c, k, k + 0.8, -1.6, 1.6, g.RUST_D)
    band(c, 24, 32, -1.8, 4.6, shaded(g.STEEL_L, g.STEEL, g.GUN, -1.8, 4.6))         # fixed jaw block
    band(c, 30, 34, -5.0, 4.6, shaded(g.STEEL_L, g.STEEL, g.GUN, -5.0, 4.6))         # hook jaw
    band(c, 26, 30, 1.4, 4.6, CLEAR)
    band(c, 26.5, 29.5, -1.4, 1.0, g.BRASS)                                          # adjuster screw
    band(c, 27.5, 28.2, -1.4, 1.0, g.BRASS_D)
    for x, y in ((24, 6), (26, 4)):
        c.set(x, y, g.WHITE)
    c.outline(g.OIL)
    return c


def rivet_shiv(g):
    c = g.Canvas(32, 32, seed=1302)
    grip(g, c, 9, 1.4, wrap=(150, 150, 140), base=((120, 120, 112), (96, 96, 90), (64, 64, 60)))   # taped grip
    band(c, 9, 11, -3.2, 3.2, shaded(g.BRASS_L, g.BRASS, g.BRASS_D, -3.2, 3.2))       # rivet head guard
    taper(c, 11, 25, 1.6, 0.2, lambda u, v, h: g.WHITE if v < -h * 0.4 else (g.STEEL if v < h * 0.4 else g.GUN))
    c.outline(g.OIL)
    return c


def shock_baton(g):
    c = g.Canvas(32, 32, seed=1303)
    grip(g, c, 10, 1.6, wrap=g.OIL, base=((58, 58, 62), (40, 40, 44), (26, 26, 30)))   # rubber grip
    band(c, 10, 12, -2.4, 2.4, shaded(g.HAZ, g.HAZ_D, g.HAZ_D, -2.4, 2.4))            # guard ring
    band(c, 12, 30, -1.4, 1.4, shaded(g.GUN_L, g.GUN, g.GUN_D, -1.4, 1.4))           # shaft
    for k in range(14, 29, 4):
        band(c, k, k + 1, -1.4, 1.4, g.LAPIS)                                         # coil bands
    band(c, 30, 35, -2.0, 2.0, shaded(g.CYAN_L, g.CYAN, g.CYAN_D, -2.0, 2.0))        # glowing tip
    for x, y in ((29, 1), (31, 3), (27, 2), (30, 6)):
        c.set(x, y, g.CYAN_L)                                                         # sparks
    c.outline(g.OIL)
    return c


def chainblade(g):
    c = g.Canvas(32, 32, seed=1304)
    grip(g, c, 8, 1.4, wrap=g.GUN_D)
    band(c, 8, 14, -3.2, 3.2, shaded(g.HAZ, g.HAZ_D, (110, 80, 16), -3.2, 3.2))      # motor housing
    band(c, 9.5, 12.5, -1.2, 1.2, g.OIL)                                             # exhaust grille
    band(c, 14, 36, -2.4, 2.4, shaded(g.STEEL_L, g.STEEL, g.GUN, -2.4, 2.4))         # guide bar
    band(c, 15, 34, -0.6, 0.6, g.GUN_D)                                              # bar groove
    for k in range(15, 36, 2):                                                       # chain teeth on both edges
        band(c, k, k + 1, -3.2, -2.4, (200, 70, 50))
        band(c, k + 1, k + 2, 2.4, 3.2, (150, 50, 36))
    c.outline(g.OIL)
    return c


def plasma_machete(g):
    c = g.Canvas(32, 32, seed=1305)
    grip(g, c, 9, 1.4, wrap=g.GUN_D, base=(g.STEEL, g.GUN_L, g.GUN))
    band(c, 9, 11, -2.6, 3.4, shaded(g.GUN_L, g.GUN, g.GUN_D, -2.6, 3.4))           # guard
    def blade(u, v, h):
        if v > h - 1.2:
            return g.CYAN_L if (int(u) % 3) else g.WHITE                              # glowing edge (lower side)
        if v > h - 2.0:
            return g.CYAN
        return g.STEEL_L if v < -h + 0.8 else g.STEEL
    taper(c, 11, 34, 3.4, 1.0, blade)
    band(c, 13, 30, -1.6, -0.9, g.GUN)                                               # fuller
    c.outline(g.OIL)
    return c


def grav_hammer(g):
    c = g.Canvas(32, 32, seed=1306)
    grip(g, c, 10, 1.2, wrap=g.OIL)
    band(c, 10, 27, -1.0, 1.0, shaded(g.STEEL_L, g.STEEL, g.GUN, -1.0, 1.0))         # pole
    band(c, 25, 36, -5.6, 5.6, shaded(g.GUN_L, g.GUN, g.GUN_D, -5.6, 5.6))           # head
    band(c, 26, 35, -5.6, -4.2, g.VIOLET)                                            # grav plate faces
    band(c, 26, 35, 4.2, 5.6, g.VIOLET)
    band(c, 29, 32, -2.0, 2.0, g.VIOLET_L)                                           # core
    band(c, 30, 31, -1.0, 1.0, g.WHITE)
    band(c, 25, 26, -5.6, 5.6, g.HAZ)                                                # hazard rim
    c.outline(g.OIL)
    return c


def arc_cleaver(g):
    c = g.Canvas(32, 32, seed=1307)
    grip(g, c, 9, 1.4, wrap=g.RUST_D, base=(g.RUST_L, g.RUST, g.RUST_D))
    band(c, 9, 12, -1.8, 1.8, shaded(g.BRASS_L, g.BRASS, g.BRASS_D, -1.8, 1.8))      # torch nozzle collar
    def blade(u, v):
        if v > 4.4:
            return g.MAGMA_L if int(u) % 2 else g.MAGMA                               # heated edge
        if v > 3.6:
            return g.MAGMA_D
        return g.STEEL_L if v < -0.4 else (g.STEEL if v < 2.6 else g.GUN_L)
    band(c, 12, 33, -1.2, 5.2, blade)                                                # wide cleaver blade
    band(c, 30, 33, -1.2, 0.4, CLEAR)                                                 # clipped back corner
    band(c, 15, 16.2, 0.6, 1.8, g.OIL)                                               # hanging hole
    c.outline(g.OIL)
    return c


def void_edge(g):
    c = g.Canvas(32, 32, seed=1308)
    grip(g, c, 9, 1.3, wrap=g.VOID, base=(g.VIOLET, g.VOID, g.VOID_D))
    band(c, 9, 11, -4.2, 4.2, shaded(g.VIOLET_L, g.VIOLET, g.VOID, -4.2, 4.2))       # crossguard
    def blade(u, v, h):
        if abs(v) < 0.6:
            return g.WHITE if int(u) % 4 == 0 else g.VIOLET_L                         # glowing core
        return g.VIOLET if abs(v) < h * 0.6 else (g.VOID if v > 0 else (70, 50, 110))
    taper(c, 11, 37, 2.4, 0.3, blade)
    for x, y in ((25, 3), (29, 6), (21, 5)):
        c.set(x, y, g.VIOLET_L)                                                       # motes
    c.outline(g.OIL)
    return c


WEAPONS = {
    "pipe_wrench": pipe_wrench,
    "rivet_shiv": rivet_shiv,
    "shock_baton": shock_baton,
    "chainblade": chainblade,
    "plasma_machete": plasma_machete,
    "grav_hammer": grav_hammer,
    "arc_cleaver": arc_cleaver,
    "void_edge": void_edge,
}


def melee(g):
    out = g.SP / "textures" / "item" / "melee"
    for wid, fn in WEAPONS.items():
        fn(g).save(out / f"{wid}.png")
        key = f"melee/{wid}"
        g.write_json(g.SP / "models" / "item" / f"{key}.json", {
            "parent": "minecraft:item/handheld", "textures": {"layer0": f"spacepunk:item/{key}"}})
        g.item_definition(key)
