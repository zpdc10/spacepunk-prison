# Mining module (developer notes)

Package `mining/`, config `mining.yml`, module id `mining` (profile data `moduleData("mining")`, JSON of `MiningData`).
Player guide: `wiki/docs/systems/mining-skill.md`.

## Pieces

- `MiningManager` implements `api.MiningService`: per-player data, XP and levels, perks (`MiningConfig.has(level, id)`),
  ore collections, the sell bonus, scaled Token rewards.
- `MiningListener`: `MineBlocksBrokenEvent` at LOWEST (collections count raw blocks before Yield), NORMAL (Prospector
  on HAND breaks + the running event's yield bonus multiply `ores()`), MONITOR (Mining XP, Token Nose, event hazards);
  `OreSellEvent` at NORMAL multiplies by level + Foreman + collection-tier bonus, weighted by each mined ore's share of
  the sale (non-`minecraft:` items such as workshop goods get no bonus); clicks on event entities.
- `MineEvents`: one scheduler. Each second ticks running events and redraws sidebar section `mining` for players in a
  mine room (pit + 6 blocks around, up to 12 above); every `events.check-seconds` rolls new events for occupied mines
  off cooldown. Two-tick task for movement (drone). Ends events when the mine refills, times out, or is empty 15 s.
- `MineEvent` subclasses: `OreSurge`, `GasLeak`, `CaveIn`, `PatrolDrone`. Entities (block displays, interactions, text
  displays) are non-persistent and tagged `spacepunk_mine_event`; stale ones are removed on enable. Clicks route by
  entity UUID (`PlayerInteractEntityEvent` right-click, `EntityDamageByEntityEvent` left-click).

## Cross-module hooks

- `MineService.MineInfo.world()/pitBounds()/refilling()/blockMix()` (mines) for event geometry.
- `MineService.setBlocks(map)` (mines) for surge and cave-in blocks: keeps each mine's remaining-block count right so
  the 80% refill trigger stays accurate.
- `DrillService.addHeat(player, fraction)` (drill) for gas and drone jams.
- `ScrapService.roll(player, "mining", trials, mult)` (raredrops) for crate and drone salvage.
- Tokens are paid with `EconomyService.give(..., TOKENS, ..., "mining:event" | "mining:collection" | "mining:token_nose")`
  and scaled with `TokenDrops`.
- Objectives: `mine_event` (targets `event:<id>`, `mine:<id>`) once per participant when an event ends,
  `mining_level` (`level:<n>`) per level up, `crate_open` (`crate:cave_in`).

## Adding an event

1. Subclass `MineEvent` (`start()` returns false if it can't run; set `endsAt`, 0 = not timed yet).
2. Add a case in `MineEvents.create`, the id in `MiningConfig.EVENT_IDS`, a section under `events:` in `mining.yml`,
   and an icon + lore in `MiningMenu.events`.
