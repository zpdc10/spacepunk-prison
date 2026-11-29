# Events module (developer note)

Package `events/`, config `events.yml`, global state `events.json` (`EventsStore`). Player guide:
`wiki/docs/systems/station-events.md`.

- **Boosts.** Everything this module does ends in `api/Boosts.set(source, stats)`: source `event` for the running
  Station Broadcast, `overseer` for the sitting Overseer's merged perks (`EventsManager#applyBoosts`). Consumers read
  `Boosts.multiplier(stat)` / `Boosts.fishingBonuses()`; see the "Server-wide boosts" section of ARCHITECTURE.md for
  where each stat is applied. This module itself applies `ore-yield` (MineBlocksBrokenEvent, NORMAL, chance rounding)
  and `sell` (OreSellEvent).
- **Broadcasts.** `EventsManager#tick` (every second): ends the active one, starts queued fund broadcasts, warns
  `warning-minutes` before `nextAt`, starts the scheduled one (waits while fewer than `min-players` are online). The
  next one is rolled from the end of the current one, interval divided by the `event-frequency` boost; length is
  multiplied by `event-duration`. Boss bar (yellow, one shared `BossBar`) and sidebar section `events`.
- **Station Fund.** `fund(player, amount)` takes Tokens (`events:fund`); each full `fund.goal` buys a random type from
  `fund.events` (or any), starting now or queued.
- **Overseer.** `termEndsAt` ends the election (`concludeElection`): most votes wins, ties/empty by lot, history keeps
  10 terms; a new random ballot of `ballot-size` is drawn (incumbent excluded unless `incumbent-can-run`). Votes are
  one per uuid, changeable; first vote per election pays `vote-reward-tokens` (`events:vote`). Grade gate
  `vote-min-grade` (any prestige passes).
- Not the same as `mining/` mine events (per-mine, short). Names are kept distinct (no "Ore Surge" broadcast).
