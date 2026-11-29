# Rare drops and scrap parts

Package `raredrops/`, config `raredrops.yml`. Salvage finds while mining (caches, relics, blueprint fragments),
relic collections, schematic decoding, and scrap parts from every activity. Command `/salvage`.
Player guide: `wiki/docs/systems/rare-drops.md`. Module design: `docs/DRILL.md`.

## Classes

- `RareDropsManager`: rolls, awards and announces finds; collection log, caches, fragment decoding. Main thread.
- `ScrapManager`: scrap parts. Implements `ScrapService`: rolls finds per activity, delivers, counts and takes parts.
- `RareListener`: mining rolls, right-click use of rare items, crafting/anvil protection, collection sell bonus.
- `RareData`: per-player state as JSON in `moduleData("raredrops")` (catalogued relics, counters).
- `SalvageMenu`, `SalvageCommand`, `RareItems` (item creation, `spacepunk:raredrop/<id>` models), `RareConfig`.

## Contract with other modules

- `ScrapService` (api) and the `ScrapDrops.roll(player, source, trials)` shortcut: any module rolls parts for its
  activity by source id. Parts have a state (Fried, Working, Pristine); `count`/`take` accept a minimum state.
- Listens to `MineBlocksBrokenEvent`, `FishCaughtEvent`, `SeaCreatureKilledEvent`, `UndercroftKillEvent`,
  `ContrabandSmuggledEvent` to roll finds and parts.
- Adds the relic-set sell bonus on `OreSellEvent`.
- Decoded schematics and assembled modules go through `DrillService` (the drill module owns modules and rigs).

## Rules

- 0.2% base chance per hand-broken block; area enchant breaks roll at 15% of that, max 3 finds per batch.
  Salvage Sense and the Scavenger Rig raise it.
- Tiers Common to Mythic; Epic and up are announced. Cache Credits scale with the opener's grade and prestige and
  pay as server income (`income:salvage-cache`).
- Relics drop only on their own deck. A full set gives a permanent sell bonus and Tokens.
- Everything (parts, relics, fragments) is kept through prestige and tradable.

## Skills (docs/SKILLS.md)

Scrap odds read `salvage.scrap`; caches read `salvage.cache` (Credits and Tokens) and report `Skills.activity(p, SALVAGE, "cache", n)`; relic awards read `salvage.relic_double`. Salvage XP for drops and parts comes from the `rare_drop` / `scrap_find` objectives.
