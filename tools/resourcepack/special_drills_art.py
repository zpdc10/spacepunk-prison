"""
Special drills and drill parts (drill module, special-drills.yml). Called from generate.py main(). Draws:
  item/drill/special/<design>.png   one handheld 32x32 drill per design (spacepunk:drill/special/<design>)
  item/drill_part/<part>.png        one 16x16 icon per drill part (spacepunk:drill_part/<part>)
Drills reuse the frame drill shape (generate.drill) with their own paint, then add a per-design detail pass
(teeth, frost, slag drips, void glow...). Parts reuse the scrap part sprite format (scrap_art.draw) with a few
new sprites of their own. All original art.
"""
from __future__ import annotations

import math

import prestige_art
import scrap_art

# design -> paint (generate.drill palette), glow colour for the 'glow' extra, detail pass
DESIGNS = {
    "scrapjaw": dict(body=((200, 128, 64), (150, 84, 40), (84, 44, 22)), bit=((200, 200, 196), (150, 150, 146), (80, 80, 84)),
                     extra="rust", glow=None, detail="teeth"),
    "magma_bore": dict(body=((90, 80, 72), (60, 52, 46), (34, 30, 28)), bit=((255, 220, 120), (255, 140, 40), (190, 60, 20)),
                       extra="glow", glow=(255, 120, 30), detail="drips"),
    "cryo_auger": dict(body=((230, 244, 252), (170, 204, 226), (100, 134, 166)), bit=((210, 244, 255), (140, 210, 245), (70, 130, 180)),
                       extra="glow", glow=(150, 230, 255), detail="frost"),
    "tidebreaker": dict(body=((90, 200, 180), (50, 150, 136), (26, 90, 84)), bit=((200, 230, 220), (140, 180, 172), (70, 104, 100)),
                        extra="patch", glow=None, detail="rivets"),
    "void_lance": dict(body=((70, 50, 110), (44, 28, 76), (20, 12, 38)), bit=((230, 200, 255), (170, 120, 240), (90, 50, 160)),
                       extra="glow", glow=(190, 110, 255), detail="sparks"),
    "wardens_breaker": dict(body=((255, 226, 120), (210, 160, 50), (130, 90, 20)), bit=((120, 120, 126), (80, 80, 86), (40, 40, 46)),
                            extra="military", glow=None, detail="stripes"),
}

# New part sprites (same letter format as scrap_art.PART_SPRITES).
SPRITES = {
    "gear": """
................
......d.dd......
....d.dmmd.d....
...dmdmllmdmd...
....dmlhhlmd....
..ddmlhddhlmdd..
..dmmlhdadhlmd..
..dmmlhdAdhlmd..
..ddmlhddhlmdd..
....dmlhhlmd....
...dmdmllmdmd...
....d.dmmd.d....
......d.dd......
................
""",
    "heart": """
................
................
....ddd..ddd....
...dmmmddmmmd...
..dmllmmmmlhmd..
..dmlaaammaalmd.
..dmaAAaaaAAamd.
..dmaAAAAAAAamd.
...dmaAAAAAamd..
....dmaAAAamd...
.....dmaaamd....
......dmmmd.....
.......ddd......
................
""",
    "lens": """
................
.....dddddd.....
....dmmmmmmd....
...dmlaaaalmd...
..dmlaAhhAalmd..
..dmlaAhAAalmd..
..dmlaAAAAalmd..
..dmlaAAAAalmd..
..dmlaaAAaalmd..
...dmlaaaalmd...
....dmmmmmmd....
.....dddddd.....
......d..d......
................
""",
    "seal": """
................
................
......dddd......
....ddmmmmdd....
...dmmllllmmd...
...dmlddddlmd...
..dmldaAAadlmd..
..dmldAhhAdlmd..
..dmldaAAadlmd..
...dmlddddlmd...
...dmmllllmmd...
....ddmmmmdd....
......dddd......
................
""",
}


def palettes(g):
    """part id -> (sprite, palette d m l h a A)."""
    return {
        "chewed_gearbox": ("gear", (g.RUST_D, g.RUST, g.RUST_L, g.RUST_H, g.GUN_D, g.STEEL_L)),
        "reactor_coil": ("wire", (g.RUST_D, g.COPPER, g.COPPER_L, g.MAGMA_L, g.MAGMA, (255, 240, 160))),
        "cryo_lattice": ("board", (g.FROST_D, g.FROST, g.FROST_L, g.WHITE, g.CYAN, g.CYAN_L)),
        "void_lens": ("lens", (g.VOID_D, g.VOID, g.VIOLET, g.WHITE, g.VIOLET, g.VIOLET_L)),
        "slag_heart": ("heart", (g.MAGMA_D, g.SLAG, g.SLAG_L, g.MAGMA_L, g.MAGMA, (255, 236, 160))),
        "gyro_spindle": ("gyro", (g.GUN_D, g.STEEL, g.STEEL_L, g.WHITE, g.CYAN_D, g.CYAN)),
        "surge_capacitor": ("can", (g.GUN_D, g.HAZ_D, g.HAZ, g.WHITE, g.CYAN, g.CYAN_L)),
        "pressure_seal": ("seal", ((26, 90, 84), (50, 150, 136), (90, 200, 180), g.WHITE, g.STEEL, g.STEEL_L)),
        "abyssal_gland": ("shell", ((20, 40, 60), (30, 70, 90), (60, 120, 130), (180, 255, 230), g.GREEN, (180, 255, 200))),
        "contraband_coil": ("relay", (g.OIL, g.GUN_D, g.GUN, g.STEEL_L, g.VIOLET, g.VIOLET_L)),
        "warden_servo": ("motor", (g.BRASS_D, g.BRASS, g.BRASS_L, g.WHITE, g.RED, g.RED_L)),
        "contract_seal": ("chip", (g.BRASS_D, (200, 180, 140), (236, 222, 190), g.WHITE, g.RED_D, g.RED)),
    }


def _detail(g, c, kind, frame):
    """Per-design detail pass over a drawn 32x32 drill."""
    s2 = math.sqrt(2)

    def uv(x, y):
        fx, fy = x + 0.5, y + 0.5
        return (fx + (32 - fy)) / s2 - 1.5, ((32 - fy) - fx) / s2

    for y in range(32):
        for x in range(32):
            r, gg, b, a = c.px[x, y]
            u, v = uv(x, y)
            if kind == "teeth" and 28 <= u < 39 and a:
                # Saw teeth along the top edge of the bit.
                w = 3.4 * (1 - (u - 28) / 13)
                if v > w - 1.0 and int(u * 2) % 2 == 0:
                    c.set(x, y, g.STEEL_L)
            elif kind == "drips" and a and 13.5 <= u < 26 and v < -3.2 and (x * 7 + y * 3 + frame) % 9 == 0:
                c.set(x, y, g.MAGMA if frame % 2 else g.MAGMA_L)
            elif kind == "frost" and a and (x * 13 + y * 7) % 11 == 0:
                c.set(x, y, g.WHITE)
            elif kind == "rivets" and a and 13.5 <= u < 26 and abs(v) > 3.4 and int(u) % 3 == 0:
                c.set(x, y, g.STEEL_L)
            elif kind == "sparks" and not a and 28 <= u < 42 and abs(v) < 5 and (x * 5 + y * 11 + frame * 3) % 23 == 0:
                c.set(x, y, (220, 170, 255))
            elif kind == "stripes" and a and 23.5 <= u < 26 and int(u * 1.4 + v) % 2 == 0:
                c.set(x, y, g.OIL)


def special_drills(g):
    out = g.SP / "textures" / "item" / "drill" / "special"
    for design, p in DESIGNS.items():
        key = "special_" + design
        g.DRILLS[key] = dict(body=p["body"], bit=p["bit"], accent=g.OIL, extra=p["extra"])
        frames = 8 if p["extra"] == "glow" else (2 if p["extra"] == "military" else 1)
        canvases = []
        for f in range(frames):
            c = g.drill(key, f)
            if p["glow"] is not None:
                prestige_art._recolor_glow(c, p["glow"], f)
            _detail(g, c, p["detail"], f)
            canvases.append(c)
        if frames > 1:
            g.stack(canvases).save(out / f"{design}.png")
            g.animate(out / f"{design}.png", 2 if frames == 8 else 12)
        else:
            canvases[0].save(out / f"{design}.png")
        g.handheld_model(f"drill/special/{design}", scale=1.0)
        del g.DRILLS[key]

    scrap_art.PART_SPRITES.update(SPRITES)
    parts_out = g.SP / "textures" / "item" / "drill_part"
    for i, (pid, (sprite, pal)) in enumerate(palettes(g).items()):
        scrap_art.draw(g, sprite, pal, "pristine", seed=1300 + i).save(parts_out / f"{pid}.png")
        g.generated_model(f"drill_part/{pid}")
