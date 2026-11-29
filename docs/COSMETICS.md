# Cosmetics (developer note)

Package `cosmetics/`, config `cosmetics.yml`, service `api/CosmeticsService`. Player wiki: `wiki/docs/systems/cosmetics.md`.

- Three kinds: `TITLE` (value = MiniMessage tag), `DRILL_SKIN` (value = item model key without namespace,
  e.g. `drill_skin/frostbite`), `TRAIL` (value = `PARTICLE:#rrggbb:style`, styles feet/ring/helix/halo).
- Definitions come from `cosmetics.yml` (with optional price in tokens/shards/credits, min-grade, min-prestige) and from
  code via `CosmeticsService#define` (e.g. prestige milestones). Code-defined cosmetics are never sold; they show in
  the wardrobe with their `source` text.
- Player state: profile module data `cosmetics` = `{owned[], title, skin, trail, hideOthersTrails}`. `starter` ids are
  granted silently on load.
- `grant(uuid, id, source)` unlocks + tells the player + reports objective `cosmetic_unlock`.
- Drill skins: `DrillItems.apply` asks `CosmeticsService#drillSkinModel(owner)`; equipping a skin calls
  `DrillService#refreshDrill`. Skins are purely visual.
- Chat: `AsyncChatEvent` renderer at NORMAL (gang crew chat cancels at LOW first). Format in `chat.format` with
  `<title>`, `<gang>`, `<name>`, `<message>`. Other modules wanting the title (tab list, nametags) read `titleTag`.
- Trails: one task every `trail-settings.interval-ticks`; particles are sent per viewer so players can hide others'.
- Station terminals: `cosmetics` → `/boutique`, `wardrobe` → `/cosmetics` (Exchange / Crew Deck).
- Art: `tools/resourcepack/cosmetics_art.py` draws skins by reusing `generate.drill()` with a palette.
