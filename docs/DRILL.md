# The drill

Every player gets one soulbound drill on first join. It can't be dropped, stored, framed or lost on death,
and it is kept through prestige. All numbers live in `drill.yml` (`/drill admin reload` after edits).

## Controls

- **Shift + right-click** the drill (or `/drill`): open the drill bay.
- **Q** with the drill in hand: vent heat.

## Five ways it grows

1. **Frames** (Rusted → Salvaged @ grade 10 → Industrial @ P1 → Military @ P5 → Prototype @ P15). Each frame
   raises every enchant's level cap, base speed and heat limit, and sets the Module Rig grid size. Salvaged
   costs Credits; later frames cost Prestige Shards. A frame is kept forever.
2. **Token enchants**: Bore Speed, Yield, Token Siphon, Shaped Charge, Jackhammer, Cutting Laser, Overclock,
   Salvage Sense, plus the Coolant System. Cost grows exponentially per level. Left-click +1, right-click +10,
   shift-click max. Jackhammer, Cutting Laser and Salvage Sense are locked on the Rusted frame.
3. **Modules and the Module Rig** (`ModuleRig`, `RigMenu`, `/rig`): shaped modules (dot, bar, L, T, zig-zag,
   square) fitted on a grid that grows with the frame (Rusted 2x1, Salvaged 2x2, Industrial 3x3, Military 4x3 with
   a core cell, Prototype 5x4 with two). Each module has an upside and a downside, a family with set bonuses, and
   placement rules (edge, touch or avoid a family); hidden adjacency combos exist. Fuse two of the same mark up to
   Mk V using scrap parts. Schematics come from blueprint fragments (`/salvage`) and modules are built at the
   workshop Assembly Bench. The same rig system covers the fishing rod (Rod Rig), guns (Weapon Rigs) and the
   Exo-Rig armor with gadgets (`GadgetListener`), all stored in `DrillData`.
   New-player on-ramp: five scrap-grade starter modules (`bent_servo`, `scrap_sieve`, `tin_bobber`, `taped_grip`,
   `padded_vest`: 1-cell, small effects) are starting schematics with 300-Credit Assembly Bench recipes, every fresh
   drill gets the `starter-modules` list as items, and the Rusted frame has a 2x1 rig. Scrap finds get a first-run
   boost below `raredrops.yml scrap.early.below-grade` (more finds, fewer fried).
4. **Special drills** (`/forge`): whole new drills built from rare drill parts, see below.
5. **Heat**: hand mining and heavy enchants heat the drill (gently on the first decks, harder deeper down).
   At the limit it stalls for a few seconds. Vent with Q any time above 30% for a speed burst; venting between
   75% and 95% is a perfect vent with double the burst. Coolant upgrades raise the limit and cool faster.
   Gauge: the vanilla XP bar while the own drill is in hand
   (`HeatManager#xpBar`, `heat.xp-bar` in drill.yml): fill = heat share, level = heat % (stall seconds left while
   stalled). Display-only `sendExperienceChange` packets, deduplicated; switching away, quitting or disabling sends
   the real XP (0, core) back. Fishing's reel game uses the same bar but only with a rod in hand, so they never overlap.
   Anything new that wants the XP bar must not show while the drill is held. The HUD segment `heat` then carries only
   the VENT [Q] prompt (perfect window, vent ready) and the Overclock/burst timers, and nothing during a stall (title +
   XP countdown). With `heat.xp-bar.enabled: false` the segment falls back to the old 20-pip text meter.

## Special drills (special-drills.yml)

Classes `SpecialConfig` (yml), `SpecialDrills` (parts, build/retune/dismantle/install, effects), `ForgeMenu` (`/forge`,
drill bay slot 42), `SpecialListener` (part finds outside mining), `ForgeCommand`. Player guide:
`wiki/docs/systems/special-drills.md`.

- **Drill parts**: 12 items (PDC `drill_part`, model `spacepunk:drill_part/<id>`), tradeable, one source each
  (`sources:` chances). Mining parts roll per hand block on their deck × the drill's rare odds (in `MiningListener`
  via `SpecialDrills.onBlock`); parkour, mine events and contracts roll on `ObjectiveProgressEvent`
  (`parkour_complete`, `mine_event`, `contract_complete`); fishing, sea creatures, Undercroft kills and smuggling on
  their events. `DrillService.rollDrillPart(player, source)` is the hook for other modules (bosses use `boss`; a
  source no part lists drops any part).
- **Designs**: 6, each needs drill parts + scrap parts (`ScrapService`, working or better) + Tokens and a minimum
  frame/grade/prestige. Built drills live in `DrillData.hangar` (max `hangar-size`), `DrillData.installed` is the
  active one (null = stock). Kept through prestige, not tradeable.
- **Installed drill**: `DrillMath.Effective` multiplies the design's `stats`, signature stats and every rolled quirk's
  stats into the module multipliers (hidden ones too), and exposes `special`/`design`. `DrillItems.apply` swaps the
  name, model (`drill/special/<id>`, a cosmetics drill skin still wins) and adds trait/quirk lore.
- **Effects** (signature, quirks, flaws) share one shape: `when` (on block/overheat/vent/perfect-vent + conditions)
  and `do` (sphere/tunnel/column/layer break through `MineService.breakBlocks(..., MODULE)`, yield, tokens, cool,
  heat, overclock, scrap, part) and/or passive `stats`. `HeatManager` calls `onOverheat`/`onVent`. A `running` guard
  stops effects triggering effects. Each build rolls `quirks-per-build` from design + shared pools and a flaw at
  `flaw-chance`. Triggered quirks reveal on first fire; passive ones after `reveal-after` hand blocks.
  `DrillData.quirksSeen` is the codex (`design:quirk` for design quirks, bare id for shared/flaws).
- Re-tune: `retune-token-share` of the Token price + 1 of the first listed part, rerolls quirks and resets the
  drill's block count. Dismantle returns `dismantle-share` of the drill parts.

## Economy

Tokens drop while mining: uncommon finds (0.6% per hand-broken block, 4-7 Tokens) that grow x1.10 per mine grade
and x1.15 per prestige, so a few hours in the mine always buys a couple of enchant upgrades. About 100/h at grade 1,
230/h at grade 10, 600/h at grade 20, ~40K over a first run. Token Siphon adds extra find chance, Salvage Sense adds
caches; both scale the same way. Prestige pays no Tokens. Full model: `docs/progression-balance.md`. Rough cost to max every enchant: Rusted ~2K, Salvaged ~60K, Industrial ~540K, Military ~4M,
Prototype ~72M Tokens.

## Admin

`/drill admin give|module|frame|level|heat|reset <player> ...`, `/drill admin part <player> <part> [amount]`,
`/drill admin special <player> <design>` (gives the cost and builds it), `/drill admin reload` (drill.yml and
special-drills.yml). Permission `spacepunk.admin`.
Set `item.use-item-models: false` in drill.yml while the resource pack lacks the `spacepunk:*` models. Modules without pack art (token_condenser, seismic_dampener) use `module/unknown`.
