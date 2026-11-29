"""
Prestige milestone drill skins (prestige module; equipped through the cosmetics wardrobe).
Called from generate.py main(). Draws one handheld 32x32 drill per skin, using the same drill shape as the frames
(generate.drill) with its own paint job, plus an accent glow that is re-coloured per skin:
  item/drill_skin/prestige_p10.png ... prestige_p100.png   (keys spacepunk:drill_skin/prestige_p<N>)
Skins with a glow are animated like the Prototype frame.
"""
from __future__ import annotations

import colorsys

# skin id -> body hi/mid/lo, bit hi/mid/lo, extra (generate.drill extras), glow colour (None = keep), frames
SKINS = {
    # P10 Hardened Steel: blued gunmetal, scuffed
    "prestige_p10": dict(body=((120, 128, 140), (84, 90, 102), (50, 54, 64)), bit=((190, 196, 200), (140, 146, 150), (84, 88, 94)),
                         extra="rust", glow=None),
    # P20 Duct Rat: toxic green duct paint with hazard stripes
    "prestige_p20": dict(body=((150, 214, 90), (96, 160, 54), (52, 96, 30)), bit=((172, 174, 172), (132, 134, 136), (66, 67, 72)),
                         extra="hazard", glow=None),
    # P30 Cryo Frost: frosted white-blue, ice-blue glow
    "prestige_p30": dict(body=((222, 240, 250), (160, 196, 220), (96, 128, 160)), bit=((200, 240, 255), (130, 200, 240), (60, 120, 170)),
                         extra="glow", glow=(150, 220, 255)),
    # P40 Breach Violet: deep violet with a magenta core
    "prestige_p40": dict(body=((176, 124, 255), (120, 72, 200), (64, 34, 120)), bit=((220, 200, 255), (170, 140, 230), (100, 70, 160)),
                         extra="glow", glow=(255, 80, 220)),
    # P50 Warden's Gold: polished brass and gold, the warden's own
    "prestige_p50": dict(body=((255, 226, 120), (220, 170, 50), (150, 104, 20)), bit=((255, 244, 200), (230, 200, 120), (170, 130, 50)),
                         extra="military", glow=None),
    # P60 Neutron Glow: dark hull plating with a sickly green reactor core
    "prestige_p60": dict(body=((70, 80, 76), (44, 52, 48), (24, 30, 28)), bit=((180, 255, 160), (110, 220, 100), (40, 130, 50)),
                         extra="glow", glow=(156, 242, 122)),
    # P70 Dead Orbit: matte black, red running light
    "prestige_p70": dict(body=((60, 60, 66), (34, 34, 38), (16, 16, 18)), bit=((110, 110, 116), (70, 70, 76), (36, 36, 40)),
                         extra="military", glow=None),
    # P80 Hull Prophet: bone white with a pale gold halo glow
    "prestige_p80": dict(body=((250, 246, 236), (214, 206, 190), (160, 150, 132)), bit=((255, 250, 220), (240, 220, 150), (190, 160, 90)),
                         extra="glow", glow=(255, 236, 150)),
    # P90 Furnace: molten orange and red, white-hot bit
    "prestige_p90": dict(body=((255, 140, 60), (210, 70, 30), (120, 26, 14)), bit=((255, 250, 210), (255, 200, 90), (230, 100, 30)),
                         extra="glow", glow=(255, 120, 40)),
    # P100 Escape Velocity: dark chrome with a cycling prismatic core
    "prestige_p100": dict(body=((200, 210, 230), (120, 130, 160), (50, 56, 80)), bit=((255, 255, 255), (200, 210, 255), (120, 130, 200)),
                          extra="glow", glow="prism"),
}


def _recolor_glow(c, glow, frame):
    """Re-colours the cyan glow pixels the 'glow' extra draws (and the cyan bit is already replaced by the palette)."""
    for y in range(c.h):
        for x in range(c.w):
            r, gg, b, a = c.px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, gg / 255, b / 255)
            # generate.CYAN_D..CYAN_L sit around hue 0.5 with strong saturation.
            if 0.45 <= h <= 0.55 and s > 0.35:
                if glow == "prism":
                    th = ((x + y) / 40 + frame / 8) % 1.0
                else:
                    th = colorsys.rgb_to_hsv(*(v2 / 255 for v2 in glow))[0]
                    s = max(s, colorsys.rgb_to_hsv(*(v2 / 255 for v2 in glow))[1])
                nr, ng, nb = colorsys.hsv_to_rgb(th, min(1.0, s), v)
                c.px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)


def prestige(g):
    out = g.SP / "textures" / "item" / "drill_skin"
    for skin, p in SKINS.items():
        g.DRILLS[skin] = dict(body=p["body"], bit=p["bit"], accent=g.OIL, extra=p["extra"])
        animated = p["extra"] in ("glow", "military")
        frames = 8 if p["extra"] == "glow" else (2 if p["extra"] == "military" else 1)
        canvases = []
        for f in range(frames):
            c = g.drill(skin, f)
            if p["glow"] is not None:
                _recolor_glow(c, p["glow"], f)
            canvases.append(c)
        if animated:
            g.stack(canvases).save(out / f"{skin}.png")
            g.animate(out / f"{skin}.png", 2 if frames == 8 else 12)
        else:
            canvases[0].save(out / f"{skin}.png")
        g.handheld_model(f"drill_skin/{skin}", scale=1.0)
        del g.DRILLS[skin]
