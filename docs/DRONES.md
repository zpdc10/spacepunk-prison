# Companion drones (developer note)

Package `drones/`, config `drones.yml`, service `api/DroneService`. Player wiki: `wiki/docs/systems/drones.md`.

- Each drone type has a `stat` (sell, tokens, scrap, scales, bore) and `per-level`. Bonus = per-level x level.
  One drone deployed at a time; all owned drones keep their own level, XP and mark.
- XP: `ObjectiveProgressEvent` (so it needs the quests module) x `xp.<type>`, 1.5x for the drone's `favored` type.
  Next level = `base-xp x growth^(level-1)`. Level cap per mark (`marks:`); upgrading a mark needs the cap and costs
  Shards + Tokens (`drones:mark`). Level-ups report objective `drone_level` (absolute, target `drone:<id>`).
- Bonuses, all inside the module:
  - sell: `OreSellEvent` at NORMAL, multiplier x (1 + bonus).
  - tokens: `CurrencyChangeEvent` for Token gains whose reason is in `siphon-reasons`; pays the fraction with
    carry-over, reason `drone:siphon` (not in the list, so no loop).
  - scrap: on HAND `MineBlocksBrokenEvent`, `ScrapService#roll(p, mining, 1, bonus)`.
  - scales: on `FishCaughtEvent` (kind fish), chance = bonus for 1-3 Scales via `FishingService#giveScales`.
  - bore: every `max(min-interval, base-interval - per-level x level)` s while in a mine, breaks one random mine block
    within `radius` through `MineService#breakBlocks(..., MODULE)` (so the drill never procs on it).
- Visual: a non-persistent `ItemDisplay` (tag `spacepunk_drone`, billboard CENTER) teleported behind the right
  shoulder every `follow.update-ticks` with teleport interpolation. Strays are removed on enable. Players can hide it.
- Player state: profile module data `drones` = `{drones{id:{level,xp,mark}}, deployed, hidden}`.
- Sidebar section `drone` shows the deployed drone's level and progress.
