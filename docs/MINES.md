# Mines

Package `mines/`, config `mines.yml`. 25 shared mine rooms (one per grade, five decks), block breaking for the
mining loop, refills, `/mine`, `/mines`, `/mineadmin` (`/madmin`). Player guide: `wiki/docs/systems/mines.md`.

## Classes

- `MinesModule`: wiring, commands, registers `MineService`.
- `MineManager`: owns every mine: lookup by block, breaking, refill triggers, grade access, the boss bar. Main thread.
- `MineLayout`: auto layout for a fresh server. One row per deck, one column per mine: pit, walls, lit walkway,
  landing pad on the north side, and an enclosed room with a ceiling. Bump its version constant when the generated
  structure changes; auto-placed mines are rebuilt on the next start.
- `MineListener`: mining, protection and PvP/fall-damage rules in the mines world.
- `Refiller` with two implementations: `FaweRefiller` (off the main thread, loaded by reflection only when
  FastAsyncWorldEdit is installed) and `NativeRefiller` (no dependency, main thread under a per-tick block budget).
- `MineStore`: `mines-data.yml` in the plugin folder, where each mine was placed (region + spawn) and admin-made
  mines. Kept apart from `mines.yml` so commands never rewrite the hand-edited design file.
- `MinesConfig`, `Mine`, `Region`, `BlockMix` (weighted block picker), `VoidGenerator` (empty world).

## Contract with other modules

- `MineService` (api): `mineAt(block)`, `mines()`, and `breakBlocks(player, blocks, cause)` for area enchants.
- Every break fires `MineBlocksBrokenEvent(cause, ores)`. Vanilla drops are cancelled; listeners change `ores`.
  Order: drill NORMAL (Yield, heat, Tokens, enchant procs as cause ENCHANT), modules HIGH, progression HIGHEST
  (cargo or auto-sell), HUD MONITOR. Only cause HAND may proc enchants or full-rate rare drops.
- Map protection allows breaking only ore inside a pit (core `MapProtection` asks `mineAt`).

## Rules

- A mine resets at `refill` threshold (default 80% mined) after a 1-minute countdown; players inside are moved.
- Access by grade through `ProgressionService` when present. No PvP and no fall damage in the mines world.
- Ore mixes, deck shell blocks and all numbers live in `mines.yml` (`decks:` and `mines:`). Mine blocks are
  vanilla blocks the resource pack retextures; see the block list at the end of `docs/ARCHITECTURE.md`.
- Each room's north wall has the doorway to its parkour course (built by the parkour module, not here).

## Black Sites (prestige-only mines)

Mines with `prestige:` > 0 in `mines.yml` (deck `blacksite`, its own layout row). `hasGrade` also checks prestige,
`bestFor` skips them, `MineInfo` exposes `requiredPrestige()`, `hazardLevel()` (`hazard:` 0-5) and `heatMultiplier()`
(`heat:`). Hazards are applied by the prestige module (`docs/PRESTIGE.md`). Config v3 migration copies the blacksite
deck and mines from the jar into an existing `mines.yml`; `layout.auto-place-new` builds unplaced mines on start once
any auto-layout mine exists.
