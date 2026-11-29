#!/usr/bin/env python3
"""Copies resource-pack textures into the wiki as crisp 64px icons.

Item textures go to wiki/docs/img/items/<same sub-path>.png and the mine-block textures listed in BLOCKS go to
wiki/docs/img/blocks/. Animated textures (a vertical strip with a .mcmeta) keep only their first frame.
Run it after changing pack art:  python3 tools/wiki/export_icons.py
"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
PACK = ROOT / "resourcepack" / "assets"
OUT = ROOT / "wiki" / "docs" / "img"
SIZE = 64

# Mine-block textures the wiki uses for deck banners and swatches.
BLOCKS = [
    "weathered_cut_copper", "copper_ore", "raw_copper_block", "cobblestone", "andesite", "tuff",
    "polished_deepslate", "deepslate_redstone_ore", "deepslate_emerald_ore", "deepslate_copper_ore",
    "packed_ice", "blue_ice", "deepslate_lapis_ore", "deepslate_diamond_ore", "calcite",
    "cracked_polished_blackstone_bricks", "blackstone", "gilded_blackstone", "crying_obsidian", "obsidian",
    "basalt_side", "smooth_basalt", "ancient_debris_side", "netherite_block", "nether_gold_ore",
]


def export(src: Path, dst: Path) -> None:
    im = Image.open(src).convert("RGBA")
    w = im.width
    im = im.crop((0, 0, w, w))  # first frame of an animation strip
    if im.getbbox() is None:
        return  # fully transparent placeholder
    dst.parent.mkdir(parents=True, exist_ok=True)
    im.resize((SIZE, SIZE), Image.NEAREST).save(dst, optimize=True)


def main() -> None:
    items = PACK / "spacepunk" / "textures" / "item"
    n = 0
    for src in sorted(items.rglob("*.png")):
        export(src, OUT / "items" / src.relative_to(items))
        n += 1
    for name in BLOCKS:
        export(PACK / "minecraft" / "textures" / "block" / f"{name}.png", OUT / "blocks" / f"{name}.png")
        n += 1
    print(f"exported {n} textures to {OUT}")


if __name__ == "__main__":
    main()
